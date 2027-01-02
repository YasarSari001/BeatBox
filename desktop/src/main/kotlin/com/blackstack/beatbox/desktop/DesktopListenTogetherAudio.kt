package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.listentogether.ListenTogetherProtocol
import com.blackstack.beatbox.listentogether.SharedTrackMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FFmpegFrameRecorder
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ShortBuffer
import java.util.BitSet
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import javax.sound.sampled.SourceDataLine
import kotlin.concurrent.withLock
import kotlin.math.abs
import kotlin.math.min

data class DesktopPreparedAudio(
    val file: File,
    val ext: String,
    val totalBytes: Long,
    val isTemp: Boolean,
)

/**
 * Prepares a desktop host audio file for worldwide encrypted chunked streaming.
 * - Direct zero-copy pass-through for `.mp3`/`.aac`/`.ogg`/`.opus` files `<= 14 MB`.
 * - For `.flac`, `.wav`, `.m4a`, or files `> 14 MB`, transcodes via FFmpeg to compact
 *   96 kbps AAC-LC ADTS (`.aac`) so listeners can stream progressively.
 */
object DesktopAudioStreamPrep {
    private const val MAX_DIRECT_BYTES = ListenTogetherProtocol.MAX_STREAM_FILE_BYTES
    private const val MAX_TRANSCODE_DURATION_US = 15L * 60L * 1_000_000L
    private const val TARGET_BITRATE = 96_000
    private const val TARGET_SAMPLE_RATE = 44_100
    private const val TARGET_CHANNELS = 2
    private val STREAMABLE_EXTS = setOf("mp3", "aac", "ogg", "opus")

    suspend fun prepare(file: File, trackId: String): DesktopPreparedAudio? = withContext(Dispatchers.IO) {
        if (!file.isFile || file.length() <= 0L) return@withContext null

        val dir = File(System.getProperty("java.io.tmpdir"), "neuro_lt_host").apply { mkdirs() }
        val staleCutoff = System.currentTimeMillis() - 20L * 60L * 1_000L
        dir.listFiles()?.filter { it.isFile && it.lastModified() < staleCutoff }
            ?.forEach { runCatching { it.delete() } }

        val ext = file.extension.lowercase()
        if (ext in STREAMABLE_EXTS && file.length() <= MAX_DIRECT_BYTES) {
            return@withContext DesktopPreparedAudio(
                file = file,
                ext = ext,
                totalBytes = file.length(),
                isTemp = false,
            )
        }

        val aacOut = File(dir, "tx_${trackId}.aac")
        val ok = runCatching { transcodeToAacAdts(file, aacOut) }
            .onFailure { System.err.println("[Neuro-LT] AAC transcode failed: ${it.message}") }
            .getOrDefault(false)
        if (ok && aacOut.isFile && aacOut.length() in 1024L..MAX_DIRECT_BYTES) {
            return@withContext DesktopPreparedAudio(
                file = aacOut,
                ext = "aac",
                totalBytes = aacOut.length(),
                isTemp = true,
            )
        }
        runCatching { aacOut.delete() }

        if (file.length() <= MAX_DIRECT_BYTES) {
            DesktopPreparedAudio(
                file = file,
                ext = ext.ifBlank { "mp3" },
                totalBytes = file.length(),
                isTemp = false,
            )
        } else {
            null
        }
    }

    private fun transcodeToAacAdts(inputFile: File, outputFile: File): Boolean {
        var grabber: FFmpegFrameGrabber? = null
        var recorder: FFmpegFrameRecorder? = null
        return try {
            grabber = FFmpegFrameGrabber(inputFile).apply {
                sampleRate = TARGET_SAMPLE_RATE
                audioChannels = TARGET_CHANNELS
                sampleFormat = AV_SAMPLE_FMT_S16
                start()
            }
            recorder = FFmpegFrameRecorder(outputFile, 0, 0, TARGET_CHANNELS).apply {
                format = "adts"
                audioCodecName = "aac"
                audioBitrate = TARGET_BITRATE
                sampleRate = TARGET_SAMPLE_RATE
                audioChannels = TARGET_CHANNELS
                setInterleaved(true)
                start()
            }
            var framesWritten = 0L
            while (true) {
                val frame = grabber.grabSamples() ?: break
                if (frame.timestamp > MAX_TRANSCODE_DURATION_US) break
                val shorts = frame.samples?.firstOrNull() as? ShortBuffer ?: continue
                if (!shorts.hasRemaining()) continue
                recorder.recordSamples(TARGET_SAMPLE_RATE, TARGET_CHANNELS, shorts)
                framesWritten++
                if (framesWritten % 64L == 0L && outputFile.length() > MAX_DIRECT_BYTES) {
                    return false
                }
            }
            recorder.stop()
            outputFile.isFile && outputFile.length() > 1024L && outputFile.length() <= MAX_DIRECT_BYTES
        } finally {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            runCatching { grabber?.stop() }
            runCatching { grabber?.close() }
        }
    }
}

/**
 * Thread-safe random-access chunk buffer backed by a temp file.
 * Exposes contiguous byte availability so FFmpeg can start decoding while chunks arrive.
 */
class DesktopProgressiveChunkBuffer(
    val trackId: String,
    val file: File,
    val totalBytes: Long,
    val chunkSize: Int,
    val totalChunks: Int,
) {
    private val lock = ReentrantLock()
    private val dataAvailable = lock.newCondition()
    private val received = BitSet(totalChunks)
    private var raf: RandomAccessFile? = RandomAccessFile(file, "rw")
    @Volatile private var closed = false
    @Volatile var contiguousBytes: Long = 0L
        private set
    @Volatile var receivedCount: Int = 0
        private set

    val fraction: Float
        get() = if (totalChunks <= 0) 0f else (receivedCount.toFloat() / totalChunks).coerceIn(0f, 1f)

    val isComplete: Boolean
        get() = receivedCount >= totalChunks && totalChunks > 0

    fun writeChunk(chunkIndex: Int, data: ByteArray) {
        if (closed || chunkIndex !in 0 until totalChunks) return
        lock.withLock {
            if (closed) return
            val target = raf ?: return
            if (!received.get(chunkIndex)) {
                val offset = chunkIndex.toLong() * chunkSize.toLong()
                runCatching {
                    target.seek(offset)
                    target.write(data)
                    received.set(chunkIndex)
                    receivedCount++
                }
                var nextIdx = (contiguousBytes / chunkSize.toLong()).toInt()
                while (nextIdx < totalChunks && received.get(nextIdx)) {
                    nextIdx++
                }
                contiguousBytes = min(totalBytes, nextIdx.toLong() * chunkSize.toLong())
                dataAvailable.signalAll()
            }
        }
    }

    fun readAt(position: Long, dest: ByteArray, offset: Int, length: Int, timeoutMs: Long = 15_000L): Int {
        if (position >= totalBytes) return -1
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        lock.withLock {
            while (!closed && position >= contiguousBytes && !isComplete) {
                val remainingNs = deadline - System.nanoTime()
                if (remainingNs <= 0L) return -1
                try {
                    dataAvailable.awaitNanos(remainingNs)
                } catch (_: InterruptedException) {
                    return -1
                }
            }
            if (closed) return -1
            val available = min(totalBytes - position, (contiguousBytes - position).coerceAtLeast(0L))
            if (available <= 0L) return -1
            val toRead = min(length.toLong(), available).toInt()
            val target = raf ?: return -1
            target.seek(position)
            return target.read(dest, offset, toRead)
        }
    }

    fun openBlockingInputStream(timeoutMs: Long = 15_000L): InputStream = object : InputStream() {
        private var pos = 0L
        private val single = ByteArray(1)

        override fun read(): Int {
            val r = read(single, 0, 1)
            return if (r <= 0) -1 else single[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            val r = readAt(pos, b, off, len, timeoutMs)
            if (r > 0) pos += r
            return r
        }
    }

    fun closeAndDelete() {
        lock.withLock {
            closed = true
            runCatching { raf?.close() }
            raf = null
            dataAvailable.signalAll()
        }
        runCatching { file.delete() }
    }
}

/**
 * Progressive FFmpeg + Java Sound live stream player for desktop Listen Together listeners.
 */
class DesktopListenStreamPlayer(
    private val onError: (String) -> Unit,
) {
    @Volatile var outputDeviceId: String? = null
    @Volatile private var volume: Float = 1f
    @Volatile private var desiredPlaying: Boolean = false
    @Volatile private var pendingSeekMs: Long? = null
    @Volatile private var currentPosMs: Long = 0L
    @Volatile private var runToken: Int = 0
    @Volatile private var preparedForTrack: String? = null
    @Volatile private var worker: Thread? = null
    @Volatile private var audioLine: SourceDataLine? = null
    @Volatile private var activeBuffer: DesktopProgressiveChunkBuffer? = null

    val isPrepared: Boolean
        get() = preparedForTrack != null

    fun createBuffer(meta: SharedTrackMeta): DesktopProgressiveChunkBuffer {
        stopInternal()
        val dir = File(System.getProperty("java.io.tmpdir"), "neuro_lt_rx").apply { mkdirs() }
        dir.listFiles()?.forEach { runCatching { it.delete() } }
        val file = File(dir, "rx_${meta.trackId}.${meta.ext.ifBlank { "mp3" }}")
        return DesktopProgressiveChunkBuffer(
            trackId = meta.trackId,
            file = file,
            totalBytes = meta.fileSizeBytes,
            chunkSize = meta.chunkSize,
            totalChunks = meta.totalChunks,
        ).also { activeBuffer = it }
    }

    fun bufferFor(trackId: String): DesktopProgressiveChunkBuffer? =
        activeBuffer?.takeIf { it.trackId == trackId }

    fun maybeStartPrepared(meta: SharedTrackMeta) {
        val buf = activeBuffer?.takeIf { it.trackId == meta.trackId } ?: return
        if (preparedForTrack == meta.trackId) return
        val minStartBytes = min(meta.fileSizeBytes, 96L * 1024L)
        if (buf.contiguousBytes < minStartBytes && !buf.isComplete) return

        preparedForTrack = meta.trackId
        val token = ++runToken
        worker = Thread({ decodeLoop(buf, meta, token) }, "Neuro-LT-Stream").apply {
            isDaemon = true
            start()
        }
    }

    fun applySync(playing: Boolean, targetPosMs: Long, forceSeek: Boolean) {
        desiredPlaying = playing
        val clamped = targetPosMs.coerceAtLeast(0L)
        if (forceSeek || preparedForTrack == null) {
            pendingSeekMs = clamped
            if (preparedForTrack == null) currentPosMs = clamped
        }
    }

    fun setVolume(newVol: Float) {
        volume = newVol.coerceIn(0f, 1f)
        audioLine?.let(::applyVolume)
    }

    fun currentPositionMs(): Long = currentPosMs.coerceAtLeast(0L)

    fun release() {
        stopInternal()
    }

    private fun stopInternal() {
        runToken++
        preparedForTrack = null
        pendingSeekMs = null
        currentPosMs = 0L
        val running = worker
        audioLine?.let { line ->
            runCatching {
                line.stop()
                line.flush()
                line.close()
            }
        }
        audioLine = null
        activeBuffer?.closeAndDelete()
        activeBuffer = null
        if (running != null && running !== Thread.currentThread()) {
            runCatching { running.join(500) }
        }
        worker = null
    }

    private fun openGrabber(buf: DesktopProgressiveChunkBuffer, meta: SharedTrackMeta): Pair<FFmpegFrameGrabber, Boolean> {
        val fromFile = buf.isComplete
        val grabber = if (fromFile) {
            FFmpegFrameGrabber(buf.file)
        } else {
            FFmpegFrameGrabber(buf.openBlockingInputStream(), 512 * 1024).apply {
                if (meta.ext.equals("aac", ignoreCase = true)) {
                    format = "aac"
                }
            }
        }
        grabber.sampleFormat = AV_SAMPLE_FMT_S16
        grabber.start()
        return grabber to fromFile
    }

    private fun applyVolume(target: SourceDataLine) {
        runCatching {
            val control = target.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
            val gain = if (volume <= 0.0001f) control.minimum else 20.0 * kotlin.math.log10(volume.toDouble())
            control.value = gain.toFloat().coerceIn(control.minimum, control.maximum)
        }
    }

    private fun decodeLoop(buf: DesktopProgressiveChunkBuffer, meta: SharedTrackMeta, token: Int) {
        var grabber: FFmpegFrameGrabber? = null
        var openedFromFile = false
        var line: SourceDataLine? = null
        var decodedFrames = 0L
        var lastRate = 44_100
        var lastChannels = 2
        var sampleBuffer = ByteArray(16 * 1024)

        try {
            val opened = openGrabber(buf, meta)
            grabber = opened.first
            openedFromFile = opened.second
            lastRate = grabber.sampleRate.takeIf { it > 0 } ?: 44_100
            lastChannels = grabber.audioChannels.coerceAtLeast(1)

            fun ensureLine(): SourceDataLine {
                line?.let { return it }
                val format = AudioFormat(lastRate.toFloat(), 16, lastChannels, true, false)
                val mixer = AudioDevices.resolve(outputDeviceId)
                val created = if (mixer != null) {
                    AudioSystem.getSourceDataLine(format, mixer)
                } else {
                    AudioSystem.getSourceDataLine(format)
                }
                created.open(format, (lastRate * lastChannels * 2 * 0.35).toInt().coerceAtLeast(8192))
                applyVolume(created)
                if (desiredPlaying) created.start()
                line = created
                audioLine = created
                return created
            }

            fun reopenAndSeek(targetMs: Long) {
                runCatching { grabber?.stop() }
                runCatching { grabber?.close() }
                val next = openGrabber(buf, meta)
                grabber = next.first
                openedFromFile = next.second
                lastRate = grabber?.sampleRate?.takeIf { it > 0 } ?: lastRate
                lastChannels = grabber?.audioChannels?.coerceAtLeast(1) ?: lastChannels
                decodedFrames = 0L
                currentPosMs = 0L
                if (openedFromFile) {
                    runCatching { grabber?.setTimestamp(targetMs * 1000L) }
                    currentPosMs = targetMs
                }
            }

            while (token == runToken) {
                val seekTarget = pendingSeekMs
                if (seekTarget != null) {
                    pendingSeekMs = null
                    val cur = currentPosMs
                    if (openedFromFile) {
                        runCatching { grabber?.setTimestamp(seekTarget * 1000L) }
                        currentPosMs = seekTarget
                        line?.flush()
                    } else if (buf.isComplete || seekTarget < cur - 1_500L) {
                        reopenAndSeek(seekTarget)
                        line?.flush()
                        if (!openedFromFile && seekTarget > 500L) {
                            // Fast-discard forward to target timestamp
                            while (token == runToken && currentPosMs + 200L < seekTarget) {
                                val f = grabber?.grabSamples() ?: break
                                val tsMs = f.timestamp / 1000L
                                if (tsMs > 0L) currentPosMs = tsMs
                            }
                        }
                    } else if (seekTarget > cur + 1_200L) {
                        line?.flush()
                        while (token == runToken && currentPosMs + 200L < seekTarget) {
                            val f = grabber?.grabSamples() ?: break
                            val tsMs = f.timestamp / 1000L
                            if (tsMs > 0L) currentPosMs = tsMs
                        }
                    }
                    continue
                }

                if (!desiredPlaying) {
                    line?.let { if (it.isRunning) it.stop() }
                    Thread.sleep(35)
                    continue
                }

                val activeGrabber = grabber ?: break
                val grabbed = activeGrabber.grabSamples() ?: break
                val samples = grabbed.samples
                val shorts = samples?.firstOrNull() as? ShortBuffer
                if (shorts == null || !shorts.hasRemaining()) continue

                val activeLine = ensureLine()
                if (!activeLine.isRunning) activeLine.start()

                val count = shorts.remaining()
                val byteCount = count * 2
                if (sampleBuffer.size < byteCount) {
                    sampleBuffer = ByteArray(byteCount)
                }
                for (i in 0 until count) {
                    val v = shorts.get().toInt()
                    sampleBuffer[i * 2] = (v and 0xFF).toByte()
                    sampleBuffer[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
                }
                var offset = 0
                while (offset < byteCount && token == runToken) {
                    if (!desiredPlaying) break
                    if (pendingSeekMs != null && abs(pendingSeekMs!! - currentPosMs) > 800L) break
                    offset += activeLine.write(sampleBuffer, offset, byteCount - offset)
                }

                decodedFrames += (count / lastChannels.coerceAtLeast(1))
                val tsMs = grabbed.timestamp / 1000L
                currentPosMs = if (tsMs > 0L) tsMs else (decodedFrames * 1000L / lastRate.coerceAtLeast(1))
            }
            if (token == runToken) {
                runCatching { line?.drain() }
            }
        } catch (err: Exception) {
            if (token == runToken) {
                onError(err.message ?: err.javaClass.simpleName)
            }
        } finally {
            runCatching { grabber?.stop() }
            runCatching { grabber?.close() }
            runCatching {
                line?.stop()
                line?.close()
            }
            if (audioLine === line) audioLine = null
            if (token == runToken) worker = null
        }
    }
}

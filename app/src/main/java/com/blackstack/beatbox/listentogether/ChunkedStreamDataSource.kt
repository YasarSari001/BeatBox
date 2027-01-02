package com.blackstack.beatbox.listentogether

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.util.BitSet
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.min

/**
 * Random-access chunk receiver backed by a temp file. Exposes contiguous byte availability
 * so ExoPlayer can begin playing progressively while encrypted chunks arrive worldwide.
 */
class ProgressiveChunkBuffer(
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
                // Advance contiguous watermark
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
        if (position >= totalBytes) return C.RESULT_END_OF_INPUT
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        lock.withLock {
            while (!closed && position >= contiguousBytes && !isComplete) {
                val remainingNs = deadline - System.nanoTime()
                if (remainingNs <= 0L) return C.RESULT_END_OF_INPUT
                try {
                    dataAvailable.awaitNanos(remainingNs)
                } catch (_: InterruptedException) {
                    return C.RESULT_END_OF_INPUT
                }
            }
            if (closed) return C.RESULT_END_OF_INPUT
            val available = min(totalBytes - position, (contiguousBytes - position).coerceAtLeast(0L))
            if (available <= 0L) return C.RESULT_END_OF_INPUT
            val toRead = min(length.toLong(), available).toInt()
            val target = raf ?: return C.RESULT_END_OF_INPUT
            target.seek(position)
            return target.read(dest, offset, toRead)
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

@OptIn(UnstableApi::class)
class ChunkedStreamDataSource(
    private val buffer: ProgressiveChunkBuffer,
) : BaseDataSource(/* isNetwork = */ true) {
    private var uri: Uri? = null
    private var position: Long = 0L
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        transferInitializing(dataSpec)
        position = dataSpec.position
        opened = true
        transferStarted(dataSpec)
        val remaining = (buffer.totalBytes - position).coerceAtLeast(0L)
        return if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            min(remaining, dataSpec.length)
        } else {
            remaining
        }
    }

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val read = buffer.readAt(position, target, offset, length)
        if (read > 0) {
            position += read
            bytesTransferred(read)
        }
        return read
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        if (opened) {
            opened = false
            transferEnded()
        }
        uri = null
    }
}

/**
 * Dedicated Media3 ExoPlayer playing the listener's progressive chunked live stream.
 */
@OptIn(UnstableApi::class)
class ListenTogetherStreamPlayer(
    private val context: Context,
    private val onError: (String) -> Unit,
) {
    private var player: ExoPlayer? = null
    private var activeBuffer: ProgressiveChunkBuffer? = null
    private var preparedForTrack: String? = null
    private var desiredPlaying: Boolean = false
    private var pendingSeekMs: Long? = null
    @Volatile private var volume: Float = 1f

    val isPrepared: Boolean
        get() = preparedForTrack != null

    fun createBuffer(meta: SharedTrackMeta): ProgressiveChunkBuffer {
        stopInternal()
        val dir = File(context.cacheDir, "listen_together_rx").apply { mkdirs() }
        dir.listFiles()?.forEach { runCatching { it.delete() } }
        val file = File(dir, "rx_${meta.trackId}.${meta.ext.ifBlank { "mp3" }}")
        return ProgressiveChunkBuffer(
            trackId = meta.trackId,
            file = file,
            totalBytes = meta.fileSizeBytes,
            chunkSize = meta.chunkSize,
            totalChunks = meta.totalChunks,
        ).also { activeBuffer = it }
    }

    fun bufferFor(trackId: String): ProgressiveChunkBuffer? =
        activeBuffer?.takeIf { it.trackId == trackId }

    suspend fun maybeStartPrepared(meta: SharedTrackMeta) = withContext(Dispatchers.Main) {
        val buf = activeBuffer?.takeIf { it.trackId == meta.trackId } ?: return@withContext
        if (preparedForTrack == meta.trackId) return@withContext
        val minStartBytes = min(meta.fileSizeBytes, 144L * 1024L)
        if (buf.contiguousBytes < minStartBytes && !buf.isComplete) return@withContext

        preparedForTrack = meta.trackId
        val exo = ensurePlayer()
        val factory = DataSource.Factory { ChunkedStreamDataSource(buf) }
        val mediaItem = MediaItem.fromUri(Uri.fromFile(buf.file))
        val source = ProgressiveMediaSource.Factory(factory).createMediaSource(mediaItem)
        exo.setMediaSource(source)
        exo.prepare()
        pendingSeekMs?.let {
            exo.seekTo(it.coerceAtLeast(0L))
            pendingSeekMs = null
        }
        exo.volume = volume
        exo.playWhenReady = desiredPlaying
    }

    suspend fun applySync(playing: Boolean, targetPosMs: Long, forceSeek: Boolean) =
        withContext(Dispatchers.Main) {
            desiredPlaying = playing
            val exo = player
            if (exo == null || preparedForTrack == null) {
                pendingSeekMs = targetPosMs.coerceAtLeast(0L)
                return@withContext
            }
            if (forceSeek) {
                exo.seekTo(targetPosMs.coerceAtLeast(0L))
            }
            exo.playWhenReady = playing
        }

    suspend fun setVolume(newVol: Float) = withContext(Dispatchers.Main) {
        volume = newVol.coerceIn(0f, 1f)
        player?.volume = volume
    }

    suspend fun currentPositionMs(): Long = withContext(Dispatchers.Main) {
        player?.currentPosition?.coerceAtLeast(0L) ?: (pendingSeekMs ?: 0L)
    }

    suspend fun release() = withContext(Dispatchers.Main) {
        stopInternal()
        player?.release()
        player = null
    }

    private fun stopInternal() {
        preparedForTrack = null
        pendingSeekMs = null
        player?.stop()
        player?.clearMediaItems()
        activeBuffer?.closeAndDelete()
        activeBuffer = null
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        return ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, true)
            .build()
            .apply {
                volume = this@ListenTogetherStreamPlayer.volume
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        onError(error.message ?: "Stream playback error")
                    }
                })
            }.also { player = it }
    }
}

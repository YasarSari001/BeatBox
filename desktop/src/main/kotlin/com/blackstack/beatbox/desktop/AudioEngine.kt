package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.EQPreset
import com.blackstack.beatbox.audio.CrossfadeCurve
import com.blackstack.beatbox.audio.EQ_BAND_FREQUENCIES_HZ
import com.blackstack.beatbox.audio.EQ_MAX_DB
import com.blackstack.beatbox.audio.EQ_MIN_DB
import com.blackstack.beatbox.audio.EQ_PREAMP_MAX_DB
import com.blackstack.beatbox.audio.EQ_PREAMP_MIN_DB
import com.blackstack.beatbox.audio.EqualizerMath
import com.blackstack.beatbox.audio.ReverbEnvironment
import com.blackstack.beatbox.audio.SpatialAudioConfig
import com.blackstack.beatbox.audio.SpatialAudioMath
import com.blackstack.beatbox.audio.defaultTenBandGainsDb
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import javax.sound.sampled.SourceDataLine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Masaüstü çalma motoru.
 *
 * Java Sound kullanır; MP3 ve OGG desteği sınıf yolundaki MP3SPI/VorbisSPI
 * sağlayıcılarından gelir. Bu yüzden harici bir oynatıcı kurulumu gerekmez.
 *
 * Tüm çözme işi ayrı bir iş parçacığında yapılır; UI yalnızca
 * [positionSeconds], [isPlaying] ve görselleştirici değerlerini okur.
 */
class AudioEngine {

    @Volatile private var worker: Thread? = null
    @Volatile private var line: SourceDataLine? = null
    @Volatile private var runToken = 0
    @Volatile private var paused = false
    @Volatile private var framesPlayed = 0L
    @Volatile private var sampleRate = 44_100f
    @Volatile private var volume = 0.8f
    @Volatile private var eqPreset: EQPreset = EQPreset.NONE
    @Volatile private var customTenBandsDb: FloatArray = FloatArray(EQ_BAND_FREQUENCIES_HZ.size)
    @Volatile private var preampDb: Float = 0f
    @Volatile private var channelBalance: Float = 0f
    @Volatile private var currentChain: EqChain? = null
    @Volatile private var currentGain = 1f
    @Volatile private var nextGain = 1f
    @Volatile private var trackDuration = 0.0

    /** Parçalar arası geçiş süresi (saniye). 0 = boşluksuz (gapless) geçiş. */
    @Volatile var crossfadeSeconds: Float = 0f

    /** DJ crossfade transition curve. */
    @Volatile var crossfadeCurve: CrossfadeCurve = CrossfadeCurve.CONSTANT_POWER

    /** Spatial reverb, mono downmix, and night mode DRC configuration. */
    @Volatile var spatialConfig: SpatialAudioConfig = SpatialAudioConfig()

    /**
     * Oynatma hızı (0.5× … 2×). Hız değişikliği çalan parçaya anında uygulanır;
     * yeniden örnekleme nedeniyle ses perdesi de hızla birlikte değişir.
     */
    @Volatile var speed: Float = 1f
        private set

    /** Oynatma hızını 0.5×–2× aralığına sınırlayarak ayarlar. */
    fun setSpeed(value: Float) {
        speed = value.coerceIn(0.5f, 2f)
    }

    /** ReplayGain etiketlerini ses seviyesine uygula. */
    @Volatile var replayGainEnabled: Boolean = false

    /** Seçili çıkış cihazının kimliği; `null`/boş = sistem varsayılanı. */
    @Volatile var outputDeviceId: String? = null

    /** ReplayGain okuyucu; Main tarafından etiket modülüne bağlanır. */
    var replayGainProvider: ((File) -> Float?)? = null

    /** Sıradaki parçayı hazırlar; crossfade/gapless için gereklidir. */
    var onTrackChange: ((File, Double) -> Unit)? = null

    @Volatile private var nextFile: File? = null
    @Volatile private var nextDuration = 0.0

    /** Görselleştirici için 15 bantlık enerji (0..1). */
    @Volatile var bands: FloatArray = FloatArray(BAND_COUNT)
        private set

    /** Görselleştirici için toplam ses seviyesi (0..1). */
    @Volatile var level: Float = 0f
        private set

    /** Parça doğal olarak sona erdiğinde çağrılır. */
    var onCompleted: (() -> Unit)? = null

    /** Dosya açılamazsa/çözülemezse çağrılır. */
    var onError: ((String) -> Unit)? = null

    val isPlaying: Boolean get() = worker != null

    fun positionSeconds(): Double {
        val rate = sampleRate
        return if (rate <= 0f) 0.0 else framesPlayed.toDouble() / rate
    }

    fun play(file: File, startSeconds: Double = 0.0, durationSeconds: Double = 0.0) {
        stop()
        nextFile = null
        trackDuration = durationSeconds
        currentGain = if (replayGainEnabled) {
            TagEditor.gainMultiplier(replayGainProvider?.invoke(file))
        } else 1f
        val token = runToken
        paused = false
        worker = Thread({ run(file, startSeconds, token) }, "BeatBox-Audio").apply {
            isDaemon = true
            start()
        }
    }

    /**
     * Sıradaki parçayı bildirir. Parça bitmeden önce açılıp crossfade/gapless
     * geçişte kullanılır. [durationSeconds] yeni parçanın süresidir.
     */
    fun prepareNext(file: File?, durationSeconds: Double = 0.0) {
        nextFile = file
        nextDuration = durationSeconds
        nextGain = if (file != null && replayGainEnabled) {
            TagEditor.gainMultiplier(replayGainProvider?.invoke(file))
        } else 1f
    }

    fun pause() {
        paused = true
    }

    fun resume() {
        if (worker == null) return
        paused = false
        line?.start()
    }

    fun stop() {
        runToken += 1
        paused = false
        val running = worker
        line?.let { current ->
            runCatching {
                current.stop()
                current.flush()
                current.close()
            }
        }
        line = null
        if (running != null && running !== Thread.currentThread()) {
            runCatching { running.join(400) }
        }
        worker = null
        framesPlayed = 0
        bands = FloatArray(BAND_COUNT)
        level = 0f
    }

    /** 0..1 arası doğrusal ses seviyesi. */
    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        line?.let { applyVolume(it) }
    }

    /** Ekolayzer ön ayarı; çalan sesin üzerine anında uygulanır. */
    fun setEqPreset(preset: EQPreset) {
        eqPreset = preset
        currentChain = null
    }

    /** Özel ekolayzer kazançlarını (-10..+10 dB) günceller (3 banttan 10 banda uyarlanır). */
    fun setCustomEq(lowDb: Double, midDb: Double, highDb: Double) {
        val upgraded = EqualizerMath.upgradeLegacyThreeBandToTen(
            lowDb.toFloat(),
            midDb.toFloat(),
            highDb.toFloat(),
        )
        setTenBandEq(upgraded)
    }

    /** 10-band graphic EQ gains (-12..+12 dB). */
    fun setTenBandEq(bandsDb: FloatArray) {
        val safe = FloatArray(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
            bandsDb.getOrElse(idx) { 0f }.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
        }
        customTenBandsDb = safe
        if (eqPreset == EQPreset.CUSTOM) currentChain = null
    }

    fun setPreampDb(db: Float) {
        preampDb = db.coerceIn(EQ_PREAMP_MIN_DB, EQ_PREAMP_MAX_DB)
        currentChain = null
    }

    fun setChannelBalance(balance: Float) {
        channelBalance = balance.coerceIn(-1f, 1f)
    }

    /** Dosyanın yaklaşık süresi (saniye); bilinmiyorsa 0. */
    fun durationSeconds(file: File): Double = runCatching {
        AudioSystem.getAudioInputStream(file).use { stream ->
            val length = stream.frameLength
            val rate = stream.format.frameRate
            if (length > 0L && rate > 0f) length / rate.toDouble() else estimateByBitrate(file)
        }
    }.getOrElse { estimateByBitrate(file) }

    private fun estimateByBitrate(file: File): Double {
        val bitrate = runCatching {
            AudioSystem.getAudioFileFormat(file).properties()["bitrate"] as? Int
        }.getOrNull() ?: 192_000
        if (bitrate <= 0) return 0.0
        return file.length() * 8.0 / bitrate
    }

    private fun applyVolume(target: SourceDataLine) {
        runCatching {
            val control = target.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
            val gain = if (volume <= 0.0001f) control.minimum else 20.0 * kotlin.math.log10(volume.toDouble())
            control.value = gain.toFloat().coerceIn(control.minimum, control.maximum)
        }
    }

    private fun run(file: File, startSeconds: Double, token: Int) {
        var completed = false
        try {
            val base = AudioSystem.getAudioInputStream(file).use { it.format }
            val pcm = AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                base.sampleRate,
                16,
                base.channels,
                base.channels * 2,
                base.sampleRate,
                false,
            )
            var stream: javax.sound.sampled.AudioInputStream = openConverted(file, pcm)
            stream.use { firstStream ->
                sampleRate = pcm.sampleRate
                val frameSize = pcm.frameSize
                framesPlayed = (startSeconds * pcm.sampleRate).toLong()

                var remainingSkip = framesPlayed * frameSize
                while (remainingSkip > 0 && token == runToken) {
                    val skipped = firstStream.skip(remainingSkip)
                    if (skipped <= 0L) break
                    remainingSkip -= skipped
                }

                val mixer = AudioDevices.resolve(outputDeviceId)
                val audioLine = if (mixer != null) {
                    AudioSystem.getSourceDataLine(pcm, mixer)
                } else {
                    AudioSystem.getSourceDataLine(pcm)
                }
                audioLine.open(pcm, (pcm.sampleRate * frameSize * 0.35).toInt().coerceAtLeast(4096))
                applyVolume(audioLine)
                audioLine.start()
                line = audioLine

                val meter = BandMeter(pcm.sampleRate)
                val buffer = ByteArray(8192)
                val fadeBuffer = ByteArray(8192)
                val resampled = ByteArray(32768)
                val fadeResampled = ByteArray(32768)
                val fadeFrames = (crossfadeSeconds.coerceAtLeast(0f) * pcm.sampleRate).toLong()
                var fadeDone = 0L
                var nextStream: javax.sound.sampled.AudioInputStream? = null
                var nextChain: EqChain? = null
                var nextResampler: PcmResampler? = null
                var resampler = PcmResampler(pcm.channels)
                var chain = currentChain ?: EqChain(
                    pcm.sampleRate, pcm.channels, eqPreset,
                    customTenBandsDb, preampDb.toDouble(),
                ).also { currentChain = it }
                val spatialProcessor = SpatialProcessor(pcm.sampleRate, pcm.channels)

                /** Sıradaki parçayı ana akış yapar; UI'ya yeni parçayı bildirir. */
                fun advance(): Boolean {
                    val upcoming = nextStream ?: return false
                    val upcomingFile = nextFile ?: return false
                    runCatching { stream.close() }
                    stream = upcoming
                    chain = nextChain ?: EqChain(
                        pcm.sampleRate, pcm.channels, eqPreset,
                        customTenBandsDb, preampDb.toDouble(),
                    )
                    currentChain = chain
                    resampler = nextResampler ?: PcmResampler(pcm.channels)
                    nextResampler = null
                    currentGain = nextGain
                    trackDuration = nextDuration
                    framesPlayed = if (fadeFrames > 0) fadeDone else 0L
                    val startedAt = framesPlayed / pcm.sampleRate.toDouble()
                    nextStream = null
                    nextChain = null
                    nextFile = null
                    fadeDone = 0L
                    onTrackChange?.invoke(upcomingFile, startedAt)
                    return true
                }

                while (token == runToken) {
                    if (paused) {
                        Thread.sleep(30)
                        continue
                    }
                    if (currentChain !== chain) {
                        chain = EqChain(
                            pcm.sampleRate, pcm.channels, eqPreset,
                            customTenBandsDb, preampDb.toDouble(),
                        ).also { currentChain = it }
                    }

                    val remaining = trackDuration * pcm.sampleRate - framesPlayed
                    if (nextStream == null && nextFile != null && trackDuration > 0 &&
                        remaining <= fadeFrames + pcm.sampleRate * 0.1
                    ) {
                        val upcomingFile = nextFile!!
                        val opened = runCatching { openConverted(upcomingFile, pcm) }.getOrNull()
                        if (opened != null) {
                            nextStream = opened
                            nextChain = EqChain(
                                pcm.sampleRate, pcm.channels, eqPreset,
                                customTenBandsDb, preampDb.toDouble(),
                            )
                            nextResampler = PcmResampler(pcm.channels)
                        } else {
                            nextFile = null
                        }
                    }

                    val read = stream.read(buffer)
                    if (read <= 0) {
                        if (nextStream == null && nextFile != null) {
                            nextStream = runCatching { openConverted(nextFile!!, pcm) }.getOrNull()
                            if (nextStream != null) {
                                nextChain = EqChain(
                                    pcm.sampleRate, pcm.channels, eqPreset,
                                    customTenBandsDb, preampDb.toDouble(),
                                )
                                nextResampler = PcmResampler(pcm.channels)
                            }
                        }
                        if (advance()) continue
                        completed = token == runToken
                        break
                    }

                    val dspActive = eqPreset != EQPreset.NONE || preampDb != 0f
                    if (dspActive) chain.process(buffer, read)
                    spatialProcessor.process(buffer, read, spatialConfig)
                    applyGainAndBalance(buffer, read, pcm.channels, currentGain, channelBalance)

                    val sourceFrames = read / frameSize
                    val speedNow = speed.coerceIn(0.5f, 2f)
                    val useResampler = speedNow != 1f
                    val target: ByteArray
                    val writeLength: Int
                    if (useResampler) {
                        target = resampled
                        writeLength = resampler.process(buffer, read, speedNow, resampled)
                    } else {
                        target = buffer
                        writeLength = read
                    }

                    if (nextStream != null && fadeFrames > 0) {
                        val nextRead = nextStream!!.read(fadeBuffer)
                        if (nextRead > 0) {
                            if (dspActive) nextChain?.process(fadeBuffer, nextRead)
                            applyGainAndBalance(fadeBuffer, nextRead, pcm.channels, nextGain, channelBalance)
                            val incoming: ByteArray
                            val incomingLength: Int
                            if (useResampler) {
                                incoming = fadeResampled
                                incomingLength = (nextResampler ?: PcmResampler(pcm.channels).also { nextResampler = it })
                                    .process(fadeBuffer, nextRead, speedNow, fadeResampled)
                            } else {
                                incoming = fadeBuffer
                                incomingLength = nextRead
                            }
                            val progress = (fadeDone.toFloat() / fadeFrames).coerceIn(0f, 1f)
                            mixFade(target, writeLength, incoming, incomingLength, progress)
                        }
                        fadeDone += sourceFrames
                    }

                    bands = meter.feed(target, writeLength, pcm.channels)
                    level = meter.lastLevel
                    var offset = 0
                    while (offset < writeLength && token == runToken) {
                        if (paused) {
                            Thread.sleep(20)
                            continue
                        }
                        offset += audioLine.write(target, offset, writeLength - offset)
                    }
                    framesPlayed += sourceFrames

                    if (nextStream != null && fadeFrames > 0 && fadeDone >= fadeFrames) {
                        advance()
                    }
                }

                runCatching { stream.close() }
                runCatching { audioLine.drain() }
                audioLine.stop()
                audioLine.close()
                if (line === audioLine) line = null
            }
        } catch (error: Exception) {
            if (token == runToken) {
                completed = false
                onError?.invoke(error.message ?: error.javaClass.simpleName)
            }
        } finally {
            val finishedToken = token == runToken
            if (finishedToken) {
                worker = null
                bands = FloatArray(BAND_COUNT)
                level = 0f
                nextFile = null
            }
            if (completed) onCompleted?.invoke()
        }
    }

    /** Dosyayı hedef 16 bit PCM biçimine çevirerek açar. */
    private fun openConverted(file: File, target: AudioFormat): javax.sound.sampled.AudioInputStream =
        AudioSystem.getAudioInputStream(target, AudioSystem.getAudioInputStream(file))

    /** 16 bit PCM tamponuna sabit kazanç ve isteğe bağlı sol/sağ kanal dengesi uygular. */
    private fun applyGainAndBalance(
        buffer: ByteArray,
        length: Int,
        channels: Int,
        gain: Float,
        balance: Float,
    ) {
        val (leftBal, rightBal) = EqualizerMath.channelVolumes(balance, 1f)
        val leftGain = gain * leftBal
        val rightGain = gain * rightBal
        if (leftGain in 0.999f..1.001f && rightGain in 0.999f..1.001f) return
        val safeChannels = channels.coerceAtLeast(1)
        var index = 0
        var ch = 0
        while (index + 1 < length) {
            val sample = ((buffer[index + 1].toInt() shl 8) or (buffer[index].toInt() and 0xFF)).toShort()
            val g = if (safeChannels >= 2 && ch == 1) rightGain else if (safeChannels >= 2 && ch == 0) leftGain else gain
            val value = (sample * g).toInt().coerceIn(-32_768, 32_767)
            buffer[index] = (value and 0xFF).toByte()
            buffer[index + 1] = ((value shr 8) and 0xFF).toByte()
            index += 2
            ch = (ch + 1) % safeChannels
        }
    }

    /**
     * Crossfade: seçili [crossfadeCurve] ile iki PCM tamponunu karıştırır.
     * [progress] 0 (yalnızca eski parça) → 1 (yalnızca yeni parça).
     */
    private fun mixFade(
        destination: ByteArray,
        destinationLength: Int,
        incoming: ByteArray,
        incomingLength: Int,
        progress: Float,
    ) {
        val (oldGain, newGain) = crossfadeCurve.gainsAt(progress)
        var index = 0
        while (index + 1 < destinationLength) {
            val old = ((destination[index + 1].toInt() shl 8) or (destination[index].toInt() and 0xFF)).toShort()
            val new = if (index + 1 < incomingLength) {
                ((incoming[index + 1].toInt() shl 8) or (incoming[index].toInt() and 0xFF)).toShort()
            } else 0
            val value = (old * oldGain + new * newGain).toInt().coerceIn(-32_768, 32_767)
            destination[index] = (value and 0xFF).toByte()
            destination[index + 1] = ((value shr 8) and 0xFF).toByte()
            index += 2
        }
    }
}

/** Görselleştiricinin çubuk sayısı. */
const val BAND_COUNT = 15

/**
 * 16 bit PCM üzerinde çalışan 10 bantlı ISO ekolayzer + preamp.
 */
private class EqChain(
    sampleRate: Float,
    private val channels: Int,
    preset: EQPreset,
    private val customTenBandsDb: FloatArray,
    private val preampDb: Double = 0.0,
) {

    private val preampLinear: Double = if (preampDb == 0.0) 1.0 else 10.0.pow(preampDb / 20.0)
    private val stages: List<Array<Biquad>> = buildStages(sampleRate, preset)

    private fun buildStages(rate: Float, preset: EQPreset): List<Array<Biquad>> {
        val fs = rate.toDouble().coerceAtLeast(8_000.0)
        val gains = if (preset == EQPreset.CUSTOM) customTenBandsDb else preset.defaultTenBandGainsDb()
        val lastIdx = EQ_BAND_FREQUENCIES_HZ.lastIndex
        return EQ_BAND_FREQUENCIES_HZ.indices.mapNotNull { idx ->
            val freqHz = EQ_BAND_FREQUENCIES_HZ[idx]
            val gainDb = gains.getOrElse(idx) { 0f }.toDouble()
            if (abs(gainDb) < 0.05) return@mapNotNull null
            when (idx) {
                0 -> Array(channels) { Biquad().lowShelf(fs, freqHz.toDouble(), gainDb) }
                lastIdx -> Array(channels) { Biquad().highShelf(fs, freqHz.toDouble(), gainDb) }
                else -> Array(channels) { Biquad().peaking(fs, freqHz.toDouble(), 1.41, gainDb) }
            }
        }
    }

    /** 16 bit little-endian örnekleri yerinde işler. */
    fun process(buffer: ByteArray, length: Int) {
        if (stages.isEmpty() && preampLinear == 1.0) return
        var index = 0
        var channel = 0
        while (index + 1 < length) {
            val sample = ((buffer[index + 1].toInt() shl 8) or (buffer[index].toInt() and 0xFF)).toShort()
            var value = (sample / 32_768.0) * preampLinear
            for (stage in stages) value = stage[channel].process(value)
            val clamped = (value * 32_768.0).toInt().coerceIn(-32_768, 32_767)
            buffer[index] = (clamped and 0xFF).toByte()
            buffer[index + 1] = ((clamped shr 8) and 0xFF).toByte()
            index += 2
            channel = (channel + 1) % channels
        }
    }
}

/** RBJ cookbook tabanlı ikinci derece süzgeç. */
private class Biquad {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun process(input: Double): Double {
        val output = b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1
        x1 = input
        y2 = y1
        y1 = output
        return output
    }

    fun lowShelf(fs: Double, freq: Double, gainDb: Double): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * (freq / fs).coerceIn(0.0001, 0.49)
        val cosW = cos(w0)
        val alpha = sin(w0) / 2.0 * sqrt(2.0)
        val sqrtA = sqrt(a)
        val a0 = (a + 1) + (a - 1) * cosW + 2 * sqrtA * alpha
        b0 = a * ((a + 1) - (a - 1) * cosW + 2 * sqrtA * alpha) / a0
        b1 = 2 * a * ((a - 1) - (a + 1) * cosW) / a0
        b2 = a * ((a + 1) - (a - 1) * cosW - 2 * sqrtA * alpha) / a0
        a1 = -2 * ((a - 1) + (a + 1) * cosW) / a0
        a2 = ((a + 1) + (a - 1) * cosW - 2 * sqrtA * alpha) / a0
        return this
    }

    fun highShelf(fs: Double, freq: Double, gainDb: Double): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * (freq / fs).coerceIn(0.0001, 0.49)
        val cosW = cos(w0)
        val alpha = sin(w0) / 2.0 * sqrt(2.0)
        val sqrtA = sqrt(a)
        val a0 = (a + 1) - (a - 1) * cosW + 2 * sqrtA * alpha
        b0 = a * ((a + 1) + (a - 1) * cosW + 2 * sqrtA * alpha) / a0
        b1 = -2 * a * ((a - 1) + (a + 1) * cosW) / a0
        b2 = a * ((a + 1) + (a - 1) * cosW - 2 * sqrtA * alpha) / a0
        a1 = 2 * ((a - 1) - (a + 1) * cosW) / a0
        a2 = ((a + 1) - (a - 1) * cosW - 2 * sqrtA * alpha) / a0
        return this
    }

    fun peaking(fs: Double, freq: Double, q: Double, gainDb: Double): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * (freq / fs).coerceIn(0.0001, 0.49)
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.1))
        val a0 = 1 + alpha / a
        b0 = (1 + alpha * a) / a0
        b1 = (-2 * cosW) / a0
        b2 = (1 - alpha * a) / a0
        a1 = (-2 * cosW) / a0
        a2 = (1 - alpha / a) / a0
        return this
    }
}

private fun Double.pow(exponent: Double): Double = Math.pow(this, exponent)

/**
 * Lightweight stereo PCM processor providing Mono downmix, Night Mode DRC,
 * and acoustic room/concert feedback comb reverb.
 */
private class SpatialProcessor(sampleRate: Float, private val channels: Int) {
    private val maxDelay = (sampleRate * 0.11f).toInt().coerceAtLeast(1024)
    private val combL = FloatArray(maxDelay)
    private val combR = FloatArray(maxDelay)
    private var idxL = 0
    private var idxR = 0
    private val delayBase = sampleRate.coerceAtLeast(8_000f)

    fun process(buffer: ByteArray, length: Int, config: SpatialAudioConfig) {
        if (config.reverb == ReverbEnvironment.NONE && !config.monoAudio && !config.nightModeDrc) return
        val safeChannels = channels.coerceAtLeast(1)
        val (wet, feedback, dL, dR) = when (config.reverb) {
            ReverbEnvironment.NONE -> Quad(0f, 0f, 1, 1)
            ReverbEnvironment.SMALL_ROOM -> Quad(0.18f, 0.34f, (delayBase * 0.022f).toInt(), (delayBase * 0.029f).toInt())
            ReverbEnvironment.STUDIO -> Quad(0.24f, 0.42f, (delayBase * 0.032f).toInt(), (delayBase * 0.041f).toInt())
            ReverbEnvironment.CONCERT_HALL -> Quad(0.32f, 0.56f, (delayBase * 0.055f).toInt(), (delayBase * 0.071f).toInt())
            ReverbEnvironment.LARGE_ARENA -> Quad(0.38f, 0.65f, (delayBase * 0.079f).toInt(), (delayBase * 0.097f).toInt())
        }
        val lenL = dL.coerceIn(16, maxDelay - 1)
        val lenR = dR.coerceIn(16, maxDelay - 1)

        var pos = 0
        val frameBytes = safeChannels * 2
        while (pos + frameBytes <= length) {
            var left = ((buffer[pos + 1].toInt() shl 8) or (buffer[pos].toInt() and 0xFF)).toShort() / 32_768.0
            var right = if (safeChannels >= 2) {
                ((buffer[pos + 3].toInt() shl 8) or (buffer[pos + 2].toInt() and 0xFF)).toShort() / 32_768.0
            } else left

            if (config.reverb != ReverbEnvironment.NONE) {
                val readL = combL[idxL].toDouble()
                val readR = combR[idxR].toDouble()
                combL[idxL] = (left + readL * feedback).toFloat().coerceIn(-1f, 1f)
                combR[idxR] = (right + readR * feedback).toFloat().coerceIn(-1f, 1f)
                idxL = (idxL + 1) % lenL
                idxR = (idxR + 1) % lenR
                left = left * (1.0 - wet) + readL * wet
                right = right * (1.0 - wet) + readR * wet
            }

            if (config.monoAudio) {
                val mono = SpatialAudioMath.applyMonoDownmix(left, right)
                left = mono
                right = mono
            }

            if (config.nightModeDrc) {
                left = SpatialAudioMath.applyNightDrcSample(left)
                right = SpatialAudioMath.applyNightDrcSample(right)
            }

            val outL = (left * 32_768.0).toInt().coerceIn(-32_768, 32_767)
            buffer[pos] = (outL and 0xFF).toByte()
            buffer[pos + 1] = ((outL shr 8) and 0xFF).toByte()
            if (safeChannels >= 2) {
                val outR = (right * 32_768.0).toInt().coerceIn(-32_768, 32_767)
                buffer[pos + 2] = (outR and 0xFF).toByte()
                buffer[pos + 3] = ((outR shr 8) and 0xFF).toByte()
            }
            pos += frameBytes
        }
    }

    private data class Quad(val wet: Float, val feedback: Float, val dL: Int, val dR: Int)
}

/**
 * PCM tamponundan 15 bantlık enerji çıkarır.
 *
 * Her bant için tek kutuplu alçak geçiren süzgeç koşar; komşu iki süzgecin
 * farkı o bandın enerjisini verir. Sonuç hızlı yükselip yavaş düşer, böylece
 * çubuklar titremek yerine akıcı hareket eder.
 */
private class BandMeter(sampleRate: Float) {

    private val cutoffs = floatArrayOf(
        55f, 85f, 125f, 180f, 260f, 370f, 520f, 740f,
        1_000f, 1_400f, 2_000f, 2_900f, 4_200f, 6_200f, 9_500f,
    )
    private val coeff = FloatArray(BAND_COUNT) { index ->
        (1.0 - exp(-2.0 * PI * cutoffs[index] / sampleRate.toDouble())).toFloat().coerceIn(0.0005f, 0.9f)
    }
    private val state = FloatArray(BAND_COUNT)
    private val smoothed = FloatArray(BAND_COUNT)
    private val outputBuffers = Array(2) { FloatArray(BAND_COUNT) }
    private var outputIndex = 0

    var lastLevel: Float = 0f
        private set

    fun feed(buffer: ByteArray, length: Int, channels: Int): FloatArray {
        var sum = 0.0
        var frames = 0
        var index = 0
        val safeChannels = channels.coerceAtLeast(1)
        while (index + 1 < length) {
            var mono = 0f
            for (channel in 0 until safeChannels) {
                val position = index + channel * 2
                if (position + 1 >= length) break
                val sample = ((buffer[position + 1].toInt() shl 8) or (buffer[position].toInt() and 0xFF)).toShort()
                mono += sample / 32_768.0f
            }
            mono /= safeChannels
            sum += (mono * mono).toDouble()
            frames++

            var previous = 0f
            for (band in 0 until BAND_COUNT) {
                state[band] += coeff[band] * (mono - state[band])
                val diff = state[band] - previous
                previous = state[band]
                val magnitude = abs(diff)
                smoothed[band] = if (magnitude > smoothed[band]) {
                    smoothed[band] + (magnitude - smoothed[band]) * 0.6f
                } else {
                    smoothed[band] * 0.82f
                }
            }
            index += safeChannels * 2
        }

        lastLevel = if (frames == 0) 0f else sqrt(sum / frames).toFloat().coerceIn(0f, 1f)

        val next = outputIndex xor 1
        outputIndex = next
        val result = outputBuffers[next]
        for (band in 0 until BAND_COUNT) {
            // Yüksek bantlar doğal olarak daha zayıf: hafif telafi + kırpma.
            val boost = 1f + band * 0.09f
            result[band] = (smoothed[band] * 26f * boost).coerceIn(0f, 1f)
        }
        return result
    }
}

/**
 * 16 bit PCM akışını [speed] oranında yeniden örnekler.
 *
 * Hız > 1 kaynak örnekleri daha hızlı tüketip kısa tampon üretir; hız < 1
 * daha uzun tampon üretir. Perde hız ile birlikte değişir (teyp etkisi).
 * Tampon sınırlarında son kare ve kesirli konum taşınır; doğrusal ara
 * değerleme kesintisiz sürer.
 */
internal class PcmResampler(private val channels: Int) {
    private val prevFrame = ShortArray(channels)
    private var pos = 0.0

    /**
     * [source] içindeki [sourceBytes] baytı [speed] oranında örnekleyip [dest]
     * tamponuna yazar; üretilen bayt sayısını döndürür.
     */
    fun process(source: ByteArray, sourceBytes: Int, speed: Float, dest: ByteArray): Int {
        val frameSize = channels * 2
        val frames = sourceBytes / frameSize
        if (frames <= 0) return 0
        var position = pos
        var outFrames = 0
        while (true) {
            if ((outFrames + 1) * frameSize > dest.size) break
            val index = kotlin.math.floor(position).toInt()
            if (index >= frames) break
            val frac = (position - index).toFloat()
            for (channel in 0 until channels) {
                val a = if (index < 0) {
                    prevFrame[channel].toInt()
                } else {
                    readSample(source, index, channel)
                }
                val b = when {
                    index < 0 -> if (index + 1 < 0) prevFrame[channel].toInt() else readSample(source, 0, channel)
                    index + 1 >= frames -> a
                    else -> readSample(source, index + 1, channel)
                }
                val value = (a + (b - a) * frac).toInt().coerceIn(-32_768, 32_767)
                writeSample(dest, outFrames, channel, value)
            }
            outFrames++
            position += speed
        }
        pos = position - frames
        for (channel in 0 until channels) {
            prevFrame[channel] = readSample(source, frames - 1, channel).toShort()
        }
        return outFrames * frameSize
    }

    private fun readSample(buffer: ByteArray, frame: Int, channel: Int): Int {
        val index = (frame * channels + channel) * 2
        return ((buffer[index + 1].toInt() shl 8) or (buffer[index].toInt() and 0xFF)).toShort().toInt()
    }

    private fun writeSample(buffer: ByteArray, frame: Int, channel: Int, value: Int) {
        val index = (frame * channels + channel) * 2
        buffer[index] = (value and 0xFF).toByte()
        buffer[index + 1] = ((value shr 8) and 0xFF).toByte()
    }
}

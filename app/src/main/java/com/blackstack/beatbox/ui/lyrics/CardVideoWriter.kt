package com.blackstack.beatbox.ui.lyrics

import android.graphics.Bitmap
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File

/**
 * Video kodlayıcı kaynaklı hata.
 *
 * [message] kısa ve teknik bir nedendir; çağıran taraf bunu kendi dilinde
 * gösterilecek açık bir mesajla birlikte kullanıcıya verebilir.
 */
class CardVideoEncoderException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Söz kartı videosunu sessiz H.264 MP4 olarak yazar.
 *
 * Kareler `android.graphics` ile bitmap olarak çizilir, YUV420'ye çevrilip
 * kodlayıcıya verilir. Ses eklenmez; kullanıcı videoyu paylaşırken sosyal
 * uygulamada müzik ekleyebilir.
 *
 * Kare bitmap'i [write] içinde kullanıldıktan sonra geri dönüştürülür;
 * `drawFrame` her çağrıda yeni bir bitmap üretmeli, ürettiği bitmap'i başka
 * yerde kullanmamalıdır.
 *
 * Bu sınıf çağrıldığı iş parçacığını bloke eder; arka planda çalıştırılmalı.
 */
class CardVideoWriter(
    private val width: Int = 720,
    private val height: Int = 1280,
    private val fps: Int = 24,
) {

    /** YUV dönüşümünde tekrar kullanılan piksel tamponu. */
    private val pixels = IntArray(width * height)

    /**
     * Videoyu [output] dosyasına yazar.
     *
     * @param frameCount Toplam kare sayısı.
     * @param drawFrame Kare numarasına göre çizilmiş bitmap üretir. Bitmap bu
     *   çağrıdan sonra geri dönüştürülür.
     * @param onProgress 0..1 arası ilerleme; yüzde değiştiğinde çağrılır.
     * @throws CardVideoEncoderException Kodlayıcı kurulamaz ya da akışı
     *   bitiremezse.
     */
    fun write(
        output: File,
        frameCount: Int,
        drawFrame: (Int) -> Bitmap,
        onProgress: (Float) -> Unit,
    ) {
        require(frameCount > 0) { "frameCount must be positive" }

        val codec = createEncoder()
        val muxer = try {
            MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        } catch (error: Exception) {
            codec.release()
            throw CardVideoEncoderException("muxer: ${error.message}", error)
        }

        val info = MediaCodec.BufferInfo()
        var trackIndex = -1
        var muxerStarted = false

        fun startMuxer(outputFormat: MediaFormat) {
            if (muxerStarted) return
            trackIndex = muxer.addTrack(outputFormat)
            muxer.start()
            muxerStarted = true
        }

        // Kodlayıcının hazır çıkışlarını muxer'a yazar. [endOfStream] true iken
        // akış sonu bayrağı gelene kadar bekler.
        fun drain(endOfStream: Boolean) {
            var attempts = 0
            while (true) {
                val status = codec.dequeueOutputBuffer(info, if (endOfStream) 10_000 else 0)
                if (status == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) return
                    // Kodlayıcı akışı kapatmazsa sonsuza kadar beklemeyiz.
                    if (++attempts > 1_000) {
                        throw CardVideoEncoderException("encoder did not finish")
                    }
                    continue
                }
                if (status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    startMuxer(codec.outputFormat)
                    continue
                }
                if (status < 0) continue

                val buffer = codec.getOutputBuffer(status)
                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                if (buffer != null && info.size > 0) {
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    muxer.writeSampleData(trackIndex, buffer, info)
                }
                codec.releaseOutputBuffer(status, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
            }
        }

        try {
            try {
                codec.configure(format(), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                codec.start()
            } catch (error: Exception) {
                throw CardVideoEncoderException("encoder start: ${error.message}", error)
            }

            val frameDurationUs = 1_000_000L / fps
            var lastPercent = -1
            for (index in 0 until frameCount) {
                val bitmap = drawFrame(index)
                try {
                    queueFrame(codec, index, frameDurationUs, bitmap) { drain(false) }
                } finally {
                    // Kare bitmapleri işi bitince bırakılır; 288 kare birikmesin.
                    bitmap.recycle()
                }
                drain(false)

                val percent = (index + 1) * 100 / frameCount
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(percent / 100f)
                }
            }

            queueEndOfStream(codec, frameCount * frameDurationUs) { drain(false) }
            drain(true)
            if (!muxerStarted) throw CardVideoEncoderException("encoder wrote no video track")
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    /** Kodlayıcı ayarları. */
    private fun format(): MediaFormat =
        MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            )
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

    /** AVC kodlayıcıyı açar; cihazda yoksa açık hata verir. */
    private fun createEncoder(): MediaCodec = try {
        MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    } catch (error: Exception) {
        throw CardVideoEncoderException("no AVC encoder: ${error.message}", error)
    }

    /** Bir kareyi YUV'ye çevirip kodlayıcıya verir; yer yoksa [drain] çağırır. */
    private fun queueFrame(
        codec: MediaCodec,
        index: Int,
        frameDurationUs: Long,
        bitmap: Bitmap,
        drain: () -> Unit,
    ) {
        val timestampUs = index * frameDurationUs
        while (true) {
            val inputIndex = codec.dequeueInputBuffer(10_000)
            if (inputIndex < 0) {
                drain()
                continue
            }
            val image = codec.getInputImage(inputIndex)
                ?: throw CardVideoEncoderException("no YUV420 input image")
            fillYuv(image, bitmap)
            codec.queueInputBuffer(inputIndex, 0, width * height * 3 / 2, timestampUs, 0)
            return
        }
    }

    /** Akış sonu bayrağını gönderir. */
    private fun queueEndOfStream(codec: MediaCodec, timestampUs: Long, drain: () -> Unit) {
        while (true) {
            val inputIndex = codec.dequeueInputBuffer(10_000)
            if (inputIndex < 0) {
                drain()
                continue
            }
            codec.queueInputBuffer(
                inputIndex,
                0,
                0,
                timestampUs,
                MediaCodec.BUFFER_FLAG_END_OF_STREAM
            )
            return
        }
    }

    /** ARGB bitmap'i kodlayıcının YUV420 tamponuna yazar. */
    private fun fillYuv(image: Image, bitmap: Bitmap) {
        val w = image.width
        val h = image.height
        val scaled = if (bitmap.width != w || bitmap.height != h) {
            Bitmap.createScaledBitmap(bitmap, w, h, true)
        } else {
            bitmap
        }
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) scaled.recycle()

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        for (y in 0 until h) {
            val yRow = y * yPlane.rowStride
            val pixelRow = y * w
            for (x in 0 until w) {
                val c = pixels[pixelRow + x]
                val luma = ((66 * ((c shr 16) and 0xFF) +
                    129 * ((c shr 8) and 0xFF) +
                    25 * (c and 0xFF) + 128) shr 8) + 16
                yBuffer.put(yRow + x * yPlane.pixelStride, luma.coerceIn(0, 255).toByte())
            }
        }

        for (y in 0 until h step 2) {
            val uRow = (y / 2) * uPlane.rowStride
            val vRow = (y / 2) * vPlane.rowStride
            val pixelRow = y * w
            for (x in 0 until w step 2) {
                val c = pixels[pixelRow + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                uBuffer.put(uRow + (x / 2) * uPlane.pixelStride, u.coerceIn(0, 255).toByte())
                vBuffer.put(vRow + (x / 2) * vPlane.pixelStride, v.coerceIn(0, 255).toByte())
            }
        }
    }
}

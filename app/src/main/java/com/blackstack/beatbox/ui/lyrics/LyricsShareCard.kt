package com.blackstack.beatbox.ui.lyrics

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.metadata.ArtworkDecoder
import com.blackstack.beatbox.metadata.stripParentheticals
import com.blackstack.beatbox.playback.bitmapCache
import com.blackstack.beatbox.ui.theme.AuroraBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Söz paylaşım kartı ve senkron söz videosu.
 *
 * Kullanıcı kartta görünecek sözleri ve şablonu seçer. Kart
 * `android.graphics.Canvas` ile çizilir; önizleme de aynı bitmap'tir. Böylece
 * ekranda görünen görsel ile paylaşılan dosya birebir aynı olur. Video ise aynı
 * çizimin kareleriyle üretilen sessiz bir MP4'tür; sözler şarkıyla senkron
 * değişir.
 */

/** Kart şablonları. [labelKey] metin anahtarıdır. */
enum class ShareCardTemplate(val labelKey: String) {
    AURORA("card_template_aurora"),
    GLASS("card_template_glass"),
    NEON("card_template_neon"),
    POLAROID("card_template_polaroid"),
    VINYL_DISC("card_template_disc"),
    MAGAZINE("card_template_magazine"),
    SPOTIFY("card_template_spotify"),
    NIGHT("card_template_night"),
    PAPER("card_template_paper"),
    VINYL("card_template_vinyl"),
}

/** Kartın söz yazı tipi. [family] sistem yazı tipi ailesidir. */
enum class ShareCardFont(val labelKey: String, val family: String) {
    SANS("card_font_sans", "sans-serif"),
    SERIF("card_font_serif", "serif"),
    MONO("card_font_mono", "monospace"),
    CONDENSED("card_font_condensed", "sans-serif-condensed"),
    ;

    /** Kalın yazı tipi. */
    val typeface: Typeface get() = Typeface.create(family, Typeface.BOLD)
}

/** Sözlerin kart içindeki hizası. */
enum class ShareCardAlign(val labelKey: String, val compose: TextAlign) {
    LEFT("card_align_left", TextAlign.Start),
    CENTER("card_align_center", TextAlign.Center),
}

/** Video çözünürlüğü. */
enum class CardVideoQuality(val labelKey: String, val width: Int, val height: Int) {
    HD("card_quality_hd", 720, 1280),
    FULL("card_quality_full", 1080, 1920),
}

/** Paylaşım biçimi: akış gönderisi (4:5) ya da story (9:16). */
enum class ShareCardFormat(val labelKey: String, val ratioW: Int, val ratioH: Int) {
    FEED("share_format_post", 4, 5),
    STORY("share_format_story", 9, 16),
}

/** Kartta kullanılabilecek, zaman damgalı tek söz satırı. */
data class ShareCardLine(val text: String, val startMs: Long)

/** Kartın çizim için gereken tüm bilgisi. */
data class ShareCardSpec(
    val title: String,
    val artist: String,
    val lines: List<String>,
    val template: ShareCardTemplate,
    val format: ShareCardFormat,
    val accent: Int,
    val artwork: Bitmap?,
    val footer: String,
    /** Söz yazı tipi. */
    val font: ShareCardFont = ShareCardFont.SANS,
    /** Varsa alt tarafta ince bir ilerleme çubuğu çizilir (video kareleri). */
    val progress: Float? = null,
    /** Söz giriş animasyonu: 0 gizli, 1 tam görünür (video kareleri). */
    val lyricReveal: Float = 1f,
    /** Kapak boyutu çarpanı; video karelerinde yavaş yakınlaşma için. */
    val artScale: Float = 1f,
    /** Arka plan kayması 0..1; video karelerinde degrade kayar. */
    val sweep: Float = 0f,
    /** Sözlerin hizası. */
    val align: ShareCardAlign = ShareCardAlign.CENTER,
    /** Kullanıcının seçtiği arka plan fotoğrafı; degrade yerine çizilir. */
    val photo: Bitmap? = null,
)

/** Video süresi seçenekleri. */
enum class CardVideoLength(val seconds: Int) {
    CLIP(3), SHORT(6), MEDIUM(10), LONG(15), MAX(30)
}

/** Kartın kalıcı görünüm ayarı: vurgu rengi, hiza ve fotoğraf. */
data class CardStyle(
    val accent: Int? = null,
    val align: ShareCardAlign = ShareCardAlign.CENTER,
    val photoUri: String? = null,
) {
    companion object {
        private fun key(template: ShareCardTemplate, field: String) =
            "card_style_${template.name.lowercase()}_$field"

        fun load(prefs: android.content.SharedPreferences, template: ShareCardTemplate): CardStyle {
            val accent = prefs.getInt(key(template, "accent"), 0).takeIf { it != 0 }
            val align = runCatching {
                ShareCardAlign.valueOf(prefs.getString(key(template, "align"), null)!!)
            }.getOrDefault(ShareCardAlign.CENTER)
            val photo = prefs.getString(key(template, "photo"), null)
            return CardStyle(accent = accent, align = align, photoUri = photo)
        }

        fun save(prefs: android.content.SharedPreferences, template: ShareCardTemplate, style: CardStyle) {
            prefs.edit()
                .putInt(key(template, "accent"), style.accent ?: 0)
                .putString(key(template, "align"), style.align.name)
                .putString(key(template, "photo"), style.photoUri)
                .apply()
        }
    }
}

private const val CARD_W = 1080
private const val VIDEO_FPS = 24


/** Kartın yüksekliği, biçime göre genişlikten hesaplanır. */
private fun cardHeight(width: Int, format: ShareCardFormat): Int =
    width * format.ratioH / format.ratioW

/** Kartı çizer. Çağıran taraf arka planda (IO/Default) çalıştırmalı. */
fun renderShareCard(spec: ShareCardSpec, width: Int = CARD_W): Bitmap {
    val height = cardHeight(width, spec.format)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val w = width.toFloat()
    val h = height.toFloat()
    // Tüm ölçüler 1080 genişliğe göre yazıldı; farklı genişlikte ölçeklenir.
    val u = width / 1080f

    val cleanTitle = stripParentheticals(spec.title)
    val cleanArtist = stripParentheticals(spec.artist)
    val sanitizedSpec = if (cleanTitle == spec.title && cleanArtist == spec.artist) {
        spec
    } else {
        spec.copy(title = cleanTitle, artist = cleanArtist)
    }

    drawCardBackground(canvas, sanitizedSpec, w, h)

    if (sanitizedSpec.lines.isEmpty()) {
        renderHeroSongCard(canvas, sanitizedSpec, w, h, u)
        return bitmap
    }

    val lightText = (sanitizedSpec.template != ShareCardTemplate.PAPER &&
        sanitizedSpec.template != ShareCardTemplate.POLAROID) || sanitizedSpec.photo != null
    val textColor = if (lightText) Color.WHITE else Color.rgb(28, 26, 24)
    val mutedColor = if (lightText) 0xB3FFFFFF.toInt() else 0x991C1A18.toInt()
    val fullSpread = sanitizedSpec.template == ShareCardTemplate.VINYL ||
        sanitizedSpec.template == ShareCardTemplate.MAGAZINE
    val spotify = sanitizedSpec.template == ShareCardTemplate.SPOTIFY
    val typeface = sanitizedSpec.font.typeface

    // Kapak: "Kapak" ve "Dergi" şablonlarında kartın tamamı kapaktır.
    val coverSize = (if (sanitizedSpec.format == ShareCardFormat.STORY) 360f else 300f) * u
    val contentTop: Float
    when {
        // Spotify kartı: sol üstte küçük kapak, yanında şarkı adı ve sanatçı.
        spotify -> {
            val art = 150f * u * sanitizedSpec.artScale
            val artTop = 100f * u
            drawRoundedArtwork(
                canvas = canvas,
                artwork = sanitizedSpec.artwork,
                left = 80f * u,
                top = artTop,
                size = art,
                radius = 24f * u,
                accent = sanitizedSpec.accent,
            )
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = 40f * u
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
            }
            val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 28f * u
                this.typeface = typeface
            }
            val textLeft = 80f * u + art + 30f * u
            val maxText = w - textLeft - 80f * u
            canvas.drawText(ellipsize(sanitizedSpec.title, headerPaint, maxText), textLeft, artTop + 62f * u, headerPaint)
            canvas.drawText(ellipsize(sanitizedSpec.artist, headerSubPaint, maxText), textLeft, artTop + 108f * u, headerSubPaint)
            contentTop = artTop + art + 110f * u
        }
        !fullSpread -> {
            val coverTop = (if (sanitizedSpec.format == ShareCardFormat.STORY) 190f else 150f) * u
            val size = coverSize * sanitizedSpec.artScale
            if (sanitizedSpec.template == ShareCardTemplate.VINYL_DISC) {
                drawVinylSleeveArtwork(
                    canvas = canvas,
                    artwork = sanitizedSpec.artwork,
                    left = (w - size * 1.28f) / 2f,
                    top = coverTop,
                    size = size,
                    accent = sanitizedSpec.accent,
                    u = u,
                )
            } else {
                drawRoundedArtwork(
                    canvas = canvas,
                    artwork = sanitizedSpec.artwork,
                    left = (w - size) / 2f,
                    top = coverTop,
                    size = size,
                    radius = if (sanitizedSpec.template == ShareCardTemplate.POLAROID) 12f * u else 40f * u,
                    accent = sanitizedSpec.accent,
                )
            }
            contentTop = coverTop + size + 100f * u
        }
        else -> contentTop = (if (sanitizedSpec.format == ShareCardFormat.STORY) 520f else 420f) * u
    }

    // Seçili sözler: alanda dikey ortalanır, taşarsa yazı küçülür.
    val titleY = h - 240f * u
    val blockBottom = titleY - 90f * u
    val blockHeight = (blockBottom - contentTop).coerceAtLeast(200f * u)
    val text = sanitizedSpec.lines.joinToString("\n")
    var textSize = when (sanitizedSpec.lines.size) {
        0, 1 -> 76f
        2 -> 66f
        else -> 56f
    } * u
    var layout = buildLyricsLayout(text, textSize, w - 240f * u, textColor, fullSpread, typeface, sanitizedSpec.align)
    var guard = 0
    while (layout.height > blockHeight && textSize > 34f * u && guard < 24) {
        textSize -= 3f * u
        layout = buildLyricsLayout(text, textSize, w - 240f * u, textColor, fullSpread, typeface, sanitizedSpec.align)
        guard++
    }
    // Giriş animasyonu: söz satırı aşağıdan yükselip belirir.
    val reveal = sanitizedSpec.lyricReveal.coerceIn(0f, 1f)
    canvas.save()
    canvas.translate(
        120f * u,
        contentTop + ((blockHeight - layout.height) / 2f).coerceAtLeast(0f) + (1f - reveal) * 60f * u,
    )
    layout.paint.alpha = (255 * reveal).toInt()
    layout.draw(canvas)
    canvas.restore()

    // Alt bilgi: şarkı adı, sanatçı ve uygulama imzası.
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        this.textSize = 42f * u
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        this.textSize = 32f * u
        this.typeface = typeface
        textAlign = Paint.Align.CENTER
    }
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = sanitizedSpec.accent or 0xFF000000.toInt()
        this.textSize = 26f * u
        letterSpacing = 0.24f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    if (spotify) {
        // Şarkı adı üstte; altta yalnızca ince bir imza satırı kalır.
        footerPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(sanitizedSpec.footer.uppercase(), 80f * u, h - 110f * u, footerPaint)
    } else {
        canvas.drawText(ellipsize(sanitizedSpec.title, titlePaint, w - 200f * u), w / 2f, titleY, titlePaint)
        canvas.drawText(ellipsize(sanitizedSpec.artist, artistPaint, w - 200f * u), w / 2f, titleY + 50f * u, artistPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedColor }
        canvas.drawRect(w / 2f - 40f * u, titleY + 84f * u, w / 2f + 40f * u, titleY + 86f * u, linePaint)
        canvas.drawText(sanitizedSpec.footer.uppercase(), w / 2f, titleY + 130f * u, footerPaint)
    }

    // Video karelerinde altta ince ilerleme çubuğu.
    sanitizedSpec.progress?.let { value ->
        val barLeft = 120f * u
        val barRight = w - 120f * u
        val barY = h - 60f * u
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sanitizedSpec.accent or 0xFF000000.toInt() }
        canvas.drawRoundRect(RectF(barLeft, barY, barRight, barY + 6f * u), 3f * u, 3f * u, trackPaint)
        val filled = barLeft + (barRight - barLeft) * value.coerceIn(0f, 1f)
        canvas.drawRoundRect(RectF(barLeft, barY, filled, barY + 6f * u), 3f * u, 3f * u, fillPaint)
    }

    return bitmap
}

/** Şarkı kartı (söz satırı yokken) için ortalanmış, şablona özel hero düzeni. */
private fun renderHeroSongCard(canvas: Canvas, spec: ShareCardSpec, w: Float, h: Float, u: Float) {
    val accentSolid = spec.accent or 0xFF000000.toInt()
    val typeface = spec.font.typeface
    val isStory = spec.format == ShareCardFormat.STORY
    val lightText = (spec.template != ShareCardTemplate.PAPER &&
        spec.template != ShareCardTemplate.POLAROID) || spec.photo != null
    val textColor = if (lightText) Color.WHITE else Color.rgb(28, 26, 24)
    val mutedColor = if (lightText) 0xB8FFFFFF.toInt() else 0xA01C1A18.toInt()

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        this.textSize = (if (spec.template == ShareCardTemplate.MAGAZINE) 64f else 52f) * u
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        this.textSize = 34f * u
        this.typeface = typeface
        textAlign = Paint.Align.CENTER
    }
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentSolid
        this.textSize = 24f * u
        letterSpacing = 0.24f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    when (spec.template) {
        ShareCardTemplate.POLAROID -> {
            val frameW = w * 0.78f
            val pad = 42f * u
            val artSize = frameW - pad * 2f
            val chinH = (if (isStory) 270f else 235f) * u
            val frameH = pad + artSize + chinH
            val left = (w - frameW) / 2f
            val top = (h - frameH) / 2f
            val rect = RectF(left, top, left + frameW, top + frameH)
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                setShadowLayer(42f * u, 0f, 18f * u, 0x38000000)
            }
            canvas.drawRoundRect(rect, 18f * u, 18f * u, shadow)
            drawRoundedArtwork(canvas, spec.artwork, left + pad, top + pad, artSize, 8f * u, spec.accent)

            val darkTitle = TextPaint(titlePaint).apply {
                color = Color.rgb(26, 24, 22)
                textSize = 46f * u
            }
            val darkArtist = TextPaint(artistPaint).apply {
                color = Color.argb(175, 28, 26, 24)
                textSize = 31f * u
            }
            val textTop = top + pad + artSize + 78f * u
            canvas.drawText(ellipsize(spec.title, darkTitle, artSize), w / 2f, textTop, darkTitle)
            canvas.drawText(ellipsize(spec.artist, darkArtist, artSize), w / 2f, textTop + 48f * u, darkArtist)
            drawMiniPlaybackBar(canvas, left + pad + 24f * u, left + frameW - pad - 24f * u, textTop + 90f * u, u, accentSolid, dark = false)
            canvas.drawText(spec.footer.uppercase(), w / 2f, top + frameH - 36f * u, footerPaint)
        }
        ShareCardTemplate.VINYL_DISC -> {
            val artSize = (if (isStory) 500f else 460f) * u
            val combinedW = artSize * 1.38f
            val startX = (w - combinedW) / 2f
            val artTop = h * (if (isStory) 0.24f else 0.16f)
            drawVinylSleeveArtwork(canvas, spec.artwork, startX, artTop, artSize, spec.accent, u)
            val textTop = artTop + artSize + 110f * u
            canvas.drawText(ellipsize(spec.title, titlePaint, w - 160f * u), w / 2f, textTop, titlePaint)
            canvas.drawText(ellipsize(spec.artist, artistPaint, w - 160f * u), w / 2f, textTop + 52f * u, artistPaint)
            drawMiniPlaybackBar(canvas, 180f * u, w - 180f * u, textTop + 108f * u, u, accentSolid, dark = true)
            canvas.drawText(spec.footer.uppercase(), w / 2f, h - 92f * u, footerPaint)
        }
        ShareCardTemplate.GLASS -> {
            val cardW = w * 0.80f
            val cardH = (if (isStory) 1060f else 940f) * u
            val left = (w - cardW) / 2f
            val top = (h - cardH) / 2f
            val cardRect = RectF(left, top, left + cardW, top + cardH)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f * u
                color = 0x52FFFFFF
            }
            canvas.drawRoundRect(cardRect, 48f * u, 48f * u, fill)
            canvas.drawRoundRect(cardRect, 48f * u, 48f * u, stroke)
            val artSize = cardW - 140f * u
            val artTop = top + 72f * u
            drawRoundedArtwork(canvas, spec.artwork, (w - artSize) / 2f, artTop, artSize, 36f * u, spec.accent)
            val textTop = artTop + artSize + 86f * u
            canvas.drawText(ellipsize(spec.title, titlePaint, cardW - 96f * u), w / 2f, textTop, titlePaint)
            canvas.drawText(ellipsize(spec.artist, artistPaint, cardW - 96f * u), w / 2f, textTop + 50f * u, artistPaint)
            drawMiniPlaybackBar(canvas, left + 76f * u, left + cardW - 76f * u, textTop + 104f * u, u, accentSolid, dark = true)
            canvas.drawText(spec.footer.uppercase(), w / 2f, top + cardH - 46f * u, footerPaint)
        }
        ShareCardTemplate.NEON -> {
            val artSize = (if (isStory) 560f else 500f) * u
            val artLeft = (w - artSize) / 2f
            val artTop = h * (if (isStory) 0.22f else 0.14f)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 10f * u
                color = withAlpha(accentSolid, 0.85f)
                setShadowLayer(44f * u, 0f, 0f, accentSolid)
            }
            val frameRect = RectF(artLeft - 10f * u, artTop - 10f * u, artLeft + artSize + 10f * u, artTop + artSize + 10f * u)
            canvas.drawRoundRect(frameRect, 44f * u, 44f * u, glowPaint)
            drawRoundedArtwork(canvas, spec.artwork, artLeft, artTop, artSize, 36f * u, spec.accent)

            val textTop = artTop + artSize + 110f * u
            titlePaint.setShadowLayer(18f * u, 0f, 0f, withAlpha(accentSolid, 0.7f))
            canvas.drawText(ellipsize(spec.title, titlePaint, w - 160f * u), w / 2f, textTop, titlePaint)
            canvas.drawText(ellipsize(spec.artist, artistPaint, w - 160f * u), w / 2f, textTop + 54f * u, artistPaint)
            drawMiniPlaybackBar(canvas, 170f * u, w - 170f * u, textTop + 114f * u, u, accentSolid, dark = true)

            val pillW = 240f * u
            val pillH = 52f * u
            val pillRect = RectF((w - pillW) / 2f, h - 126f * u, (w + pillW) / 2f, h - 126f * u + pillH)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(accentSolid, 0.22f)
            }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f * u
                color = accentSolid
            }
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStroke)
            canvas.drawText(spec.footer.uppercase(), w / 2f, pillRect.centerY() + 9f * u, footerPaint)
        }
        ShareCardTemplate.MAGAZINE -> {
            val leftMargin = 88f * u
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFFFFF.toInt()
                this.textSize = 24f * u
                letterSpacing = 0.28f
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
            }
            canvas.drawText("NOW PLAYING  ·  ${spec.footer.uppercase()}", leftMargin, 126f * u, headerPaint)
            val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSolid }
            canvas.drawRect(leftMargin, 148f * u, leftMargin + 96f * u, 154f * u, accentBar)

            val bottomY = h - 130f * u
            drawMiniPlaybackBar(canvas, leftMargin, w - leftMargin, bottomY, u, accentSolid, dark = true)
            val magArtist = TextPaint(artistPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 36f * u
                color = 0xD9FFFFFF.toInt()
            }
            val magTitle = TextPaint(titlePaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 68f * u
                setShadowLayer(20f * u, 0f, 6f * u, 0x99000000.toInt())
            }
            canvas.drawText(ellipsize(spec.artist, magArtist, w - leftMargin * 2f), leftMargin, bottomY - 62f * u, magArtist)
            canvas.drawText(ellipsize(spec.title, magTitle, w - leftMargin * 2f), leftMargin, bottomY - 122f * u, magTitle)
            canvas.drawRect(leftMargin, bottomY - 208f * u, leftMargin + 72f * u, bottomY - 200f * u, accentBar)
        }
        else -> {
            val artSize = (if (isStory) 560f else 500f) * u
            val artTop = h * (if (isStory) 0.22f else 0.14f)
            drawRoundedArtwork(canvas, spec.artwork, (w - artSize) / 2f, artTop, artSize, 42f * u, spec.accent)
            val textTop = artTop + artSize + 104f * u
            canvas.drawText(ellipsize(spec.title, titlePaint, w - 160f * u), w / 2f, textTop, titlePaint)
            canvas.drawText(ellipsize(spec.artist, artistPaint, w - 160f * u), w / 2f, textTop + 52f * u, artistPaint)
            drawMiniPlaybackBar(canvas, 180f * u, w - 180f * u, textTop + 108f * u, u, accentSolid, dark = lightText)
            canvas.drawText(spec.footer.uppercase(), w / 2f, h - 94f * u, footerPaint)
        }
    }
}

/** Gerçekçi plak + albüm kılıfı çizimi (VINYL_DISC şablonu). */
private fun drawVinylSleeveArtwork(
    canvas: Canvas,
    artwork: Bitmap?,
    left: Float,
    top: Float,
    size: Float,
    accent: Int,
    u: Float,
) {
    val cx = left + size * 0.90f
    val cy = top + size / 2f
    val radius = size * 0.46f

    // Plak gölgesi ve ana disk
    val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF101015.toInt()
        setShadowLayer(26f * u, 0f, 10f * u, 0x88000000.toInt())
    }
    canvas.drawCircle(cx, cy, radius, discPaint)

    // İnce plak oluk halkaları
    val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * u
        color = 0x24FFFFFF
    }
    for (ring in 1..6) {
        canvas.drawCircle(cx, cy, radius * (0.48f + ring * 0.075f), groovePaint)
    }

    // Merkez etiket ve iğne deliği
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent or 0xFF000000.toInt() }
    canvas.drawCircle(cx, cy, radius * 0.34f, labelPaint)
    val spindlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0C0C12.toInt() }
    canvas.drawCircle(cx, cy, radius * 0.08f, spindlePaint)

    // Öndeki kare albüm kılıfı
    drawRoundedArtwork(canvas, artwork, left, top, size, 24f * u, accent)
}

/** Şarkı kartında zarif dekoratif ilerleme çubuğu ve zaman göstergesi. */
private fun drawMiniPlaybackBar(
    canvas: Canvas,
    left: Float,
    right: Float,
    y: Float,
    u: Float,
    accent: Int,
    dark: Boolean,
) {
    val trackColor = if (dark) 0x38FFFFFF else 0x28000000
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
    val barH = 7f * u
    val progressX = left + (right - left) * 0.42f
    canvas.drawRoundRect(RectF(left, y, right, y + barH), barH / 2f, barH / 2f, trackPaint)
    canvas.drawRoundRect(RectF(left, y, progressX, y + barH), barH / 2f, barH / 2f, fillPaint)
    canvas.drawCircle(progressX, y + barH / 2f, 11f * u, fillPaint)
}

/** Şablona göre arka planı çizer. */
private fun drawCardBackground(canvas: Canvas, spec: ShareCardSpec, w: Float, h: Float) {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    // Kullanıcı fotoğraf seçtiyse degrade yerine fotoğraf çizilir.
    val photo = spec.photo
    if (photo != null) {
        drawCoverCropped(canvas, photo, w, h)
        // Yazı okunurluğu için koyu perde.
        canvas.drawRect(0f, 0f, w, h, fill.apply { color = 0x8C000000.toInt() })
        return
    }
    // Hareket: degrade konumu kare boyunca hafifçe kayar.
    val shift = (spec.sweep.coerceIn(0f, 1f) - 0.5f) * 0.2f
    when (spec.template) {
        ShareCardTemplate.AURORA -> {
            fill.shader = LinearGradient(
                0f, shift * h, w, (1f + shift) * h,
                intArrayOf(
                    withAlpha(spec.accent, 0.85f),
                    withAlpha(spec.accent, 0.35f),
                    0xFF0B0B12.toInt(),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fill)
        }
        ShareCardTemplate.NIGHT -> {
            canvas.drawRect(0f, 0f, w, h, fill.apply { color = 0xFF0A0A0D.toInt() })
            canvas.drawRect(0f, 0f, w, 10f, fill.apply { color = spec.accent })
        }
        ShareCardTemplate.PAPER -> {
            canvas.drawRect(0f, 0f, w, h, fill.apply { color = 0xFFF4EFE6.toInt() })
        }
        ShareCardTemplate.VINYL -> {
            val art = spec.artwork
            if (art != null) {
                drawCoverCropped(canvas, art, w, h)
            } else {
                fill.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    withAlpha(spec.accent, 0.9f),
                    0xFF09090C.toInt(),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, fill)
            }
            // Yazı okunurluğu için koyu perde.
            canvas.drawRect(0f, 0f, w, h, fill.apply { shader = null; color = 0xB3000000.toInt() })
        }
        ShareCardTemplate.GLASS -> {
            val art = spec.artwork
            if (art != null) {
                drawCoverCropped(canvas, art, w, h)
                canvas.drawRect(0f, 0f, w, h, fill.apply { color = 0x800B0E1A.toInt() })
            } else {
                fill.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(withAlpha(spec.accent, 0.72f), 0xFF101326.toInt(), 0xFF090A14.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, fill)
                fill.shader = null
            }
            if (spec.lines.isNotEmpty()) {
                val u = w / 1080f
                val inset = 56f * u
                val frame = RectF(inset, inset, w - inset, h - inset)
                canvas.drawRoundRect(frame, 44f * u, 44f * u, fill.apply { color = 0x20FFFFFF })
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f * u
                    color = 0x45FFFFFF
                }
                canvas.drawRoundRect(frame, 44f * u, 44f * u, border)
            }
        }
        ShareCardTemplate.NEON -> {
            canvas.drawRect(0f, 0f, w, h, fill.apply { color = 0xFF060714.toInt() })
            val glow1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.RadialGradient(
                    w * 0.2f, h * 0.2f, w * 0.75f,
                    withAlpha(spec.accent, 0.52f), 0x00000000, Shader.TileMode.CLAMP,
                )
            }
            val glow2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.RadialGradient(
                    w * 0.85f, h * 0.82f, w * 0.7f,
                    0x5500E5FF, 0x00000000, Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w, h, glow1)
            canvas.drawRect(0f, 0f, w, h, glow2)
        }
        ShareCardTemplate.POLAROID -> {
            fill.shader = LinearGradient(
                0f, 0f, w, h,
                0xFFEAE3D6.toInt(),
                0xFFD8CEBD.toInt(),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fill)
            fill.shader = null
        }
        ShareCardTemplate.VINYL_DISC -> {
            fill.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(0xFF1A1628.toInt(), withAlpha(spec.accent, 0.24f), 0xFF09090F.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fill)
            fill.shader = null
        }
        ShareCardTemplate.MAGAZINE -> {
            val art = spec.artwork
            if (art != null) {
                drawCoverCropped(canvas, art, w, h)
            } else {
                fill.shader = LinearGradient(
                    0f, 0f, w, h,
                    withAlpha(spec.accent, 0.88f),
                    0xFF0E0E18.toInt(),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, fill)
            }
            fill.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0x66000000, 0x33000000, 0xD9000000.toInt()),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fill)
            fill.shader = null
            val u = w / 1080f
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * u
                color = 0x44FFFFFF
            }
            canvas.drawRect(36f * u, 36f * u, w - 36f * u, h - 36f * u, border)
        }
        // Spotify kartı: koyu zemin, üstte şarkı renginden ışık.
        ShareCardTemplate.SPOTIFY -> {
            canvas.drawRect(0f, 0f, w, h, fill.apply { color = 0xFF121212.toInt() })
            fill.shader = LinearGradient(
                0f, -0.2f * h, 0f, 0.9f * h,
                intArrayOf(withAlpha(spec.accent, 0.75f), 0x00121212),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fill)
            fill.shader = null
        }
    }
}

/** Kapağı yuvarlatılmış kare olarak çizer; kapak yoksa degrade yer tutucu. */
private fun drawRoundedArtwork(
    canvas: Canvas,
    artwork: Bitmap?,
    left: Float,
    top: Float,
    size: Float,
    radius: Float,
    accent: Int,
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = RectF(left, top, left + size, top + size)
    canvas.save()
    canvas.clipPath(
        android.graphics.Path().apply {
            addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW)
        }
    )
    if (artwork != null) {
        drawCoverCropped(canvas, artwork, size, size, left, top)
    } else {
        paint.shader = LinearGradient(
            left, top, left + size, top + size,
            withAlpha(accent, 0.95f),
            0xFF15151C.toInt(),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rect, paint)
    }
    canvas.restore()

    // İnce ışık kenarı.
    paint.shader = null
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2f
    paint.color = 0x33FFFFFF
    canvas.drawRoundRect(rect, radius, radius, paint)
}

/** Bitmap'i verilen alana kırparak (cover) çizer. */
private fun drawCoverCropped(
    canvas: Canvas,
    bitmap: Bitmap,
    targetW: Float,
    targetH: Float,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
) {
    val scale = maxOf(targetW / bitmap.width, targetH / bitmap.height)
    val drawW = bitmap.width * scale
    val drawH = bitmap.height * scale
    val dx = offsetX + (targetW - drawW) / 2f
    val dy = offsetY + (targetH - drawH) / 2f
    canvas.drawBitmap(bitmap, null, RectF(dx, dy, dx + drawW, dy + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
}

/** Söz bloğunu ortalanmış olarak dizer. */
private fun buildLyricsLayout(
    text: String,
    textSize: Float,
    width: Float,
    color: Int,
    withShadow: Boolean,
    typeface: Typeface,
    align: ShareCardAlign = ShareCardAlign.CENTER,
): StaticLayout {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        this.typeface = typeface
        if (withShadow) setShadowLayer(12f, 0f, 4f, 0x99000000.toInt())
    }
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
        .setAlignment(
            if (align == ShareCardAlign.LEFT) Layout.Alignment.ALIGN_NORMAL
            else Layout.Alignment.ALIGN_CENTER
        )
        .setLineSpacing(18f, 1f)
        .setIncludePad(false)
        .build()
}

/** Metni verilen genişliğe sığana kadar kısaltır. */
private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) end--
    return text.substring(0, end).trimEnd() + ellipsis
}

private fun withAlpha(color: Int, alpha: Float): Int =
    Color.argb(
        (alpha.coerceIn(0f, 1f) * 255).toInt(),
        Color.red(color),
        Color.green(color),
        Color.blue(color),
    )

/**
 * Kart için albüm kapağını yükler: önce bellek önbelleği, sonra MediaStore
 * kapak URI'si, sonra diskteki kapak dosyası, en son gömülü kapak.
 */
internal suspend fun loadCardArtwork(context: Context, audio: AudioFile): Bitmap? =
    withContext(Dispatchers.IO) {
        bitmapCache.get(audio.id)?.let { return@withContext it }

        if (audio.albumId > 0) {
            runCatching {
                val uri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    audio.albumId,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, android.util.Size(600, 600), null)
                } else {
                    ArtworkDecoder.decode(context, uri, 600)
                }
            }.getOrNull()?.let { return@withContext it }
        }

        audio.artworkPath?.takeIf { it.isNotBlank() }?.let { path ->
            ArtworkDecoder.decode(File(path), 600)?.let { return@withContext it }
        }

        runCatching {
            context.contentResolver.openFileDescriptor(audio.uri, "r")?.use { pfd ->
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(pfd.fileDescriptor)
                    retriever.embeddedPicture?.let { ArtworkDecoder.decode(it, 600) }
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }.getOrNull()
    }

/** Kart dosyalarının tutulduğu klasör. Bir aydan eski dosyalar silinir. */
internal fun shareDir(context: Context): File {
    val dir = File(context.getExternalFilesDir(null), "share").apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000L
    dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    return dir
}

/** Seçilen arka plan fotoğrafını kart boyutuna uygun çözer. */
internal fun decodeCardPhoto(context: Context, uriString: String?): Bitmap? {
    val uri = uriString?.let { Uri.parse(it) } ?: return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }.getOrNull()
}

/** Var olan kart dosyasını paylaşır. @return Başarısızsa hata. */
internal fun shareCardFile(
    context: Context,
    file: File,
    mimeType: String,
    text: String,
    chooserTitle: String,
): Throwable? {
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrElse { return it }
    return shareFile(context, uri, mimeType, text, chooserTitle)
}

/** Bitmap'i PNG olarak yazıp paylaşılabilir URI döndürür. */
private fun writeCardFile(context: Context, bitmap: Bitmap, prefix: String = "card"): Pair<File, Uri>? =
    runCatching {
        val file = File(shareDir(context), "neuro-$prefix-${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        file to uri
    }.getOrNull()

/** Dosyayı genel paylaş menüsüyle açar. @return Başarısızsa hata. */
internal fun shareFile(
    context: Context,
    uri: Uri,
    mimeType: String,
    text: String,
    chooserTitle: String,
): Throwable? = runCatching {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}.exceptionOrNull()

/** Kartı genel paylaş menüsüyle açar. @return Başarısızsa hata. */
fun shareCardImage(context: Context, bitmap: Bitmap, text: String, chooserTitle: String): Throwable? {
    val uri = writeCardFile(context, bitmap)?.second
        ?: return IllegalStateException("card file could not be written")
    return shareFile(context, uri, "image/png", text, chooserTitle)
}

/** Instagram kurulu mu? */
fun isInstagramInstalled(context: Context): Boolean = runCatching {
    context.packageManager.getPackageInfo("com.instagram.android", 0)
}.isSuccess

/**
 * Kartı Instagram story'ye gönderir. Instagram yoksa ya da story niyetini
 * kabul etmezse genel paylaş menüsüne düşer.
 */
fun shareCardToInstagramStory(context: Context, bitmap: Bitmap, text: String, fallbackTitle: String) {
    val saved = writeCardFile(context, bitmap, "story")
    if (saved == null) {
        shareCardImage(context, bitmap, text, fallbackTitle)
        return
    }
    val (_, uri) = saved
    val story = Intent("com.instagram.share.ADD_TO_STORY").apply {
        setType("image/png")
        putExtra("source_application", context.packageName)
        putExtra("interactive_asset_uri", uri)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    // Instagram niyeti görmezden gelirse kullanıcı boş ekranda kalmasın.
    val opened = runCatching { context.startActivity(story) }.isSuccess
    if (!opened) {
        shareCardImage(context, bitmap, text, fallbackTitle)
    }
}

/** Kartı galeriye kaydeder (Android 10 ve üzeri). */
fun saveCardToGallery(context: Context, bitmap: Bitmap, name: String): Boolean = runCatching {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(
            MediaStore.Images.Media.RELATIVE_PATH,
            "${Environment.DIRECTORY_PICTURES}/Neuro"
        )
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    values.clear()
    values.put(MediaStore.Images.Media.IS_PENDING, 0)
    resolver.update(uri, values, null, null)
    true
}.getOrDefault(false)

/** Videonun hazırlık durumu. */
sealed interface CardVideoState {
    data object Idle : CardVideoState
    data class Working(val progress: Float) : CardVideoState
    data class Ready(val file: File) : CardVideoState
    data class Failed(val message: String) : CardVideoState
}

/** Videoyu paylaşır. @return Başarısızsa hata. */
private fun shareCardVideo(context: Context, file: File, text: String, chooserTitle: String): Throwable? {
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrElse { return it }
    return shareFile(context, uri, "video/mp4", text, chooserTitle)
}

/**
 * Söz kartı sayfası: önizleme, biçim ve şablon seçimi, söz seçimi, paylaşım,
 * Instagram story, galeriye kaydetme ve senkron söz videosu.
 *
 * @param lines Şarkının tüm söz satırları (metin ve başlangıç zamanı).
 * @param initialLineIndex Kullanıcının o an dinlediği satır; başlangıçta seçili gelir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsShareCardSheet(
    audio: AudioFile,
    lines: List<ShareCardLine>,
    initialLineIndex: Int,
    strings: Strings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeAccent = MaterialTheme.colorScheme.primary
    val prefs = remember(context) {
        context.getSharedPreferences(
            com.blackstack.beatbox.lyrics.LyricsPreferences.PREFS_NAME,
            Context.MODE_PRIVATE,
        )
    }

    // Boş satırlar ve yalnızca nota işareti olan satırlar kartta yer kaplamaz.
    val usableLines = remember(lines) {
        lines.filter { it.text.any { ch -> ch.isLetterOrDigit() } }
    }

    var template by remember { mutableStateOf(ShareCardTemplate.AURORA) }
    var format by remember { mutableStateOf(ShareCardFormat.FEED) }
    var font by remember { mutableStateOf(ShareCardFont.SANS) }
    var videoLength by remember { mutableStateOf(CardVideoLength.MEDIUM) }
    var quality by remember { mutableStateOf(CardVideoQuality.HD) }
    var smartCrop by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    // Görünüm ayarları şablon başına saklanır; şablon değişince yüklenir.
    var style by remember { mutableStateOf(CardStyle.load(prefs, ShareCardTemplate.AURORA)) }
    LaunchedEffect(template) { style = CardStyle.load(prefs, template) }
    val accent = style.accent?.let { ComposeColor(it) } ?: themeAccent

    // Arka plan fotoğrafı: kullanıcı galeriden seçer, izin kalıcı tutulur.
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            style = style.copy(photoUri = uri.toString())
            CardStyle.save(prefs, template, style)
        }
    }
    val photo by produceState<Bitmap?>(initialValue = null, style.photoUri) {
        value = withContext(Dispatchers.IO) { decodeCardPhoto(context, style.photoUri) }
    }
    var selected by remember(usableLines) {
        val start = initialLineIndex.coerceIn(0, (usableLines.size - 1).coerceAtLeast(0))
        val initial = usableLines.getOrNull(start)
        mutableStateOf(if (initial != null) listOf(initial) else emptyList())
    }
    var message by remember { mutableStateOf<String?>(null) }
    var videoState by remember { mutableStateOf<CardVideoState>(CardVideoState.Idle) }

    val artwork by produceState<Bitmap?>(initialValue = null, audio.id) {
        value = loadCardArtwork(context, audio)
    }

    val artistLabel = audio.artist
        .takeIf { it.isNotBlank() && it != "<unknown>" }
        ?: strings.get("unknown_artist")

    val shareText = "\"${audio.title}\" — $artistLabel"

    val spec = ShareCardSpec(
        title = audio.title,
        artist = artistLabel,
        lines = selected.map { it.text }.ifEmpty { listOf(audio.title) },
        template = template,
        format = format,
        artwork = artwork,
        footer = strings.get("app_name"),
        font = font,
        accent = (style.accent ?: themeAccent.toArgb()),
        align = style.align,
        photo = photo,
    )

    val card by produceState<Bitmap?>(initialValue = null, spec) {
        value = withContext(Dispatchers.Default) { renderShareCard(spec) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AuroraBlack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.get("share_card_title"),
                color = ComposeColor.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )

            // Önizleme: paylaşılacak bitmap'in aynısı.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentAlignment = Alignment.Center,
            ) {
                val preview = card
                if (preview == null) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                } else {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = strings.get("share_card_title"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .aspectRatio(spec.format.ratioW.toFloat() / spec.format.ratioH)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                }
            }

            // Biçim: gönderi ya da story.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardFormat.values().forEach { item ->
                    FormatChip(
                        label = strings.get(item.labelKey),
                        selected = item == format,
                        accent = accent,
                        onClick = { format = item },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                text = strings.get("share_card_template"),
                color = ComposeColor.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            // Şablonlar yatay kayar; beş şablon dar ekrana sığmaz.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardTemplate.values().forEach { item ->
                    TemplateChip(
                        template = item,
                        label = strings.get(item.labelKey),
                        accent = accent,
                        selected = item == template,
                        onClick = { template = item },
                        modifier = Modifier.width(92.dp),
                    )
                }
            }

            Text(
                text = strings.get("card_font_title"),
                color = ComposeColor.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardFont.values().forEach { item ->
                    FontChip(
                        label = strings.get(item.labelKey),
                        family = item.composeFamily(),
                        selected = item == font,
                        accent = accent,
                        onClick = { font = item },
                        modifier = Modifier.width(84.dp),
                    )
                }
            }

            // Görünüm: vurgu rengi, hiza ve arka plan fotoğrafı. Ayarlar
            // şablon başına saklanır.
            Text(
                text = strings.get("card_style_title"),
                color = ComposeColor.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val choices = listOf(
                    themeAccent,
                    ComposeColor(0xFF22D3EE),
                    ComposeColor(0xFFA855F7),
                    ComposeColor(0xFFF472B6),
                    ComposeColor(0xFF4ADE80),
                    ComposeColor(0xFFFBBF24),
                )
                choices.forEach { color ->
                    val selectedColor = (style.accent ?: themeAccent.toArgb()) == color.toArgb()
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(color)
                            .border(
                                width = if (selectedColor) 3.dp else 1.dp,
                                color = if (selectedColor) ComposeColor.White
                                else ComposeColor.White.copy(alpha = 0.30f),
                                shape = androidx.compose.foundation.shape.CircleShape,
                            )
                            .clickable {
                                style = style.copy(accent = color.toArgb())
                                CardStyle.save(prefs, template, style)
                            },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardAlign.values().forEach { item ->
                    FormatChip(
                        label = strings.get(item.labelKey),
                        selected = style.align == item,
                        accent = accent,
                        onClick = {
                            style = style.copy(align = item)
                            CardStyle.save(prefs, template, style)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                FormatChip(
                    label = strings.get("card_style_photo"),
                    selected = style.photoUri != null,
                    accent = accent,
                    onClick = { pickPhoto.launch(arrayOf("image/*")) },
                    modifier = Modifier.weight(1.4f),
                )
            }
            if (style.photoUri != null) {
                OutlinedButton(
                    onClick = {
                        style = style.copy(photoUri = null)
                        CardStyle.save(prefs, template, style)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.get("card_style_photo_clear"), fontSize = 12.sp)
                }
            }

            Text(
                text = strings.get("share_card_select_lines")
                    .replace("%d", "4"),
                color = ComposeColor.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            if (usableLines.isEmpty()) {
                Text(
                    text = strings.get("share_card_no_lyrics"),
                    color = ComposeColor.White.copy(alpha = 0.82f),
                    fontSize = 13.sp,
                )
            } else {
                LazyColumn(modifier = Modifier.height(150.dp)) {
                    itemsIndexed(usableLines) { index, line ->
                        val isSelected = line in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selected = if (isSelected) {
                                        selected - line
                                    } else {
                                        // En fazla dört satır; beşinci seçimde en
                                        // eski satır yerini yenisine bırakır.
                                        (selected + line).takeLast(4)
                                    }
                                }
                                .background(
                                    if (isSelected) accent.copy(alpha = 0.18f) else ComposeColor.Transparent
                                )
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = line.text,
                                color = if (isSelected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.88f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            message?.let { text ->
                Text(text = text, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            val currentCard = card
            Button(
                onClick = {
                    val bitmap = currentCard ?: return@Button
                    val failure = shareCardImage(
                        context = context,
                        bitmap = bitmap,
                        text = shareText,
                        chooserTitle = strings.get("share_card_action"),
                    )
                    message = failure?.let { strings.get("share_card_share_failed") }
                },
                enabled = currentCard != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.get("share_card_action"), fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isInstagramInstalled(context)) {
                    OutlinedButton(
                        onClick = {
                            val bitmap = currentCard ?: return@OutlinedButton
                            // Story her zaman 9:16 olmalı; kullanıcı gönderi
                            // biçimini seçmişse ayrıca story kartı çizilir.
                            if (format == ShareCardFormat.STORY) {
                                shareCardToInstagramStory(
                                    context,
                                    bitmap,
                                    shareText,
                                    strings.get("share_card_action")
                                )
                            } else {
                                scope.launch {
                                    val storyBitmap = withContext(Dispatchers.Default) {
                                        renderShareCard(spec.copy(format = ShareCardFormat.STORY))
                                    }
                                    shareCardToInstagramStory(
                                        context,
                                        storyBitmap,
                                        shareText,
                                        strings.get("share_card_action")
                                    )
                                }
                            }
                        },
                        enabled = currentCard != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.get("share_card_instagram"), fontSize = 12.sp, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val bitmap = currentCard ?: return@OutlinedButton
                        val saved = saveCardToGallery(context, bitmap, "Neuro ${audio.title}")
                        message = if (saved) null else strings.get("share_card_save_failed")
                        if (saved) android.widget.Toast.makeText(
                            context,
                            strings.get("share_card_saved"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    enabled = currentCard != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("share_card_save"), fontSize = 12.sp, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = { showGallery = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.get("card_gallery"), fontSize = 12.sp, maxLines = 1)
            }

            // Senkron söz videosu.
            Text(
                text = strings.get("share_card_video_length"),
                color = ComposeColor.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CardVideoLength.values().forEach { item ->
                    FormatChip(
                        label = strings.get("share_card_seconds").replace("%d", "${item.seconds}"),
                        selected = item == videoLength,
                        accent = accent,
                        onClick = { videoLength = item },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Video kalitesi.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CardVideoQuality.values().forEach { item ->
                    FormatChip(
                        label = strings.get(item.labelKey),
                        selected = item == quality,
                        accent = accent,
                        onClick = { quality = item },
                        modifier = Modifier.weight(1f),
                    )
                }
                FormatChip(
                    label = strings.get(if (smartCrop) "card_smart_crop_on" else "card_smart_crop"),
                    selected = smartCrop,
                    accent = accent,
                    onClick = { smartCrop = !smartCrop },
                    modifier = Modifier.weight(1.6f),
                )
            }

            val startVideo: () -> Unit = {
                message = null
                videoState = CardVideoState.Working(0f)
                val videoSpec = spec.copy(format = ShareCardFormat.STORY)
                // Akıllı kırpma: en uzun seçili satır en iyi söz kabul edilir.
                val startMs = if (smartCrop) {
                    selected.maxByOrNull { it.text.length }?.startMs
                        ?: selected.minOfOrNull { it.startMs } ?: 0L
                } else {
                    selected.minOfOrNull { it.startMs } ?: 0L
                }
                scope.launch {
                    val result = withContext(Dispatchers.Default) {
                        createCardVideo(
                            context = context,
                            audio = audio,
                            spec = videoSpec,
                            lines = usableLines,
                            startMs = startMs,
                            seconds = videoLength.seconds,
                            width = quality.width,
                            height = quality.height,
                            outputDir = shareDir(context),
                            onProgress = { value ->
                                // İlerleme ana iş parçacığında yayınlanır. Geç
                                // gelen yüzde, "hazır" durumunu ezmez.
                                scope.launch(Dispatchers.Main.immediate) {
                                    if (videoState is CardVideoState.Working) {
                                        videoState = CardVideoState.Working(value)
                                    }
                                }
                            },
                        )
                    }
                    videoState = result.fold(
                        onSuccess = { CardVideoState.Ready(it) },
                        onFailure = { CardVideoState.Failed(videoErrorMessage(strings, it)) },
                    )
                }
            }

            when (val state = videoState) {
                is CardVideoState.Working -> {
                    Text(
                        text = strings.get("share_card_video_working")
                            .replace("%s", "${(state.progress * 100).toInt()}%"),
                        color = ComposeColor.White.copy(alpha = 0.95f),
                        fontSize = 13.sp,
                    )
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = accent,
                    )
                }
                is CardVideoState.Ready -> {
                    Button(
                        onClick = {
                            val failure = shareCardVideo(
                                context = context,
                                file = state.file,
                                text = shareText,
                                chooserTitle = strings.get("share_card_video_share"),
                            )
                            message = failure?.let { strings.get("share_card_share_failed") }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.get("share_card_video_share"), fontWeight = FontWeight.Bold)
                    }
                }
                is CardVideoState.Failed -> {
                    // Nedeni açık bir mesajla gösterilir, yeniden deneme sunulur.
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                    )
                    VideoCreateButton(
                        enabled = currentCard != null,
                        label = strings.get("share_card_video"),
                        onClick = startVideo,
                    )
                }
                CardVideoState.Idle -> VideoCreateButton(
                    enabled = currentCard != null,
                    label = strings.get("share_card_video"),
                    onClick = startVideo,
                )
            }

            Text(
                text = strings.get("share_card_video_hint"),
                color = ComposeColor.White.copy(alpha = 0.80f),
                fontSize = 11.sp,
            )
        }
    }

    if (showGallery) {
        CardGalleryDialog(
            strings = strings,
            accent = themeAccent,
            onDismiss = { showGallery = false },
        )
    }
}

/**
 * Seçili satırdan başlayarak, seçilen sürede sözlerle senkron video üretir.
 *
 * Ses şarkıdan kopyalanır. Sözler girişte aşağıdan yükselir, kapak yavaşça
 * yakınlaşır, arka plan degradesi kayar ve altta ilerleme çubuğu akar.
 */
private fun createCardVideo(
    context: Context,
    audio: AudioFile,
    spec: ShareCardSpec,
    lines: List<ShareCardLine>,
    startMs: Long,
    seconds: Int,
    width: Int,
    height: Int,
    onProgress: (Float) -> Unit,
    outputDir: File,
): Result<File> = runCatching {
    val timed = lines.sortedBy { it.startMs }
    val from = startMs.coerceAtLeast(0L)
    val durationMs = seconds.coerceAtLeast(1) * 1000L
    val frameCount = ((durationMs * VIDEO_FPS) / 1000).toInt().coerceAtLeast(1)
    val output = File(outputDir, "neuro-story-${System.currentTimeMillis()}.mp4")
    // Ses bulunamazsa video sessiz üretilir; paylaşım yine de çalışır.
    val audioSource = openCardAudio(context, audio, from, durationMs)

    CardVideoWriter(width = width, height = height, fps = VIDEO_FPS).write(
        output = output,
        frameCount = frameCount,
        audio = audioSource,
        drawFrame = { index ->
            val t = from + index * 1000L / VIDEO_FPS
            // O an söylenen satır; söz yoksa seçili satırlar sabit kalır.
            val active = timed.lastOrNull { it.startMs <= t }
            val lineStart = active?.startMs ?: from
            // Satır 0,35 saniyede aşağıdan yükselerek belirir.
            val entered = ((t - lineStart) / 350f).coerceIn(0f, 1f)
            val frameSpec = spec.copy(
                lines = active?.let { listOf(it.text) } ?: spec.lines,
                progress = (index + 1f) / frameCount,
                lyricReveal = 1f - (1f - entered) * (1f - entered),
                artScale = 1f + 0.05f * index / frameCount,
                sweep = index.toFloat() / frameCount,
            )
            renderShareCard(frameSpec, width)
        },
        onProgress = onProgress,
    )
    output
}

/** Şarkının ses kanalını video için hazırlar; bulunamazsa video sessiz olur. */
private fun openCardAudio(
    context: Context,
    audio: AudioFile,
    startMs: Long,
    durationMs: Long,
): CardAudioSource? {
    val extractor = MediaExtractor()
    return runCatching {
        extractor.setDataSource(context, audio.uri, null)
        val track = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
                ?.startsWith("audio/") == true
        } ?: error("no audio track")
        CardAudioSource(
            extractor = extractor,
            trackIndex = track,
            startUs = startMs * 1000L,
            durationUs = durationMs * 1000L,
        )
    }.getOrElse {
        runCatching { extractor.release() }
        null
    }
}

/** Video hatasını kullanıcıya gösterilecek açık metne çevirir. */
private fun videoErrorMessage(strings: Strings, error: Throwable): String {
    val title = if (error is CardVideoEncoderException) {
        strings.get("share_card_video_codec_failed")
    } else {
        strings.get("share_card_video_failed")
    }
    val detail = error.message?.takeIf { it.isNotBlank() }
    return if (detail == null) title else "$title\n$detail"
}

/** Compose tarafında yazı tipi eşlemesi. */
private fun ShareCardFont.composeFamily(): FontFamily = when (this) {
    ShareCardFont.SANS -> FontFamily.SansSerif
    ShareCardFont.SERIF -> FontFamily.Serif
    ShareCardFont.MONO -> FontFamily.Monospace
    ShareCardFont.CONDENSED -> FontFamily.SansSerif
}

/** Yazı tipi seçim kutusu: "Aa" örneği ve adı. */
@Composable
private fun FontChip(
    label: String,
    family: FontFamily,
    selected: Boolean,
    accent: ComposeColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else ComposeColor.White.copy(alpha = 0.10f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else ComposeColor.White.copy(alpha = 0.26f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Aa",
            color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.95f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = family,
        )
        Text(
            text = label,
            color = ComposeColor.White.copy(alpha = 0.82f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Söz videosu oluşturma düğmesi. */
@Composable
private fun VideoCreateButton(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, maxLines = 1)
    }
}

/** Biçim seçim düğmesi. */
@Composable
private fun FormatChip(
    label: String,
    selected: Boolean,
    accent: ComposeColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else ComposeColor.White.copy(alpha = 0.10f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else ComposeColor.White.copy(alpha = 0.26f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.88f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Şablon seçim kutucuğu: küçük degrade önizleme ve ad. */
@Composable
private fun TemplateChip(
    template: ShareCardTemplate,
    label: String,
    accent: ComposeColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background: Brush = when (template) {
        ShareCardTemplate.AURORA -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.9f), ComposeColor(0xFF0B0B12))
        )
        ShareCardTemplate.NIGHT -> Brush.linearGradient(
            listOf(ComposeColor(0xFF16161B), ComposeColor(0xFF0A0A0D))
        )
        ShareCardTemplate.PAPER -> Brush.linearGradient(
            listOf(ComposeColor(0xFFF4EFE6), ComposeColor(0xFFDDD3C2))
        )
        ShareCardTemplate.VINYL -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.55f), ComposeColor(0xFF2A2A33))
        )
        ShareCardTemplate.GLASS -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.6f), ComposeColor(0xFF20253A), ComposeColor(0xFF0D1020))
        )
        ShareCardTemplate.NEON -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.88f), ComposeColor(0xFF060714), ComposeColor(0xFF00E5FF))
        )
        ShareCardTemplate.POLAROID -> Brush.linearGradient(
            listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFEAE3D6))
        )
        ShareCardTemplate.VINYL_DISC -> Brush.linearGradient(
            listOf(ComposeColor(0xFF1F1A30), ComposeColor(0xFF09090F))
        )
        ShareCardTemplate.MAGAZINE -> Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.72f), ComposeColor(0xFF101018))
        )
        ShareCardTemplate.SPOTIFY -> Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.75f), ComposeColor(0xFF121212))
        )
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else ComposeColor.White.copy(alpha = 0.26f),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(10.dp))
                .background(background)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.88f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

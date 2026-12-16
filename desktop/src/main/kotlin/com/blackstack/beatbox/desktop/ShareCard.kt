package com.blackstack.beatbox.desktop

import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Color
import java.awt.FileDialog
import java.awt.Font
import java.awt.FontMetrics
import java.awt.Frame
import java.awt.GradientPaint
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.LinearGradientPaint
import java.awt.RenderingHints
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Söz paylaşım kartı (APK'daki `LyricsShareCard` ekranının masaüstü karşılığı).
 *
 * Kart Java2D ile çizilir; önizleme ve kaydedilen PNG aynı çiziciden gelir.
 * Android sürümündeki beş şablon, dört yazı tipi, iki hiza, gönderi/hikâye
 * biçimleri ve ilerleme çubuğu desteklenir.
 */

/** Kart şablonları; [labelKey] DesktopStrings anahtarıdır. */
enum class ShareCardTemplate(val labelKey: String) {
    AURORA("card_template_aurora"),
    NIGHT("card_template_night"),
    PAPER("card_template_paper"),
    VINYL("card_template_vinyl"),
    SPOTIFY("card_template_spotify"),
}

/** Kart söz yazı tipi; [family] mantıksal yazı tipi ailesidir. */
enum class ShareCardFont(val labelKey: String, val family: String) {
    SANS("card_font_sans", Font.SANS_SERIF),
    SERIF("card_font_serif", Font.SERIF),
    MONO("card_font_mono", Font.MONOSPACED),
    CONDENSED("card_font_condensed", "Arial Narrow"),
}

/** Sözlerin kart içindeki hizası. */
enum class ShareCardAlign(val labelKey: String) {
    LEFT("card_align_left"),
    CENTER("card_align_center"),
}

/** Paylaşım biçimi: akış gönderisi (4:5) ya da hikâye (9:16). */
enum class ShareCardFormat(val labelKey: String, val ratioW: Int, val ratioH: Int) {
    FEED("share_format_post", 4, 5),
    STORY("share_format_story", 9, 16),
}

/** Kartta kullanılabilecek zaman damgalı tek söz satırı. */
data class ShareCardLine(val text: String, val startMs: Long)

/** Kartın çizim için gereken tüm bilgisi. */
data class ShareCardSpec(
    val title: String,
    val artist: String,
    val lines: List<String>,
    val template: ShareCardTemplate = ShareCardTemplate.AURORA,
    val format: ShareCardFormat = ShareCardFormat.FEED,
    val accent: Int = 0xFF7C4DFF.toInt(),
    val artwork: BufferedImage? = null,
    val footer: String = "BeatBox",
    val font: ShareCardFont = ShareCardFont.SANS,
    /** Varsa alt tarafta ince bir ilerleme çubuğu çizilir (video kareleri). */
    val progress: Float? = null,
    /** Söz giriş animasyonu: 0 gizli, 1 tam görünür (video kareleri). */
    val lyricReveal: Float = 1f,
    /** Kapak boyutu çarpanı; video karelerinde yavaş yakınlaşma için. */
    val artScale: Float = 1f,
    /** Arka plan kayması 0..1; video karelerinde degrade kayar. */
    val sweep: Float = 0f,
    val align: ShareCardAlign = ShareCardAlign.CENTER,
    /** Kullanıcının seçtiği arka plan fotoğrafı; degrade yerine çizilir. */
    val photo: BufferedImage? = null,
)

private const val CARD_STANDARD_WIDTH = 1080
private const val CARD_VIDEO_FPS = 24

/** Kartın yüksekliği, biçime göre genişlikten hesaplanır. */
fun cardHeight(width: Int, format: ShareCardFormat): Int =
    width * format.ratioH / format.ratioW

/** Kartı çizer. Pahalı iş olduğundan çağıran taraf arka planda çalıştırmalıdır. */
fun renderShareCard(spec: ShareCardSpec, width: Int = CARD_STANDARD_WIDTH): BufferedImage {
    val safeWidth = width.coerceAtLeast(16)
    val height = cardHeight(safeWidth, spec.format).coerceAtLeast(16)
    val image = BufferedImage(safeWidth, height, BufferedImage.TYPE_INT_ARGB)
    val g = image.createGraphics()
    try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)

        val w = safeWidth.toFloat()
        val h = height.toFloat()
        // Tüm ölçüler 1080 genişliğe göre yazıldı; farklı genişlikte ölçeklenir.
        val u = safeWidth / 1080f
        val accent = Color(spec.accent or 0xFF000000.toInt(), true)

        drawCardBackground(g, spec, w, h, u)

        val lightText = spec.template != ShareCardTemplate.PAPER || spec.photo != null
        val textColor = if (lightText) Color(255, 255, 255) else Color(28, 26, 24)
        val mutedColor = if (lightText) Color(255, 255, 255, 0xB3) else Color(28, 26, 24, 0x99)
        val fullSpread = spec.template == ShareCardTemplate.VINYL
        val spotify = spec.template == ShareCardTemplate.SPOTIFY

        val coverSize = (if (spec.format == ShareCardFormat.STORY) 360f else 300f) * u
        val contentTop: Float = when {
            spotify -> {
                val art = 150f * u * spec.artScale
                val artTop = 100f * u
                drawRoundedArtwork(g, spec.artwork, 80f * u, artTop, art, 24f * u, spec.accent, u)
                val headerFont = cardFont(spec.font, 40f * u, bold = true)
                val headerSubFont = cardFont(spec.font, 28f * u, bold = true)
                val headerFm = g.getFontMetrics(headerFont)
                val headerSubFm = g.getFontMetrics(headerSubFont)
                val textLeft = 80f * u + art + 30f * u
                val maxText = w - textLeft - 80f * u
                g.font = headerFont
                g.color = textColor
                g.drawString(ellipsize(spec.title, headerFm, maxText), textLeft, artTop + 62f * u)
                g.font = headerSubFont
                g.color = mutedColor
                g.drawString(ellipsize(spec.artist, headerSubFm, maxText), textLeft, artTop + 108f * u)
                artTop + art + 110f * u
            }
            !fullSpread -> {
                val coverTop = (if (spec.format == ShareCardFormat.STORY) 190f else 150f) * u
                val size = coverSize * spec.artScale
                drawRoundedArtwork(
                    g = g,
                    artwork = spec.artwork,
                    left = (w - size) / 2f,
                    top = coverTop,
                    size = size,
                    radius = 40f * u,
                    accent = spec.accent,
                    u = u,
                )
                coverTop + size + 100f * u
            }
            else -> (if (spec.format == ShareCardFormat.STORY) 520f else 420f) * u
        }

        // Seçili sözler: alanda dikey ortalanır, taşarsa yazı küçülür.
        val titleY = h - 240f * u
        val blockBottom = titleY - 90f * u
        val blockHeight = (blockBottom - contentTop).coerceAtLeast(200f * u)
        val text = spec.lines.joinToString("\n")
        var textSize = when (spec.lines.size) {
            0, 1 -> 76f
            2 -> 66f
            else -> 56f
        } * u
        var lyricFont = cardFont(spec.font, textSize, bold = true)
        var wrapped = wrapLines(text, lyricFont, w - 240f * u, g)
        var lineHeight = g.getFontMetrics(lyricFont).height + 18f * u
        var guard = 0
        while (wrapped.size * lineHeight > blockHeight && textSize > 34f * u && guard < 24) {
            textSize -= 3f * u
            lyricFont = cardFont(spec.font, textSize, bold = true)
            wrapped = wrapLines(text, lyricFont, w - 240f * u, g)
            lineHeight = g.getFontMetrics(lyricFont).height + 18f * u
            guard++
        }
        val totalHeight = wrapped.size * lineHeight
        val reveal = spec.lyricReveal.coerceIn(0f, 1f)
        val blockTop = contentTop + ((blockHeight - totalHeight) / 2f).coerceAtLeast(0f) +
            (1f - reveal) * 60f * u
        val lyricFm = g.getFontMetrics(lyricFont)
        val previousComposite = g.composite
        g.composite = AlphaComposite.SrcOver.derive(reveal.coerceIn(0f, 1f))
        g.font = lyricFont
        wrapped.forEachIndexed { index, line ->
            val baseline = blockTop + index * lineHeight + lyricFm.ascent
            val x = when (spec.align) {
                ShareCardAlign.LEFT -> 120f * u
                ShareCardAlign.CENTER -> (w - lyricFm.stringWidth(line)) / 2f
            }
            if (fullSpread) {
                g.color = Color(0, 0, 0, 153)
                g.drawString(line, x + 2f * u, baseline + 4f * u)
            }
            g.color = textColor
            g.drawString(line, x, baseline)
        }
        g.composite = previousComposite

        // Alt bilgi: şarkı adı, sanatçı ve uygulama imzası.
        val titleFont = cardFont(spec.font, 42f * u, bold = true)
        val artistFont = cardFont(spec.font, 32f * u, bold = true)
        val footerFont = cardFont(spec.font, 26f * u, bold = true)
        val footerTracking = 0.24f * 26f * u
        if (spotify) {
            // Şarkı adı üstte; altta yalnızca ince bir imza satırı kalır.
            drawTrackedText(
                g = g,
                text = spec.footer.uppercase(),
                x = 80f * u,
                baseline = h - 110f * u,
                font = footerFont,
                color = accent,
                tracking = footerTracking,
                align = ShareCardAlign.LEFT,
                maxWidth = w - 160f * u,
            )
        } else {
            val titleFm = g.getFontMetrics(titleFont)
            g.font = titleFont
            g.color = textColor
            g.drawString(ellipsize(spec.title, titleFm, w - 200f * u), w / 2f, titleY)
            val artistFm = g.getFontMetrics(artistFont)
            g.font = artistFont
            g.color = mutedColor
            g.drawString(ellipsize(spec.artist, artistFm, w - 200f * u), w / 2f, titleY + 50f * u)

            g.color = mutedColor
            g.fill(Rectangle2D.Float(w / 2f - 40f * u, titleY + 84f * u, 80f * u, 2f * u))
            drawTrackedText(
                g = g,
                text = spec.footer.uppercase(),
                x = w / 2f,
                baseline = titleY + 130f * u,
                font = footerFont,
                color = accent,
                tracking = footerTracking,
                align = ShareCardAlign.CENTER,
                maxWidth = w - 160f * u,
            )
        }

        // Video karelerinde altta ince ilerleme çubuğu.
        spec.progress?.let { value ->
            val barLeft = 120f * u
            val barRight = w - 120f * u
            val barY = h - 60f * u
            val barHeight = 6f * u
            val arc = barHeight
            g.color = Color(255, 255, 255, 0x33)
            g.fill(RoundRectangle2D.Float(barLeft, barY, barRight - barLeft, barHeight, arc, arc))
            val filled = barLeft + (barRight - barLeft) * value.coerceIn(0f, 1f)
            g.color = accent
            g.fill(RoundRectangle2D.Float(barLeft, barY, (filled - barLeft).coerceAtLeast(0f), barHeight, arc, arc))
        }
    } finally {
        g.dispose()
    }
    return image
}

/** Şablona göre arka planı çizer. */
private fun drawCardBackground(g: Graphics2D, spec: ShareCardSpec, w: Float, h: Float, u: Float) {
    val accent = spec.accent or 0xFF000000.toInt()
    // Kullanıcı fotoğraf seçtiyse degrade yerine fotoğraf çizilir.
    val photo = spec.photo
    if (photo != null) {
        drawCoverCropped(g, photo, w, h)
        // Yazı okunurluğu için koyu perde.
        g.color = Color(0, 0, 0, 0x8C)
        g.fill(Rectangle2D.Float(0f, 0f, w, h))
        return
    }
    // Hareket: degrade konumu kare boyunca hafifçe kayar.
    val shift = (spec.sweep.coerceIn(0f, 1f) - 0.5f) * 0.2f
    when (spec.template) {
        ShareCardTemplate.AURORA -> {
            g.paint = LinearGradientPaint(
                0f, shift * h, w, (1f + shift) * h,
                floatArrayOf(0f, 0.55f, 1f),
                arrayOf(
                    withAlpha(accent, 0.85f),
                    withAlpha(accent, 0.35f),
                    Color(0xFF0B0B12.toInt()),
                ),
            )
            g.fill(Rectangle2D.Float(0f, 0f, w, h))
        }
        ShareCardTemplate.NIGHT -> {
            g.color = Color(0xFF0A0A0D.toInt())
            g.fill(Rectangle2D.Float(0f, 0f, w, h))
            g.color = Color(accent)
            g.fill(Rectangle2D.Float(0f, 0f, w, 10f * u))
        }
        ShareCardTemplate.PAPER -> {
            g.color = Color(0xFFF4EFE6.toInt())
            g.fill(Rectangle2D.Float(0f, 0f, w, h))
        }
        ShareCardTemplate.VINYL -> {
            val art = spec.artwork
            if (art != null) {
                drawCoverCropped(g, art, w, h)
            } else {
                g.paint = GradientPaint(0f, 0f, withAlpha(accent, 0.9f), 0f, h, Color(0xFF09090C.toInt()))
                g.fill(Rectangle2D.Float(0f, 0f, w, h))
            }
            // Yazı okunurluğu için koyu perde.
            g.color = Color(0, 0, 0, 0xB3)
            g.fill(Rectangle2D.Float(0f, 0f, w, h))
        }
        // Spotify kartı: koyu zemin, üstte şarkı renginden ışık.
        ShareCardTemplate.SPOTIFY -> {
            g.color = Color(0xFF121212.toInt())
            g.fill(Rectangle2D.Float(0f, 0f, w, h))
            g.paint = GradientPaint(0f, -0.2f * h, withAlpha(accent, 0.75f), 0f, 0.9f * h, Color(0xFF121212.toInt()))
            g.fill(Rectangle2D.Float(0f, 0f, w, h))
        }
    }
}

/** Kapağı yuvarlatılmış kare olarak çizer; kapak yoksa degrade yer tutucu. */
private fun drawRoundedArtwork(
    g: Graphics2D,
    artwork: BufferedImage?,
    left: Float,
    top: Float,
    size: Float,
    radius: Float,
    accent: Int,
    u: Float,
) {
    if (size <= 0f) return
    val shape = RoundRectangle2D.Float(left, top, size, size, radius * 2f, radius * 2f)
    val oldClip = g.clip
    g.clip(shape)
    if (artwork != null) {
        drawCoverCropped(g, artwork, size, size, left, top)
    } else {
        g.paint = LinearGradientPaint(
            left, top, left + size, top + size,
            floatArrayOf(0f, 1f),
            arrayOf(withAlpha(accent, 0.95f), Color(0xFF15151C.toInt())),
        )
        g.fill(Rectangle2D.Float(left, top, size, size))
    }
    g.clip = oldClip

    // İnce ışık kenarı.
    g.color = Color(255, 255, 255, 0x33)
    g.stroke = BasicStroke(2f * u)
    g.draw(shape)
}

/** Görüntüyü verilen alana kırparak (cover) çizer. */
private fun drawCoverCropped(
    g: Graphics2D,
    image: BufferedImage,
    targetW: Float,
    targetH: Float,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
) {
    if (image.width <= 0 || image.height <= 0 || targetW <= 0f || targetH <= 0f) return
    val scale = maxOf(targetW / image.width, targetH / image.height)
    val drawW = kotlin.math.ceil(image.width * scale).toInt()
    val drawH = kotlin.math.ceil(image.height * scale).toInt()
    val dx = (offsetX + (targetW - drawW) / 2f).toInt()
    val dy = (offsetY + (targetH - drawH) / 2f).toInt()
    g.drawImage(image, dx, dy, drawW, drawH, null)
}

/** Yazı tipi ailesini seçer; "Arial Narrow" yoksa dar yazı tipi Sans'a düşer. */
private val narrowFontAvailable: Boolean by lazy {
    runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment()
            .availableFontFamilyNames
            .any { it.equals("Arial Narrow", ignoreCase = true) }
    }.getOrDefault(false)
}

private fun cardFont(font: ShareCardFont, size: Float, bold: Boolean): Font {
    val family = when (font) {
        ShareCardFont.SANS -> Font.SANS_SERIF
        ShareCardFont.SERIF -> Font.SERIF
        ShareCardFont.MONO -> Font.MONOSPACED
        ShareCardFont.CONDENSED -> if (narrowFontAvailable) "Arial Narrow" else Font.SANS_SERIF
    }
    val style = if (bold) Font.BOLD else Font.PLAIN
    val safeSize = size.coerceAtLeast(1f)
    return Font(family, style, safeSize.toInt()).deriveFont(safeSize)
}

/** Metni genişliğe sığacak biçimde kelime/karakter bazında böler. */
private fun wrapLines(text: String, font: Font, maxWidth: Float, g: Graphics2D): List<String> {
    val fm = g.getFontMetrics(font)
    val result = mutableListOf<String>()
    for (paragraph in text.split('\n')) {
        if (paragraph.isEmpty()) {
            result += ""
            continue
        }
        val words = paragraph.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            result += ""
            continue
        }
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (fm.stringWidth(candidate).toFloat() <= maxWidth) {
                current = StringBuilder(candidate)
                continue
            }
            if (current.isNotEmpty()) {
                result += current.toString()
                current = StringBuilder()
            }
            if (fm.stringWidth(word).toFloat() <= maxWidth) {
                current.append(word)
            } else {
                // Uzun kelimeyi karakter karakter böl.
                var chunk = StringBuilder()
                for (ch in word) {
                    if (chunk.isNotEmpty() && fm.stringWidth(chunk.toString() + ch).toFloat() > maxWidth) {
                        result += chunk.toString()
                        chunk = StringBuilder()
                    }
                    chunk.append(ch)
                }
                current = chunk
            }
        }
        if (current.isNotEmpty()) result += current.toString()
    }
    return result
}

/** Metni verilen genişliğe sığana kadar "…" ile kısaltır. */
private fun ellipsize(text: String, fm: FontMetrics, maxWidth: Float): String {
    if (fm.stringWidth(text).toFloat() <= maxWidth) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 1 && fm.stringWidth(text.substring(0, end) + ellipsis).toFloat() > maxWidth) end--
    return text.substring(0, end).trimEnd() + ellipsis
}

/**
 * Harf aralıklı alt bilgi yazısı çizer (Android'deki `letterSpacing = 0.24`).
 * [x] hizaya göre sol kenar ya da merkez noktasıdır.
 */
private fun drawTrackedText(
    g: Graphics2D,
    text: String,
    x: Float,
    baseline: Float,
    font: Font,
    color: Color,
    tracking: Float,
    align: ShareCardAlign,
    maxWidth: Float,
) {
    val fm = g.getFontMetrics(font)
    val shown = if (fm.stringWidth(text).toFloat() + tracking * (text.length - 1).coerceAtLeast(0) <= maxWidth) {
        text
    } else {
        ellipsize(text, fm, maxWidth - tracking * 4f)
    }
    val chars = shown.toCharArray()
    if (chars.isEmpty()) return
    val widths = IntArray(chars.size) { fm.charWidth(chars[it]) }
    val total = widths.sum() + tracking * (chars.size - 1).coerceAtLeast(0)
    var cursor = when (align) {
        ShareCardAlign.LEFT -> x
        ShareCardAlign.CENTER -> x - total / 2f
    }
    g.font = font
    g.color = color
    for (index in chars.indices) {
        g.drawString(chars[index].toString(), cursor, baseline)
        cursor += widths[index] + tracking
    }
}

private fun withAlpha(color: Int, alpha: Float): Color =
    Color(
        (alpha.coerceIn(0f, 1f) * 255).toInt(),
        (color shr 16) and 0xFF,
        (color shr 8) and 0xFF,
        color and 0xFF,
    )

/** Kart dosyası kaydetme, panoya kopyalama ve klasörde gösterme yardımcıları. */
object ShareCardIO {
    /** PNG kartların varsayılan klasörü: `~/Pictures/BeatBox` (olmazsa `~/.beatbox/share`). */
    fun defaultImageDir(): File =
        ensureDir(File(System.getProperty("user.home"), "Pictures${File.separator}BeatBox"))

    /** Söz videolarının varsayılan klasörü: `~/Videos/BeatBox` (olmazsa `~/.beatbox/share`). */
    fun defaultVideoDir(): File =
        ensureDir(File(System.getProperty("user.home"), "Videos${File.separator}BeatBox"))

    private fun ensureDir(dir: File): File {
        if (dir.isDirectory || dir.mkdirs()) return dir
        return File(System.getProperty("user.home"), ".beatbox${File.separator}share").apply { mkdirs() }
    }

    /** Kartı PNG olarak yazar; oluşan dosyayı döndürür. */
    fun savePng(
        image: BufferedImage,
        dir: File = defaultImageDir(),
        name: String = "beatbox-card-${System.currentTimeMillis()}.png",
    ): Result<File> = runCatching {
        if (!dir.isDirectory && !dir.mkdirs()) error("Klasör oluşturulamadı: ${dir.path}")
        val file = File(dir, name)
        val written = ImageIO.write(image, "png", file)
        if (!written || !file.isFile || file.length() == 0L) error("PNG yazılamadı")
        cleanupOldFiles(dir)
        file
    }

    /** Görüntüyü sistem panosuna kopyalar. */
    fun copyImageToClipboard(image: BufferedImage): Boolean = runCatching {
        val transferable = object : Transferable {
            override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)
            override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.imageFlavor
            override fun getTransferData(flavor: DataFlavor): Any {
                if (flavor != DataFlavor.imageFlavor) throw UnsupportedFlavorException(flavor)
                return image
            }
        }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(transferable, null)
    }.isSuccess

    /** Dosyayı Windows Gezgini'nde seçili olarak açar. */
    fun openInExplorer(file: File): Boolean = runCatching {
        val target = if (file.exists()) file else file.parentFile ?: return false
        ProcessBuilder("explorer.exe", "/select,${target.absolutePath}").start()
    }.isSuccess

    /**
     * Arka plan fotoğrafı için dosya seçici açar (Windows'un yerel penceresi).
     * Kullanıcı vazgeçerse `null` döner.
     */
    fun chooseImageFile(): File? = runCatching {
        val dialog = FileDialog(null as Frame?, "BeatBox", FileDialog.LOAD)
        dialog.file = "*.png;*.jpg;*.jpeg;*.webp;*.bmp;*.gif"
        dialog.setFilenameFilter { _, name ->
            val lower = name.lowercase()
            cardImageExtensions.any { lower.endsWith(it) }
        }
        dialog.isVisible = true
        val directory = dialog.directory
        val name = dialog.file
        if (directory.isNullOrBlank() || name.isNullOrBlank()) null else File(directory, name)
    }.getOrNull()

    /** Diskten görsel okur; bozuk ya da desteklenmeyen dosyada `null` döner. */
    fun loadImage(file: File): BufferedImage? = runCatching {
        if (file.isFile) ImageIO.read(file) else null
    }.getOrNull()

    /** Paylaşım klasöründeki bir aydan eski dosyaları temizler. */
    fun cleanupOldFiles(dir: File, maxAgeMs: Long = 30L * 24 * 60 * 60 * 1000) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        runCatching {
            dir.listFiles()?.forEach { if (it.isFile && it.lastModified() < cutoff) it.delete() }
        }
    }
}

private val cardImageExtensions = setOf(".png", ".jpg", ".jpeg", ".webp", ".bmp", ".gif")

/**
 * Video karesi için zaman çizelgesine göre kart bilgisini üretir.
 *
 * Saf fonksiyondur; testlerde kodlayıcı çalıştırmadan zaman çizelgesi
 * davranışı doğrulanabilir. [index]. karede geçerli söz satırı, giriş
 * animasyonu, kapak yakınlaşması, degrade kayması ve ilerleme hesaplanır.
 * Senkronsuz sözlerde (tüm satırlar aynı anda başlar) geçerli satır seçilmez;
 * kartın seçili satırları sabit kalır.
 */
fun cardVideoFrameSpec(
    base: ShareCardSpec,
    lines: List<ShareCardLine>,
    fromMs: Long,
    fps: Int,
    index: Int,
    frameCount: Int,
): ShareCardSpec {
    val timed = lines.sortedBy { it.startMs }
    val safeFps = fps.coerceAtLeast(1)
    val safeCount = frameCount.coerceAtLeast(1)
    val safeFrom = fromMs.coerceAtLeast(0L)
    val t = safeFrom + index.toLong() * 1000L / safeFps
    // Birden çok satırın tümü aynı anda başlıyorsa sözler senkronsuzdur.
    val untimed = timed.size > 1 && timed.all { it.startMs == timed.first().startMs }
    // O an söylenen satır; söz yoksa seçili satırlar sabit kalır.
    val active = if (untimed) null else timed.lastOrNull { it.startMs <= t }
    val lineStart = active?.startMs ?: safeFrom
    // Satır 0,35 saniyede aşağıdan yükselerek belirir.
    val entered = ((t - lineStart) / 350f).coerceIn(0f, 1f)
    return base.copy(
        lines = active?.let { listOf(it.text) } ?: base.lines,
        progress = (index + 1f) / safeCount,
        lyricReveal = 1f - (1f - entered) * (1f - entered),
        artScale = 1f + 0.05f * index / safeCount,
        sweep = index.toFloat() / safeCount,
    )
}

/** Video kare sayısı: süre × kare hızı (en az 1). */
fun cardVideoFrameCount(seconds: Int, fps: Int = CARD_VIDEO_FPS): Int =
    ((seconds.coerceAtLeast(1) * 1000L * fps.coerceAtLeast(1)) / 1000L).toInt().coerceAtLeast(1)

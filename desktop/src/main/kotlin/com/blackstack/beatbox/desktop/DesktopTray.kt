package com.blackstack.beatbox.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.rememberTrayState
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.Strings
import java.awt.Color as AwtColor
import java.awt.Font
import java.awt.Image
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

/**
 * Sistem tepsisi ile pencere arasında paylaşılan durum.
 *
 * Tepsi menüsü [application] kapsamında, oynatma durumu ise pencere içinde
 * yaşadığı için bu küçük köprü gerekir.
 */
class TrayController {
    var strings by mutableStateOf(Strings(AppLanguage.TR))
    var isPlaying by mutableStateOf(false)
    var title by mutableStateOf<String?>(null)
    /** Sessiz denetim yeni bir sürüm bulduysa menüde kısa bir satır görünür. */
    var updateAvailable by mutableStateOf(false)
    /** Metin alanı veya pencere açıkken düz klavye kısayollarını engeller. */
    var shortcutsBlocked by mutableStateOf(false)
    var onTogglePlay: () -> Unit = {}
    var onNext: () -> Unit = {}
    var onPrevious: () -> Unit = {}
}

/**
 * BeatBox sistem tepsisi simgesi ve menüsü.
 *
 * Menü: pencereyi göster, çal/duraklat, önceki/sonraki, çıkış.
 */
@Composable
fun ApplicationScope.BeatBoxTray(
    controller: TrayController,
    onShow: () -> Unit,
    onExit: () -> Unit,
) {
    val trayState = rememberTrayState()
    val painter = remember { trayIconPainter() }
    val strings = controller.strings
    val tooltip = buildString {
        append("Neuro")
        controller.title?.takeIf { it.isNotBlank() }?.let { append(" — ").append(it) }
    }

    Tray(
        icon = painter,
        state = trayState,
        onAction = onShow,
        tooltip = tooltip,
        menu = {
            Item(strings.dt("tray_show"), onClick = onShow)
            if (controller.updateAvailable) {
                Item(strings.get("update_available"), onClick = onShow)
            }
            Separator()
            Item(
                text = strings.get(if (controller.isPlaying) "pause" else "play"),
                onClick = { controller.onTogglePlay() },
            )
            Item(strings.get("previous"), onClick = { controller.onPrevious() })
            Item(strings.get("next"), onClick = { controller.onNext() })
            Separator()
            Item(strings.dt("tray_exit"), onClick = onExit)
        },
    )
}

/**
 * Masaüstü penceresi ve görev çubuğu için yüksek çözünürlüklü BeatBox simgesi.
 */
fun desktopWindowIconPainter(): BitmapPainter = loadIconPainter(targetSize = null)

/**
 * Sistem tepsisi için `beatbox_icon.png` kaynağını 32×32 boyutuna ölçekler;
 * kaynak okunamazsa vektör yedeğini çizer.
 */
private fun trayIconPainter(): BitmapPainter = loadIconPainter(targetSize = 32)

private fun loadIconPainter(targetSize: Int?): BitmapPainter {
    val resource = Thread.currentThread().contextClassLoader?.getResourceAsStream("beatbox_icon.png")
    val loaded = resource?.use { stream -> runCatching { ImageIO.read(stream) }.getOrNull() }
    if (loaded != null) {
        val outImage = if (targetSize == null || (loaded.width == targetSize && loaded.height == targetSize)) {
            loaded
        } else {
            val scaled = BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_ARGB)
            val g = scaled.createGraphics()
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g.drawImage(loaded.getScaledInstance(targetSize, targetSize, Image.SCALE_SMOOTH), 0, 0, null)
            } finally {
                g.dispose()
            }
            scaled
        }
        return BitmapPainter(outImage.toComposeImageBitmap())
    }
    return fallbackTrayPainter(targetSize ?: 64)
}

private fun fallbackTrayPainter(size: Int): BitmapPainter {
    val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = image.createGraphics()
    try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)

        val shape = RoundRectangle2D.Float(1f, 1f, size - 2f, size - 2f, size * 0.34f, size * 0.34f)
        g.paint = java.awt.GradientPaint(
            0f, 0f, AwtColor(0x19, 0x1F, 0x34),
            size.toFloat(), size.toFloat(), AwtColor(0x10, 0x14, 0x24),
        )
        g.fill(shape)

        g.color = AwtColor.WHITE
        g.font = Font("Segoe UI Symbol", Font.BOLD, (size * 0.65f).toInt())
        val text = "♪"
        val metrics = g.fontMetrics
        val x = (size - metrics.stringWidth(text)) / 2
        val y = (size - metrics.height) / 2 + metrics.ascent
        g.drawString(text, x, y)
    } finally {
        g.dispose()
    }
    return BitmapPainter(image.toComposeImageBitmap())
}

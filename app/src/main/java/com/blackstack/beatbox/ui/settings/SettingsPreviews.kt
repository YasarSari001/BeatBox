package com.blackstack.beatbox.ui.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.VisualizerStyle
import com.blackstack.beatbox.ui.player.PlayerBackgroundStyle
import com.blackstack.beatbox.ui.player.PlayerSliderStyle
import com.blackstack.beatbox.ui.player.PlayerStyleConfig
import com.blackstack.beatbox.ui.player.PlayerThumbnailStyle
import com.blackstack.beatbox.ui.player.PlayerType
import com.blackstack.beatbox.ui.theme.MotionBlurLevel
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.ui.theme.ThemeMode
import com.blackstack.beatbox.ui.theme.ThemePaletteStyle
import com.blackstack.beatbox.ui.theme.generateColorScheme
import com.blackstack.beatbox.ui.theme.withBeatBoxPolish
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Görünüm ayarları ekranının en üstünde yer alan canlı Neuro arayüz önizlemesi.
 * Tema modu, tohum renk, palet stili ve kontrast değişikliklerini anında yansıtır.
 */
@Composable
fun LiveAppearancePreviewCard(
    strings: Strings,
    themeConfig: ThemeConfig,
) {
    val systemDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isDark = themeConfig.isDark(systemDark)
    val pureBlack = themeConfig.isPureBlack(systemDark)
    val preserveGray = themeConfig.paletteStyle == ThemePaletteStyle.MONOCHROME ||
        themeConfig.paletteStyle == ThemePaletteStyle.NEUTRAL
    val scheme = remember(themeConfig, isDark, pureBlack) {
        generateColorScheme(themeConfig.selectedThemeColor, isDark, themeConfig.paletteStyle)
            .withBeatBoxPolish(pureBlack = pureBlack, preserveGrayscale = preserveGray)
    }

    SettingsGroupCard(
        title = strings.get("theme_preview"),
        headerIcon = Icons.Rounded.Palette,
        accentColor = scheme.primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Miniature Neuro app screen frame
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.background,
                border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Mini Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainerHigh.copy(alpha = 0.85f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(scheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = scheme.primary, modifier = Modifier.size(14.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(6, 12, 9, 14, 7).forEachIndexed { idx, h ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(h.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (idx % 2 == 0) scheme.primary else scheme.secondary),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(scheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Settings, null, tint = scheme.primary, modifier = Modifier.size(14.dp))
                        }
                    }

                    // Mini Now Playing Hero Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        scheme.primary.copy(alpha = 0.26f),
                                        scheme.surfaceContainer,
                                    ),
                                ),
                            )
                            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Album, null, tint = scheme.onPrimary, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = strings.get("theme_preview_title"),
                                color = scheme.onSurface,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = strings.get("theme_preview_subtitle"),
                                color = scheme.onSurfaceVariant,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(scheme.onSurface.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.58f)
                                        .height(3.dp)
                                        .background(Brush.horizontalGradient(listOf(scheme.primary, scheme.secondary))),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(scheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Mini Bottom Navigation Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainerHigh.copy(alpha = 0.88f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.primary.copy(alpha = 0.24f))
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Home, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        }
                        Icon(Icons.Rounded.GraphicEq, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Icon(Icons.Rounded.LibraryMusic, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Color role swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    scheme.primary to "Primary",
                    scheme.secondary to "Second",
                    scheme.tertiary to "Accent",
                    scheme.surfaceContainerHighest to "Surface",
                ).forEach { (swatch, name) ->
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(swatch)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(name, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/**
 * Oynatıcı stili ayarlarının en üstündeki canlı mini oynatıcı önizlemesi.
 * Tüm düzen, arka plan, kapak, plak, ilerleme çubuğu, aura ve görselleştirici
 * ayarları değiştiği anda burada canlı görünür.
 */
@Composable
fun LivePlayerStylePreviewCard(
    strings: Strings,
    config: PlayerStyleConfig,
    visualizerStyle: VisualizerStyle,
    tempoViz: Boolean,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val inf = rememberInfiniteTransition(label = "player_style_preview")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "player_preview_phase",
    )
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "player_preview_spin",
    )

    val controlTint = if (config.monochromeControls) Color.White else primary
    val bgBrush = when (config.backgroundStyle) {
        PlayerBackgroundStyle.SOLID -> Brush.verticalGradient(listOf(Color(0xFF10131C), Color(0xFF10131C)))
        PlayerBackgroundStyle.GRADIENT -> Brush.verticalGradient(listOf(primary.copy(alpha = 0.55f), Color(0xFF0A0C14)))
        PlayerBackgroundStyle.ANIMATED_GRADIENT -> Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.45f + 0.15f * sin(phase)),
                secondary.copy(alpha = 0.35f + 0.15f * cos(phase)),
                Color(0xFF090B12),
            ),
        )
        PlayerBackgroundStyle.LIQUID -> Brush.radialGradient(
            listOf(
                tertiary.copy(alpha = 0.55f),
                primary.copy(alpha = 0.38f),
                Color(0xFF080A12),
            ),
            center = Offset(180f + 90f * sin(phase), 160f + 60f * cos(phase)),
            radius = 480f,
        )
        PlayerBackgroundStyle.BLURRED_ARTWORK -> Brush.verticalGradient(
            listOf(primary.copy(alpha = 0.45f), secondary.copy(alpha = 0.28f), Color(0xFF090B12)),
        )
    }

    SettingsGroupCard(
        title = strings.get("wizard_preview_label"),
        headerIcon = Icons.Rounded.Style,
        accentColor = SettingsAccents.cyan(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .height(232.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(bgBrush)
                .border(
                    width = if (config.ambientEdgeAura) 2.dp else 1.dp,
                    brush = if (config.ambientEdgeAura) {
                        Brush.linearGradient(listOf(primary, secondary, tertiary))
                    } else {
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.10f)))
                    },
                    shape = RoundedCornerShape(24.dp),
                ),
        ) {
            if (config.thumbnailStyle == PlayerThumbnailStyle.FULLSCREEN) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(primary.copy(alpha = 0.32f), Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        ),
                )
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (config.showCollapseButton && !config.actionsAtBottom) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    } else {
                        Spacer(Modifier.size(18.dp))
                    }
                    if (tempoViz) {
                        VisualizerMiniCanvas(visualizerStyle, primary, secondary, phase, Modifier.width(68.dp).height(18.dp))
                    } else {
                        Text("NEURO", fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.65f))
                    }
                    Icon(Icons.Rounded.Favorite, null, tint = controlTint.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                }

                // Artwork / Vinyl stage
                if (config.thumbnailStyle == PlayerThumbnailStyle.COMPACT) {
                    Box(contentAlignment = Alignment.Center) {
                        if (config.vinylMode) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .graphicsLayer { rotationZ = spin }
                                    .clip(CircleShape)
                                    .background(Color(0xFF0E1017))
                                    .border(2.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(primary, tertiary))),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(primary, secondary, tertiary)))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Album, null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(16.dp))
                }

                if (config.showLyricsOnPlayer) {
                    Text(
                        text = "♪  Aurora lights fall slow tonight…",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }

                // Title + Slider + Transport
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text("Midnight Drive", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(playerTypeLabel(strings, config.playerType), fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.68f))
                        }
                    }

                    PlayerSliderCanvas(
                        style = config.sliderStyle,
                        thicknessDp = config.sliderThicknessDp,
                        activeColor = controlTint,
                        inactiveColor = Color.White.copy(alpha = 0.25f),
                        phase = phase,
                        modifier = Modifier.fillMaxWidth().height(16.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(16.dp))
                        val playShape = if (config.useRoundedRectPlayButton && config.playerType == PlayerType.MODERN) {
                            RoundedCornerShape(12.dp)
                        } else {
                            CircleShape
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(playShape)
                                .background(controlTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                null,
                                tint = if (config.monochromeControls) Color.Black else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerTypePreview(type: PlayerType) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF141724))
            .border(1.dp, primary.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
            .padding(5.dp),
    ) {
        when (type) {
            PlayerType.MODERN -> {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(primary))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.width(22.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(0.85f)))
                        Box(Modifier.width(16.dp).height(3.dp).clip(CircleShape).background(primary.copy(0.75f)))
                    }
                }
            }
            PlayerType.VINTAGE -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0A0B10)).border(2.dp, primary, CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(primary))
                    }
                }
            }
            PlayerType.CLASSIC -> {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(26.dp).height(11.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(0.8f)))
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(0.5f)))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White)) }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerThumbnailPreview(style: PlayerThumbnailStyle) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF141724))
            .border(1.dp, primary.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (style == PlayerThumbnailStyle.COMPACT) {
            Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Brush.linearGradient(listOf(primary, MaterialTheme.colorScheme.secondary))))
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.85f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)))))
        }
    }
}

@Composable
fun PlayerBackgroundPreview(style: PlayerBackgroundStyle) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val brush = when (style) {
        PlayerBackgroundStyle.SOLID -> Brush.linearGradient(listOf(Color(0xFF151926), Color(0xFF151926)))
        PlayerBackgroundStyle.GRADIENT -> Brush.verticalGradient(listOf(primary, Color(0xFF0B0E17)))
        PlayerBackgroundStyle.ANIMATED_GRADIENT -> Brush.linearGradient(listOf(primary, secondary, Color(0xFF0B0E17)))
        PlayerBackgroundStyle.LIQUID -> Brush.radialGradient(listOf(MaterialTheme.colorScheme.tertiary, primary, Color(0xFF090B12)))
        PlayerBackgroundStyle.BLURRED_ARTWORK -> Brush.linearGradient(listOf(primary.copy(alpha = 0.65f), secondary.copy(alpha = 0.65f)))
    }
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(9.dp)),
    )
}

@Composable
fun PlayerSliderPreview(style: PlayerSliderStyle, thicknessDp: Float = 4f) {
    val primary = MaterialTheme.colorScheme.primary
    PlayerSliderCanvas(
        style = style,
        thicknessDp = thicknessDp,
        activeColor = primary,
        inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
        phase = 0.5f,
        modifier = Modifier.width(64.dp).height(24.dp),
    )
}

@Composable
fun VisualizerStylePreview(style: VisualizerStyle) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inf = rememberInfiniteTransition(label = "viz_choice_preview")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "viz_choice_phase",
    )
    VisualizerMiniCanvas(style, primary, secondary, phase, Modifier.width(58.dp).height(28.dp))
}

@Composable
fun MotionBlurPreview(level: MotionBlurLevel) {
    val primary = MaterialTheme.colorScheme.primary
    val count = when (level) {
        MotionBlurLevel.LOW -> 2
        MotionBlurLevel.MEDIUM -> 3
        MotionBlurLevel.HIGH -> 5
    }
    Box(
        modifier = Modifier.width(56.dp).height(28.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        repeat(count) { i ->
            val alpha = ((i + 1).toFloat() / count) * 0.9f
            Box(
                modifier = Modifier
                    .padding(start = (i * (24 / count)).dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(primary.copy(alpha = alpha)),
            )
        }
    }
}

@Composable
private fun PlayerSliderCanvas(
    style: PlayerSliderStyle,
    thicknessDp: Float,
    activeColor: Color,
    inactiveColor: Color,
    phase: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val splitX = size.width * 0.62f
        val strokePx = thicknessDp.coerceIn(2f, 8f).dp.toPx() * 0.65f

        drawLine(
            color = inactiveColor,
            start = Offset(splitX, midY),
            end = Offset(size.width, midY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )

        when (style) {
            PlayerSliderStyle.WAVY, PlayerSliderStyle.SQUIGGLY -> {
                val amp = if (style == PlayerSliderStyle.SQUIGGLY) size.height * 0.34f else size.height * 0.22f
                val path = Path()
                val steps = 28
                for (i in 0..steps) {
                    val x = splitX * i / steps
                    val y = midY + sin(phase * 2f + i * 0.65f) * amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = activeColor, style = Stroke(width = strokePx, cap = StrokeCap.Round))
            }
            PlayerSliderStyle.WAVEFORM -> {
                val bars = 12
                val bw = (splitX / bars) * 0.55f
                for (i in 0 until bars) {
                    val h = size.height * (0.28f + 0.65f * ((sin(phase + i * 0.9f) + 1f) / 2f))
                    val x = i * (splitX / bars)
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(x, midY - h / 2f),
                        size = Size(bw.coerceAtLeast(2f), h),
                        cornerRadius = CornerRadius(bw / 2f),
                    )
                }
            }
            PlayerSliderStyle.SLIM, PlayerSliderStyle.DEFAULT -> {
                val w = if (style == PlayerSliderStyle.SLIM) strokePx * 0.7f else strokePx * 1.15f
                drawLine(
                    color = activeColor,
                    start = Offset(0f, midY),
                    end = Offset(splitX, midY),
                    strokeWidth = w,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(color = Color.White, radius = (strokePx * 1.15f).coerceAtLeast(4f), center = Offset(splitX, midY))
    }
}

@Composable
private fun VisualizerMiniCanvas(
    style: VisualizerStyle,
    primary: Color,
    secondary: Color,
    phase: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (style) {
            VisualizerStyle.BARS -> {
                val count = 8
                val gap = 2.dp.toPx()
                val bw = (w - gap * (count - 1)) / count
                for (i in 0 until count) {
                    val bh = h * (0.25f + 0.7f * ((sin(phase + i * 0.7f) + 1f) / 2f))
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(primary, secondary)),
                        topLeft = Offset(i * (bw + gap), (h - bh) / 2f),
                        size = Size(bw.coerceAtLeast(1.5f), bh),
                        cornerRadius = CornerRadius(bw / 2f),
                    )
                }
            }
            VisualizerStyle.AURORA_WAVE -> {
                val path = Path()
                val steps = 20
                for (i in 0..steps) {
                    val x = w * i / steps
                    val y = h / 2f + sin(phase + i * 0.55f) * (h * 0.35f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, brush = Brush.horizontalGradient(listOf(primary, secondary)), style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            VisualizerStyle.RADIAL_RING -> {
                val c = Offset(w / 2f, h / 2f)
                val baseR = minOf(w, h) * 0.28f
                val rays = 12
                for (i in 0 until rays) {
                    val ang = (2 * PI * i / rays).toFloat()
                    val ext = (2f + 4f * ((sin(phase + i) + 1f) / 2f))
                    drawLine(
                        color = if (i % 2 == 0) primary else secondary,
                        start = Offset(c.x + cos(ang) * baseR, c.y + sin(ang) * baseR),
                        end = Offset(c.x + cos(ang) * (baseR + ext), c.y + sin(ang) * (baseR + ext)),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            VisualizerStyle.MINIMAL_LINE -> {
                val midY = h / 2f
                val pw = w * (0.3f + 0.65f * ((sin(phase) + 1f) / 2f))
                drawLine(primary.copy(alpha = 0.25f), Offset(0f, midY), Offset(w, midY), 2.dp.toPx(), StrokeCap.Round)
                drawLine(
                    brush = Brush.horizontalGradient(listOf(primary, secondary)),
                    start = Offset((w - pw) / 2f, midY),
                    end = Offset((w + pw) / 2f, midY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

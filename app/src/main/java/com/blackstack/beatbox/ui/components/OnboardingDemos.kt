package com.blackstack.beatbox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.theme.DefaultThemeSeedColor
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.ThemePaletteStyle
import com.blackstack.beatbox.ui.theme.generateColorScheme
import com.blackstack.beatbox.ui.theme.pureBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Onboarding'deki etkileşimli mini demolar.
 *
 * Her demo kullanıcının gerçekten dokunabildiği küçük bir oynatıcı parçasıdır:
 * kaydırma, canlı karaoke ve tema seçimi. Hareket azaltma açıkken animasyon
 * yerine sabit bir son durum gösterilir.
 */

/** Kaydırma demosundaki örnek parça. */
private data class DemoTrack(
    val title: String,
    val artist: String,
    val colorA: Color,
    val colorB: Color,
)

private val demoTracks = listOf(
    DemoTrack("Aurora Lights", "BeatBox Demo", Color(0xFF9C27B0), Color(0xFF00E5FF)),
    DemoTrack("Neon Sky", "BeatBox Demo", Color(0xFF00E5FF), Color(0xFF2E7DFF)),
    DemoTrack("Velvet Night", "BeatBox Demo", Color(0xFFFF2E93), Color(0xFFFFD60A)),
)

/** Kaydırma demosu: mini oynatıcı kartı sağa ya da sola çekilir, parça değişir. */
@Composable
fun SwipeDemo(accent: Color, hint: String) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = rememberNavigationHaptic()
    val scope = rememberCoroutineScope()
    var index by remember { mutableIntStateOf(0) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val threshold = with(LocalDensity.current) { 64.dp.toPx() }
    val track = demoTracks[index]

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Arkadaki kart sıradaki parçayı sezdirir.
            Box(
                modifier = Modifier
                    .width(232.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.05f)),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .width(244.dp)
                    .heightIn(min = 86.dp)
                    .graphicsLayer {
                        translationX = dragX
                        rotationZ = (dragX / 42f).coerceIn(-9f, 9f)
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(track.colorA.copy(alpha = 0.55f), Color(0xFF161A26))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                    .semantics { contentDescription = hint }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val moved = dragX
                                if (abs(moved) >= threshold) {
                                    index = if (moved < 0f) {
                                        (index + 1) % demoTracks.size
                                    } else {
                                        (index + demoTracks.size - 1) % demoTracks.size
                                    }
                                    haptic()
                                }
                                scope.launch {
                                    animate(
                                        initialValue = dragX,
                                        targetValue = 0f,
                                        animationSpec = if (reducedMotion) {
                                            tween(0)
                                        } else {
                                            BeatBoxMotion.Snappy
                                        },
                                    ) { value, _ -> dragX = value }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    animate(
                                        initialValue = dragX,
                                        targetValue = 0f,
                                        animationSpec = if (reducedMotion) {
                                            tween(0)
                                        } else {
                                            BeatBoxMotion.Snappy
                                        },
                                    ) { value, _ -> dragX = value }
                                }
                            },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                dragX += amount
                            },
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(track.colorA, track.colorB))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        listOf(8, 14, 10, 18, 12, 16).forEachIndexed { i, barHeight ->
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(barHeight.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (i % 2 == 0) accent else track.colorB),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = hint,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** Karaoke demosu: iki söz satırı şarkıyla akar gibi renklenir. */
@Composable
fun KaraokeDemo(accent: Color, lyric1: String, lyric2: String, hint: String) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = rememberNavigationHaptic()
    val interaction = remember { MutableInteractionSource() }
    var playing by remember { mutableStateOf(true) }
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(playing, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (playing) {
            while (true) {
                progress.snapTo(0f)
                progress.animateTo(1f, animationSpec = tween(4200, easing = LinearEasing))
                delay(700)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .width(268.dp)
                .pressSpring(interaction, 0.98f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.22f), Color(0xFF141622))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .clickable(interactionSource = interaction, indication = null) {
                    haptic()
                    playing = !playing
                }
                .semantics { contentDescription = hint }
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = accent.copy(alpha = 0.9f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(10.dp))
            KaraokeLine(
                text = lyric1,
                accent = accent,
                active = true,
                progress = { (progress.value * 2f).coerceIn(0f, 1f) },
            )
            Spacer(Modifier.height(8.dp))
            KaraokeLine(
                text = lyric2,
                accent = accent,
                active = false,
                progress = { (progress.value * 2f - 1f).coerceIn(0f, 1f) },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = hint,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** Tek söz satırı: taban metnin üstüne ilerleme kadar vurgu rengi çizilir. */
@Composable
private fun KaraokeLine(
    text: String,
    accent: Color,
    active: Boolean,
    progress: () -> Float,
) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = Color.White.copy(alpha = if (active) 0.42f else 0.30f),
            fontSize = if (active) 16.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = text,
            color = if (active) accent else Color.White.copy(alpha = 0.85f),
            fontSize = if (active) 16.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.drawWithContent {
                val fraction = progress().coerceIn(0f, 1f)
                if (fraction > 0f) {
                    clipRect(right = size.width * fraction) {
                        this@drawWithContent.drawContent()
                    }
                }
            },
        )
    }
}

/** Tema demosundaki hazır renkler. */
private data class DemoThemePreset(
    val labelKey: String,
    val seed: Color,
    val style: ThemePaletteStyle,
    val amoled: Boolean = false,
)

private val demoThemePresets = listOf(
    DemoThemePreset("theme_preset_aurora", DefaultThemeSeedColor, ThemePaletteStyle.TONAL_SPOT),
    DemoThemePreset("theme_preset_neon", Color(0xFF00F5D4), ThemePaletteStyle.VIBRANT),
    DemoThemePreset("theme_preset_rose", Color(0xFFF2CC8F), ThemePaletteStyle.EXPRESSIVE),
    DemoThemePreset("theme_preset_amoled", Color(0xFF6750A4), ThemePaletteStyle.TONAL_SPOT, amoled = true),
)

/** Tema demosu: renk seçilince mini oynatıcı önizlemesi anında değişir. */
@Composable
fun ThemeDemo(
    strings: com.blackstack.beatbox.Strings,
    hint: String,
    onAccentChange: (Color) -> Unit,
) {
    val haptic = rememberNavigationHaptic()
    var selected by remember { mutableIntStateOf(0) }
    val preset = demoThemePresets[selected]
    val scheme = remember(selected) {
        val base = generateColorScheme(preset.seed, darkTheme = true, paletteStyle = preset.style)
        if (preset.amoled) base.pureBlack() else base
    }
    LaunchedEffect(scheme.primary) { onAccentChange(scheme.primary) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Mini oynatıcı önizlemesi.
        Column(
            modifier = Modifier
                .width(268.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(scheme.surfaceContainer)
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(scheme.onSurface.copy(alpha = 0.85f)),
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.onSurfaceVariant.copy(alpha = 0.7f)),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                listOf(10, 20, 14, 26, 16, 22, 12, 18).forEachIndexed { i, barHeight ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(barHeight.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i < 4) scheme.primary else scheme.secondary.copy(alpha = 0.55f)
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            demoThemePresets.forEachIndexed { i, item ->
                val active = i == selected
                val interaction = remember(i) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .pressSpring(interaction, 0.90f)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (item.amoled) {
                                Brush.linearGradient(listOf(Color(0xFF050505), Color(0xFF141414)))
                            } else {
                                Brush.linearGradient(listOf(item.seed, item.seed.copy(alpha = 0.55f)))
                            }
                        )
                        .border(
                            width = if (active) 2.dp else 1.dp,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.30f),
                            shape = CircleShape,
                        )
                        .clickable(interactionSource = interaction, indication = null) {
                            haptic()
                            selected = i
                        }
                        .semantics { contentDescription = strings.get(item.labelKey) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = hint,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

package com.blackstack.beatbox.ui.dialogs

import com.blackstack.beatbox.*
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.audio.AudioDspConfig
import com.blackstack.beatbox.audio.EQ_BAND_LABELS
import com.blackstack.beatbox.audio.EQ_MAX_DB
import com.blackstack.beatbox.audio.EQ_MIN_DB
import com.blackstack.beatbox.audio.EQ_PREAMP_MAX_DB
import com.blackstack.beatbox.audio.EQ_PREAMP_MIN_DB
import com.blackstack.beatbox.audio.ReverbEnvironment
import com.blackstack.beatbox.audio.SpatialAudioConfig
import com.blackstack.beatbox.audio.defaultTenBandGainsDb
import com.blackstack.beatbox.playback.OutputDeviceDescriptor
import com.blackstack.beatbox.playback.OutputDeviceKind
import com.blackstack.beatbox.ui.components.EmptyArtKind
import com.blackstack.beatbox.ui.components.EmptyStateArt
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.buttonShadow
import com.blackstack.beatbox.ui.components.cardShadow
import kotlin.math.roundToInt

/** 10-band Audio Studio EQ dialog with Preamp, Bass Boost, Virtualizer, L/R Balance & AutoEQ. */
@Composable
fun EQDialog(
    strings: Strings,
    currentEQPreset: EQPreset,
    visualizerState: VisualizerState,
    customLowDb: Float = 0f,
    customMidDb: Float = 0f,
    customHighDb: Float = 0f,
    onCustomGainsChange: ((Float, Float, Float) -> Unit)? = null,
    dspConfig: AudioDspConfig? = null,
    onDspConfigChange: ((AudioDspConfig) -> Unit)? = null,
    activeDevice: OutputDeviceDescriptor? = null,
    deviceHasSavedProfile: Boolean = false,
    autoEqEnabled: Boolean = true,
    onAutoEqToggle: ((Boolean) -> Unit)? = null,
    onSaveForDevice: ((AudioDspConfig) -> Unit)? = null,
    spatialConfig: SpatialAudioConfig = SpatialAudioConfig(),
    onSpatialConfigChange: ((SpatialAudioConfig) -> Unit)? = null,
    onPresetSelected: (EQPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var localSpatial by remember(spatialConfig) { mutableStateOf(spatialConfig) }
    var localConfig by remember(dspConfig, currentEQPreset) {
        mutableStateOf(
            (dspConfig ?: AudioDspConfig(preset = currentEQPreset)).sanitized()
        )
    }
    var savedBadge by remember(deviceHasSavedProfile, activeDevice?.key) {
        mutableStateOf(deviceHasSavedProfile)
    }

    fun emitConfig(next: AudioDspConfig) {
        val safe = next.sanitized()
        localConfig = safe
        onDspConfigChange?.invoke(safe)
        onPresetSelected(safe.preset)
    }

    val effectiveBands = localConfig.effectiveTenBandsDb()

    AlertDialog(
        onDismissRequest = { onDismiss() },
        confirmButton = {
            Button(
                { onDismiss() },
                modifier = Modifier.buttonShadow(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(strings.get("ok"), fontWeight = FontWeight.SemiBold)
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmptyStateArt(
                    kind = EmptyArtKind.EQUALIZER,
                    size = 44.dp
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(strings.get("equalizer"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        strings.get("eq_ten_band"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Active Output Device & AutoEQ Card
                if (activeDevice != null && onAutoEqToggle != null) {
                    val deviceIcon = when (activeDevice.kind) {
                        OutputDeviceKind.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                        OutputDeviceKind.USB -> Icons.Rounded.Usb
                        OutputDeviceKind.WIRED -> Icons.Rounded.Headphones
                        OutputDeviceKind.SPEAKER -> Icons.Rounded.Speaker
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = deviceIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = strings.get("eq_device_profile"),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = activeDevice.displayName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (savedBadge) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.get("eq_auto_device_switch"),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = autoEqEnabled,
                                    onCheckedChange = onAutoEqToggle,
                                )
                            }
                            if (onSaveForDevice != null) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveForDevice(localConfig)
                                        savedBadge = true
                                        Toast.makeText(
                                            ctx,
                                            strings.get("eq_device_saved").format(activeDevice.displayName),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Save, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.get("eq_save_for_device"), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Live spectrum visualizer preview
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val waveform = visualizerState.waveform
                        val barCount = if (waveform.isNotEmpty()) minOf(15, waveform.size) else 15
                        for (i in 0 until barCount) {
                            val heightFraction = if (waveform.isNotEmpty() && i < waveform.size) waveform[i].coerceIn(0.1f, 1f) else 0.18f
                            Box(
                                Modifier
                                    .width(4.dp)
                                    .fillMaxHeight(heightFraction)
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                    }
                }

                // Horizontal Preset Chips (all 11 presets)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EQPreset.entries.forEach { p ->
                        val isSelected = localConfig.preset == p
                        val presetIcon = when (p) {
                            EQPreset.NONE -> Icons.Rounded.MusicNote
                            EQPreset.BASS_BOOST -> Icons.Rounded.GraphicEq
                            EQPreset.VOCAL -> Icons.Rounded.Mic
                            EQPreset.TREBLE -> Icons.AutoMirrored.Rounded.TrendingUp
                            EQPreset.LOUDNESS -> Icons.AutoMirrored.Rounded.VolumeUp
                            EQPreset.ELECTRONIC -> Icons.Rounded.SurroundSound
                            EQPreset.ROCK -> Icons.Rounded.GraphicEq
                            EQPreset.ACOUSTIC -> Icons.Rounded.MusicNote
                            EQPreset.CAR -> Icons.Rounded.DirectionsCar
                            EQPreset.HEADPHONES -> Icons.Rounded.Headphones
                            EQPreset.CUSTOM -> Icons.Rounded.Tune
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val nextBands = if (p == EQPreset.CUSTOM) {
                                    localConfig.bandsDb
                                } else {
                                    p.defaultTenBandGainsDb().toList()
                                }
                                emitConfig(localConfig.copy(preset = p, bandsDb = nextBands))
                            },
                            leadingIcon = { Icon(presetIcon, null, Modifier.size(16.dp)) },
                            label = { Text(strings.getEQPresetLabel(p), fontSize = 12.sp, maxLines = 1) },
                        )
                    }
                }

                // 10-Band Vertical Graphic Equalizer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.get("eq_ten_band"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(
                                onClick = {
                                    emitConfig(
                                        localConfig.copy(
                                            preset = EQPreset.CUSTOM,
                                            bandsDb = List(EQ_BAND_LABELS.size) { 0f },
                                        )
                                    )
                                },
                            ) {
                                Text(strings.get("eq_reset_flat"), fontSize = 11.sp)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(144.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (i in EQ_BAND_LABELS.indices) {
                                val db = effectiveBands.getOrElse(i) { 0f }
                                VerticalEqBandBar(
                                    label = EQ_BAND_LABELS[i],
                                    valueDb = db,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onChange = { newDb ->
                                        val mutable = effectiveBands.toMutableList()
                                        mutable[i] = newDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
                                        emitConfig(
                                            localConfig.copy(
                                                preset = EQPreset.CUSTOM,
                                                bandsDb = mutable,
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        }
                    }
                }

                // Preamp, Bass Boost, 3D Virtualizer & L/R Balance
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DspSliderRow(
                            label = strings.get("eq_preamp"),
                            valueText = "${if (localConfig.preampDb > 0f) "+" else ""}${"%.1f".format(localConfig.preampDb)} dB",
                            value = localConfig.preampDb,
                            range = EQ_PREAMP_MIN_DB..EQ_PREAMP_MAX_DB,
                            onValueChange = { emitConfig(localConfig.copy(preampDb = it)) },
                        )
                        DspSliderRow(
                            label = strings.get("eq_bass_strength"),
                            valueText = "${localConfig.bassBoostStrength / 10}%",
                            value = localConfig.bassBoostStrength.toFloat(),
                            range = 0f..1000f,
                            onValueChange = { emitConfig(localConfig.copy(bassBoostStrength = it.roundToInt())) },
                        )
                        DspSliderRow(
                            label = strings.get("eq_virtualizer"),
                            valueText = "${localConfig.virtualizerStrength / 10}%",
                            value = localConfig.virtualizerStrength.toFloat(),
                            range = 0f..1000f,
                            onValueChange = { emitConfig(localConfig.copy(virtualizerStrength = it.roundToInt())) },
                        )
                        val balLabel = when {
                            localConfig.channelBalance < -0.05f -> "${strings.get("eq_balance_left")} ${(-localConfig.channelBalance * 100).roundToInt()}%"
                            localConfig.channelBalance > 0.05f -> "${strings.get("eq_balance_right")} ${(localConfig.channelBalance * 100).roundToInt()}%"
                            else -> strings.get("eq_balance_center")
                        }
                        DspSliderRow(
                            label = strings.get("eq_balance"),
                            valueText = balLabel,
                            value = localConfig.channelBalance,
                            range = -1f..1f,
                            onValueChange = {
                                val snapped = if (kotlin.math.abs(it) < 0.06f) 0f else it
                                emitConfig(localConfig.copy(channelBalance = snapped))
                            },
                        )
                    }
                }

                // Spatial Audio / Concert Reverb / Night DRC / Mono
                if (onSpatialConfigChange != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.get("spatial_audio_title"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ReverbEnvironment.entries.forEach { env ->
                                    val key = when (env) {
                                        ReverbEnvironment.NONE -> "reverb_none"
                                        ReverbEnvironment.SMALL_ROOM -> "reverb_small_room"
                                        ReverbEnvironment.STUDIO -> "reverb_studio"
                                        ReverbEnvironment.CONCERT_HALL -> "reverb_concert_hall"
                                        ReverbEnvironment.LARGE_ARENA -> "reverb_arena"
                                    }
                                    FilterChip(
                                        selected = localSpatial.reverb == env,
                                        onClick = {
                                            val updated = localSpatial.copy(reverb = env)
                                            localSpatial = updated
                                            onSpatialConfigChange(updated)
                                        },
                                        label = { Text(strings.get(key), fontSize = 11.5.sp, maxLines = 1) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(strings.get("night_mode_drc"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        strings.get("night_mode_drc_desc"),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = localSpatial.nightModeDrc,
                                    onCheckedChange = { enabled ->
                                        val updated = localSpatial.copy(nightModeDrc = enabled)
                                        localSpatial = updated
                                        onSpatialConfigChange(updated)
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(strings.get("mono_audio"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        strings.get("mono_audio_desc"),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = localSpatial.monoAudio,
                                    onCheckedChange = { enabled ->
                                        val updated = localSpatial.copy(monoAudio = enabled)
                                        localSpatial = updated
                                        onSpatialConfigChange(updated)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun VerticalEqBandBar(
    label: String,
    valueDb: Float,
    accentColor: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val zeroColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "${valueDb.roundToInt()}",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (kotlin.math.abs(valueDb) >= 0.5f) accentColor else textColor,
            maxLines = 1,
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val db = EQ_MIN_DB + frac * (EQ_MAX_DB - EQ_MIN_DB)
                        onChange((db * 2f).roundToInt() / 2f)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val db = EQ_MIN_DB + frac * (EQ_MAX_DB - EQ_MIN_DB)
                        onChange((db * 2f).roundToInt() / 2f)
                    }
                }
        ) {
            val trackW = 5.dp.toPx()
            val x = (size.width - trackW) / 2f
            val midY = size.height / 2f
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(x, 0f),
                size = Size(trackW, size.height),
                cornerRadius = CornerRadius(trackW / 2f),
            )
            // Zero-dB center notch
            drawLine(
                color = zeroColor,
                start = Offset(x - 3.dp.toPx(), midY),
                end = Offset(x + trackW + 3.dp.toPx(), midY),
                strokeWidth = 1.dp.toPx(),
            )
            val norm = ((valueDb - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
            val knobY = size.height * (1f - norm)
            val fillTop = minOf(midY, knobY)
            val fillH = kotlin.math.abs(knobY - midY).coerceAtLeast(1f)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(x, fillTop),
                size = Size(trackW, fillH),
                cornerRadius = CornerRadius(trackW / 2f),
            )
            drawCircle(
                color = accentColor,
                radius = 5.5.dp.toPx(),
                center = Offset(size.width / 2f, knobY),
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = Offset(size.width / 2f, knobY),
            )
        }
        Text(
            text = label,
            fontSize = 8.5.sp,
            color = textColor,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DspSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = valueText,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}

/** Uyku zamanlayıcısı. */
@Composable
fun SleepTimerDialog(
    strings: Strings,
    onStart: (Int) -> Unit,
    onStartAfterSong: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    var m by remember { mutableIntStateOf(15) }
    AlertDialog(
        onDismissRequest = { onDismiss() },
        confirmButton = {
            Button(
                onClick = { 
                    onStart(m)
                    onDismiss() 
                },
                modifier = Modifier
                    .buttonShadow()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                        ),
                        RoundedCornerShape(12.dp)
                    ),
                colors = ButtonDefaults.buttonColors(Color.Transparent)
            ) {
                Icon(Icons.Rounded.Nightlight, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.get("start"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { 
            TextButton(
                onClick = { onDismiss() },
                modifier = Modifier.buttonShadow()
            ) { 
                Text(strings.get("cancel")) 
            } 
        },
        title = { 
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmptyStateArt(
                    kind = EmptyArtKind.SLEEP,
                    size = 48.dp
                )
                Spacer(Modifier.width(6.dp))
                Text(strings.get("sleep_timer"), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Beautiful time display with seconds
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(locale, "%02d:00", m),
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.get("minutes")}",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // Slider with custom styling
                Column {
                    Slider(
                        value = m.toFloat(),
                        onValueChange = { m = it.toInt() },
                        valueRange = 5f..120f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.get("sleep_5_min"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                        Text(strings.get("sleep_120_min"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                    }
                }

                if (onStartAfterSong != null) {
                    OutlinedButton(
                        onClick = {
                            onStartAfterSong()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.get("sleep_after_song"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    )
}

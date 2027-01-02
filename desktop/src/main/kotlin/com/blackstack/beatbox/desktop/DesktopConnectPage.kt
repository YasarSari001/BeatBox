package com.blackstack.beatbox.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.listentogether.ListenTogetherCrypto

private val DESKTOP_REACTION_EMOJIS = listOf("🔥", "❤️", "🎧", "👏", "✨")

/**
 * Birleşik Telefon Bağlantısı sayfası:
 * 1. Birlikte Dinle (dünya çapında uçtan uca şifreli MQTT-over-WSS senkron dinleme)
 * 2. Yerel Wi-Fi Uzaktan Kumanda & Yedek Eşitleme (DesktopConnectServer)
 */
@Composable
fun ConnectPage(
    strings: Strings,
    ltState: DesktopListenTogetherUiState,
    defaultDisplayName: String,
    currentTrack: Track?,
    isPlaying: Boolean,
    positionMs: Long,
    audioTracks: List<Track>,
    onPlayLocal: (Track, Long, Boolean) -> Unit,
    onPauseLocal: () -> Unit,
    onControlLocal: (Boolean, Long, Boolean) -> Unit,
    getLocalPositionMs: () -> Long,
    connectEnabled: Boolean,
    connectAddress: String,
    connectAllAddresses: List<String>,
    connectPort: Int,
    connectPin: String,
    connectClientAddress: String?,
    connectError: String?,
    onConnectEnabledChange: (Boolean) -> Unit,
    onConnectPinRegenerate: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val emerald = Color(0xFF00E676)
    val cobalt = Color(0xFF448AFF)

    var nameInput by remember {
        mutableStateOf(DesktopListenTogetherManager.savedDisplayName().ifBlank { defaultDisplayName })
    }
    var joinCodeInput by remember { mutableStateOf("") }
    var hostPinInput by remember { mutableStateOf("") }
    var joinPinInput by remember { mutableStateOf("") }
    var serverInput by remember { mutableStateOf(DesktopListenTogetherManager.savedCustomServer()) }
    var showAdvanced by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 1. Worldwide Listen Together Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
            border = BorderStroke(
                1.dp,
                if (ltState.isActive) primary.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Podcasts, contentDescription = null, tint = primary, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.get("listen_together_title"),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.dt("connect_worldwide_badge"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                        )
                        Text(
                            text = strings.get("listen_together_desc"),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ltState.errorKey?.let { key ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.get(key),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { DesktopListenTogetherManager.clearError() },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (ltState.isActive) {
                    DesktopActiveRoomContent(
                        state = ltState,
                        strings = strings,
                        onNotify = onNotify,
                    )
                } else {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(24) },
                        label = { Text(strings.get("listen_together_display_name")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Host card
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = primary.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.32f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(strings.get("listen_together_host_title"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    strings.get("listen_together_host_desc"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = hostPinInput,
                                    onValueChange = { hostPinInput = it.filter(Char::isDigit).take(6) },
                                    label = { Text(strings.get("listen_together_pin_optional")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        if (serverInput.isNotBlank() && !ListenTogetherCrypto.isAllowedRelayUrl(serverInput)) {
                                            onNotify(strings.get("listen_together_invalid_server"))
                                            return@Button
                                        }
                                        DesktopListenTogetherManager.createRoom(
                                            displayName = nameInput,
                                            pin = hostPinInput,
                                            customServerUrl = serverInput.takeIf(String::isNotBlank),
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            positionMs = positionMs,
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                ) {
                                    Icon(Icons.Rounded.Podcasts, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.get("listen_together_start_broadcast"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Join card
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(strings.get("listen_together_join_title"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    strings.get("listen_together_join_desc"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = joinCodeInput,
                                        onValueChange = { joinCodeInput = ListenTogetherCrypto.normalizeRoomCode(it) },
                                        label = { Text(strings.get("listen_together_room_code")) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.25f),
                                    )
                                    OutlinedTextField(
                                        value = joinPinInput,
                                        onValueChange = { joinPinInput = it.filter(Char::isDigit).take(6) },
                                        label = { Text("PIN") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(0.9f),
                                    )
                                }
                                OutlinedButton(
                                    enabled = ListenTogetherCrypto.isValidRoomCode(joinCodeInput),
                                    onClick = {
                                        if (serverInput.isNotBlank() && !ListenTogetherCrypto.isAllowedRelayUrl(serverInput)) {
                                            onNotify(strings.get("listen_together_invalid_server"))
                                            return@OutlinedButton
                                        }
                                        DesktopListenTogetherManager.joinRoom(
                                            roomCodeInput = joinCodeInput,
                                            pin = joinPinInput,
                                            displayName = nameInput,
                                            customServerUrl = serverInput.takeIf(String::isNotBlank),
                                            localTracksProvider = { audioTracks },
                                            onPlayLocal = onPlayLocal,
                                            onPauseLocal = onPauseLocal,
                                            onControlLocal = onControlLocal,
                                            getLocalPositionMs = getLocalPositionMs,
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                ) {
                                    Text(strings.get("listen_together_join_room"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Collapsible advanced relay URL
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.get("listen_together_server_advanced"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedVisibility(showAdvanced) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.get("listen_together_server_default"),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = serverInput,
                                onValueChange = { serverInput = it },
                                placeholder = { Text(strings.get("listen_together_server_custom_hint")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // 2. Local Wi-Fi Remote Control & Backup Sync Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
            border = BorderStroke(
                1.dp,
                if (connectEnabled && connectClientAddress != null) emerald.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cobalt.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = cobalt, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.get("connect_title"),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.dt("connect_lan_badge"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cobalt,
                        )
                        Text(
                            text = strings.get("connect_desc"),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = connectEnabled, onCheckedChange = onConnectEnabledChange)
                }

                connectError?.takeIf { it.isNotBlank() }?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.dt("connect_start_failed").replace("%s", err),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                if (connectEnabled) {
                    val isPhoneLinked = !connectClientAddress.isNullOrBlank()
                    val statusColor = if (isPhoneLinked) emerald else Color(0xFFFFB300)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusColor.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        Text(
                            text = if (isPhoneLinked) {
                                strings.dt("connect_phone_connected").replace("%s", connectClientAddress.orEmpty())
                            } else {
                                strings.dt("connect_waiting_phone")
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val endpoint = "$connectAddress:$connectPort"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1.25f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Devices, contentDescription = null, tint = cobalt, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = strings.get("connect_address"),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = endpoint,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                IconButton(onClick = {
                                    if (DesktopShare.copyToClipboard(endpoint)) {
                                        onNotify(strings.dt("connect_copied"))
                                    }
                                }) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = strings.dt("connect_copy_address"),
                                        tint = cobalt,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = strings.get("connect_pin"),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = connectPin,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 3.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                IconButton(onClick = {
                                    if (DesktopShare.copyToClipboard(connectPin)) {
                                        onNotify(strings.dt("connect_copied"))
                                    }
                                }) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = strings.dt("connect_copy_pin"),
                                        tint = Color(0xFF00E5FF),
                                    )
                                }
                                IconButton(onClick = onConnectPinRegenerate) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = strings.get("refresh"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    val secondary = connectAllAddresses.filter { it != connectAddress }
                    if (secondary.isNotEmpty()) {
                        Text(
                            text = strings.dt("connect_other_ips").replace("%s", secondary.joinToString(", ")),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = strings.dt("connect_pairing_hint"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopActiveRoomContent(
    state: DesktopListenTogetherUiState,
    strings: Strings,
    onNotify: (String) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val isHost = state.role == DesktopListenRole.HOST
    val pulse = rememberInfiniteTransition(label = "desktop_lt_live_pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "desktop_lt_pulse_alpha",
    )

    // Room status + code
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.connectionState == DesktopListenConnectionState.CONNECTED) {
                                Color(0xFF00E676).copy(alpha = pulse.value)
                            } else {
                                Color(0xFFFFB300)
                            },
                        ),
                )
                Text(
                    text = when (state.connectionState) {
                        DesktopListenConnectionState.CONNECTED -> strings.get("listen_together_live")
                        DesktopListenConnectionState.CONNECTING -> strings.get("listen_together_connecting")
                        DesktopListenConnectionState.RECONNECTING -> strings.get("listen_together_reconnecting")
                        else -> strings.get("listen_together_error")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (state.connectionState == DesktopListenConnectionState.CONNECTED) Color(0xFF00E676) else primary,
                )
                if (state.connectionState == DesktopListenConnectionState.CONNECTED) {
                    Text(
                        text = strings.get("listen_together_connected"),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (state.rttMs > 0L) {
                    Text(
                        text = "${state.rttMs} ms",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.roomCode,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 5.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    if (DesktopShare.copyToClipboard(state.roomCode)) {
                        onNotify(strings.get("listen_together_code_copied"))
                    }
                }) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = strings.get("listen_together_copy_code"),
                        tint = primary,
                    )
                }
                IconButton(onClick = {
                    val invite = strings.get("listen_together_invite_text").replace("%s", state.roomCode)
                    if (DesktopShare.copyToClipboard(invite)) {
                        onNotify(strings.dt("connect_copied"))
                    }
                }) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = strings.get("listen_together_share_invite"),
                        tint = primary,
                    )
                }
            }
        }
    }

    // Current track sync card
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val track = state.currentTrack
            if (track == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(strings.get("listen_together_waiting_host"), fontSize = 13.sp)
                }
            } else {
                Text(
                    text = if (isHost) {
                        strings.get("listen_together_broadcasting_song")
                    } else if (state.playbackMode == DesktopListenerMode.LOCAL_MATCH) {
                        strings.get("listen_together_local_match")
                    } else {
                        strings.get("listen_together_streaming_audio")
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary,
                )
                Text(track.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (track.artist.isNotBlank()) {
                    Text(
                        track.artist,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!isHost && state.playbackMode == DesktopListenerMode.LIVE_STREAM && state.bufferProgress < 0.99f) {
                    val pct = (state.bufferProgress * 100f).toInt().coerceIn(0, 100)
                    LinearProgressIndicator(
                        progress = { state.bufferProgress },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    )
                    Text(
                        strings.get("listen_together_buffering").replace("%d", pct.toString()),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!isHost && state.playbackMode == DesktopListenerMode.LIVE_STREAM) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Slider(
                            value = state.streamVolume,
                            onValueChange = { DesktopListenTogetherManager.setStreamVolume(it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    // Reactions
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DESKTOP_REACTION_EMOJIS.forEach { emoji ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { DesktopListenTogetherManager.sendReaction(emoji) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(emoji, fontSize = 20.sp)
                }
            }
        }
        state.lastReaction?.let { r ->
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${r.displayName}: ${r.emoji}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
            )
        }
    }

    // Participants
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                strings.get("listen_together_participants").replace("%d", state.participants.size.toString()),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.participants.forEach { p ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = p.displayName,
                        fontSize = 13.5.sp,
                        fontWeight = if (p.isHost) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (p.isHost) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(primary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = primary, modifier = Modifier.size(12.dp))
                            Text(
                                strings.get("listen_together_host_badge"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primary,
                            )
                        }
                    } else if (isHost) {
                        TextButton(onClick = { DesktopListenTogetherManager.kickParticipant(p.userId) }) {
                            Text(
                                strings.get("listen_together_kick"),
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }

    Button(
        onClick = { DesktopListenTogetherManager.leaveOrClose() },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(46.dp),
    ) {
        Text(
            strings.get(if (isHost) "listen_together_stop_broadcast" else "listen_together_leave_room"),
            fontWeight = FontWeight.Bold,
        )
    }
}

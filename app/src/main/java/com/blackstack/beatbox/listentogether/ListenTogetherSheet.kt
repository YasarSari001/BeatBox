package com.blackstack.beatbox.listentogether

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings

private val REACTION_EMOJIS = listOf("🔥", "❤️", "🎧", "👏", "✨")

/**
 * Worldwide end-to-end encrypted Listen Together sheet.
 * Works across mobile data & Wi-Fi anywhere in the world.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenTogetherSheet(
    strings: Strings,
    currentAudio: AudioFile?,
    isPlaying: Boolean,
    positionMs: Long,
    defaultDisplayName: String,
    allAudioList: List<AudioFile>,
    onPlayLocal: (AudioFile, Long, Boolean) -> Unit,
    onPauseLocal: () -> Unit,
    onControlLocal: (Boolean, Long, Boolean) -> Unit,
    getLocalPositionMs: () -> Long,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val state by ListenTogetherManager.uiState.collectAsState()
    val primary = MaterialTheme.colorScheme.primary

    var nameInput by remember {
        mutableStateOf(ListenTogetherManager.savedDisplayName(ctx).ifBlank { defaultDisplayName })
    }
    var joinCodeInput by remember { mutableStateOf("") }
    var hostPinInput by remember { mutableStateOf("") }
    var joinPinInput by remember { mutableStateOf("") }
    var serverInput by remember { mutableStateOf(ListenTogetherManager.savedCustomServer(ctx)) }
    var showAdvanced by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Podcasts, null, tint = primary, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(strings.get("listen_together_title"), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        strings.get("listen_together_desc"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.errorKey?.let { key ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.get(key),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { ListenTogetherManager.clearError() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (state.isActive) {
                ActiveRoomView(state = state, strings = strings, ctx = ctx)
            } else {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(24) },
                    label = { Text(strings.get("listen_together_display_name")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Host Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                if (serverInput.isNotBlank() && !ListenTogetherCrypto.isAllowedRelayUrl(serverInput)) {
                                    Toast.makeText(ctx, strings.get("listen_together_invalid_server"), Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                ListenTogetherManager.createRoom(
                                    context = ctx,
                                    displayName = nameInput,
                                    pin = hostPinInput,
                                    customServerUrl = serverInput.takeIf(String::isNotBlank),
                                    currentAudio = currentAudio,
                                    isPlaying = isPlaying,
                                    positionMs = positionMs,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Podcasts, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.get("listen_together_start_broadcast"), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Join Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.2f),
                            )
                            OutlinedTextField(
                                value = joinPinInput,
                                onValueChange = { joinPinInput = it.filter(Char::isDigit).take(6) },
                                label = { Text("PIN") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedButton(
                            enabled = ListenTogetherCrypto.isValidRoomCode(joinCodeInput),
                            onClick = {
                                if (serverInput.isNotBlank() && !ListenTogetherCrypto.isAllowedRelayUrl(serverInput)) {
                                    Toast.makeText(ctx, strings.get("listen_together_invalid_server"), Toast.LENGTH_SHORT).show()
                                    return@OutlinedButton
                                }
                                ListenTogetherManager.joinRoom(
                                    context = ctx,
                                    roomCodeInput = joinCodeInput,
                                    pin = joinPinInput,
                                    displayName = nameInput,
                                    customServerUrl = serverInput.takeIf(String::isNotBlank),
                                    localLibraryProvider = { allAudioList },
                                    onPlayLocal = onPlayLocal,
                                    onPauseLocal = onPauseLocal,
                                    onControlLocal = onControlLocal,
                                    getLocalPositionMs = getLocalPositionMs,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(strings.get("listen_together_join_room"), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Collapsible Advanced Relay URL
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAdvanced = !showAdvanced }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        strings.get("listen_together_server_advanced"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AnimatedVisibility(showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            strings.get("listen_together_server_default"),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = serverInput,
                            onValueChange = { serverInput = it },
                            placeholder = { Text(strings.get("listen_together_server_custom_hint")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveRoomView(
    state: ListenTogetherUiState,
    strings: Strings,
    ctx: Context,
) {
    val primary = MaterialTheme.colorScheme.primary
    val isHost = state.role == ListenTogetherRole.HOST
    val pulse = rememberInfiniteTransition(label = "lt_live_pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "lt_pulse_alpha",
    )

    // Status + Room Code Header
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.connectionState == ListenConnectionState.CONNECTED) {
                                Color(0xFF00E676).copy(alpha = pulse.value)
                            } else {
                                Color(0xFFFFB300)
                            },
                        ),
                )
                Text(
                    text = when (state.connectionState) {
                        ListenConnectionState.CONNECTED -> strings.get("listen_together_live")
                        ListenConnectionState.CONNECTING -> strings.get("listen_together_connecting")
                        ListenConnectionState.RECONNECTING -> strings.get("listen_together_reconnecting")
                        else -> strings.get("listen_together_error")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (state.connectionState == ListenConnectionState.CONNECTED) Color(0xFF00E676) else primary,
                )
                if (state.connectionState == ListenConnectionState.CONNECTED) {
                    Text(
                        text = strings.get("listen_together_connected"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (state.rttMs > 0L) {
                    Text(
                        text = "${state.rttMs} ms",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.roomCode,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Neuro Room", state.roomCode))
                    Toast.makeText(ctx, strings.get("listen_together_code_copied"), Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.get("listen_together_copy_code"), tint = primary)
                }
                IconButton(onClick = {
                    val shareText = strings.get("listen_together_invite_text").replace("%s", state.roomCode)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    ctx.startActivity(Intent.createChooser(intent, strings.get("listen_together_share_invite")))
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = strings.get("listen_together_share_invite"), tint = primary)
                }
            }
        }
    }

    // Now Playing Sync Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    } else if (state.playbackMode == ListenerPlaybackMode.LOCAL_MATCH) {
                        strings.get("listen_together_local_match")
                    } else {
                        strings.get("listen_together_streaming_audio")
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary,
                )
                Text(track.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    track.artist,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!isHost && state.playbackMode == ListenerPlaybackMode.LIVE_STREAM && state.bufferProgress < 0.99f) {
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
                if (!isHost && state.playbackMode == ListenerPlaybackMode.LIVE_STREAM) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Slider(
                            value = state.streamVolume,
                            onValueChange = { ListenTogetherManager.setStreamVolume(it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    // Quick Emoji Reactions
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        REACTION_EMOJIS.forEach { emoji ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable { ListenTogetherManager.sendReaction(emoji) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(emoji, fontSize = 20.sp)
                }
            }
        }
    }
    state.lastReaction?.let { r ->
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = "${r.displayName}: ${r.emoji}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
            )
        }
    }

    // Participants List
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Group, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = p.displayName,
                        fontSize = 14.sp,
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
                            Icon(Icons.Rounded.Star, null, tint = primary, modifier = Modifier.size(12.dp))
                            Text(strings.get("listen_together_host_badge"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primary)
                        }
                    } else if (isHost) {
                        TextButton(onClick = { ListenTogetherManager.kickParticipant(p.userId) }) {
                            Text(strings.get("listen_together_kick"), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    Button(
        onClick = { ListenTogetherManager.leaveOrClose() },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Text(
            strings.get(if (isHost) "listen_together_stop_broadcast" else "listen_together_leave_room"),
            fontWeight = FontWeight.Bold,
        )
    }
}

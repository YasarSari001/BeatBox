package com.blackstack.beatbox.connect

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.library.BackupManager
import com.blackstack.beatbox.ui.components.formatTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Yerel Wi-Fi üzerinden BeatBox Masaüstü uzaktan kumanda alt sayfası. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectSheet(
    strings: Strings,
    prefs: SharedPreferences,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var hostInput by remember { mutableStateOf(prefs.getString("connect_host", "").orEmpty()) }
    var portInput by remember {
        mutableStateOf(prefs.getInt("connect_port", ConnectProtocol.DEFAULT_HTTP_PORT).toString())
    }
    var pinInput by remember { mutableStateOf(prefs.getString("connect_pin", "").orEmpty()) }
    var discovered by remember { mutableStateOf<List<DiscoveredHost>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var remoteState by remember { mutableStateOf<ConnectState?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var scrubVolume by remember { mutableFloatStateOf(0.8f) }

    val activePort = portInput.trim().toIntOrNull() ?: ConnectProtocol.DEFAULT_HTTP_PORT

    LaunchedEffect(connected, hostInput, activePort, pinInput) {
        if (!connected) return@LaunchedEffect
        while (true) {
            val state = ConnectClient.fetchState(hostInput.trim(), activePort, pinInput.trim())
            if (state != null) {
                remoteState = state
                scrubVolume = state.volume
            } else {
                connected = false
                message = strings.get("connect_error")
                break
            }
            delay(1_000)
        }
    }

    fun send(command: ConnectCommand) {
        scope.launch {
            val updated = ConnectClient.sendCommand(hostInput.trim(), activePort, pinInput.trim(), command)
            if (updated != null) {
                remoteState = updated
                scrubVolume = updated.volume
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Computer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(strings.get("connect_title"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        strings.get("connect_desc"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                    )
                }
            }

            if (connected && remoteState != null) {
                val state = remoteState!!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = state.hostName.ifBlank { hostInput },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = state.title.ifBlank { strings.get("connect_no_track") },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.artist.isNotBlank()) {
                            Text(
                                text = state.artist,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.durationSec > 0.0) {
                            Slider(
                                value = state.positionSec.toFloat().coerceIn(0f, state.durationSec.toFloat()),
                                onValueChange = { target ->
                                    remoteState = state.copy(positionSec = target.toDouble())
                                },
                                onValueChangeFinished = {
                                    send(ConnectCommand(ConnectAction.SEEK, remoteState?.positionSec ?: 0.0))
                                },
                                valueRange = 0f..state.durationSec.toFloat(),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatTime((state.positionSec * 1000).toLong()), fontSize = 11.sp)
                                Text(formatTime((state.durationSec * 1000).toLong()), fontSize = 11.sp)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { send(ConnectCommand(ConnectAction.PREV)) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = strings.get("previous"))
                            }
                            Spacer(Modifier.width(12.dp))
                            IconButton(
                                onClick = { send(ConnectCommand(ConnectAction.TOGGLE)) },
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            ) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = strings.get(if (state.isPlaying) "pause" else "play"),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            IconButton(onClick = { send(ConnectCommand(ConnectAction.NEXT)) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = strings.get("next"))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Slider(
                                value = scrubVolume,
                                onValueChange = { scrubVolume = it },
                                onValueChangeFinished = {
                                    send(ConnectCommand(ConnectAction.VOLUME, scrubVolume.toDouble()))
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = BackupManager.export(prefs)
                                val ok = ConnectClient.pushBackup(hostInput.trim(), activePort, pinInput.trim(), json)
                                message = strings.get(if (ok) "connect_sync_done" else "backup_failed")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.get("connect_sync_push"), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = ConnectClient.pullBackup(hostInput.trim(), activePort, pinInput.trim())
                                val ok = json != null && BackupManager.restore(prefs, json)
                                message = strings.get(if (ok) "connect_sync_done" else "backup_failed")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.get("connect_sync_pull"), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                }
                message?.let { text ->
                    Text(text, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }
                TextButton(
                    onClick = {
                        connected = false
                        remoteState = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(strings.get("connect_disconnect"))
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scanning = true
                        message = null
                        scope.launch {
                            val hosts = ConnectClient.discoverHosts()
                            discovered = hosts
                            scanning = false
                            if (hosts.isEmpty()) {
                                message = strings.get("connect_not_found")
                            } else if (hostInput.isBlank()) {
                                hostInput = hosts.first().address
                                portInput = hosts.first().port.toString()
                            }
                        }
                    },
                    enabled = !scanning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (scanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.get("connect_scanning"))
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.get("connect_scan"))
                    }
                }

                discovered.forEach { host ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                hostInput = host.address
                                portInput = host.port.toString()
                            },
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Computer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("${host.name} (${host.address}:${host.port})", fontSize = 13.sp)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text(strings.get("connect_address")) },
                        singleLine = true,
                        modifier = Modifier.weight(1.7f),
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { portInput = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                    label = { Text(strings.get("connect_pin")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                message?.let { text ->
                    Text(text, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }

                Button(
                    enabled = !connecting && hostInput.isNotBlank() && pinInput.length == 6,
                    onClick = {
                        val cleanHost = hostInput.trim()
                        if (!ConnectProtocol.isPrivateLanHost(cleanHost)) {
                            message = strings.get("connect_invalid_host")
                            return@Button
                        }
                        connecting = true
                        message = null
                        scope.launch {
                            val state = ConnectClient.fetchState(cleanHost, activePort, pinInput.trim())
                            connecting = false
                            if (state != null) {
                                prefs.edit {
                                    putString("connect_host", cleanHost)
                                    putInt("connect_port", activePort)
                                    putString("connect_pin", pinInput.trim())
                                }
                                remoteState = state
                                scrubVolume = state.volume
                                connected = true
                            } else {
                                message = strings.get("connect_error")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (connecting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(strings.get("connect_connect"), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

package com.blackstack.beatbox.connect

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.blackstack.beatbox.AudioFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/** Yerel Wi-Fi üzerinde keşfedilen BeatBox Masaüstü ana bilgisayarı. */
data class DiscoveredHost(
    val address: String,
    val port: Int,
    val name: String,
)

/**
 * BeatBox Connect Android istemcisi.
 *
 * Yalnızca RFC1918 yerel ağ adreslerine ([ConnectProtocol.isPrivateLanHost])
 * bağlanır; PIN başlığının genel internete sızmasını ve Android'in global
 * cleartext kısıtlamalarını gevşetme ihtiyacını ortadan kaldırır.
 */
object ConnectClient {

    private const val CONNECT_TIMEOUT_MS = 2_000
    private const val READ_TIMEOUT_MS = 2_500
    private const val MAX_RESPONSE_BYTES = 16_384
    private const val MAX_BACKUP_BYTES = 512 * 1024

    suspend fun discoverHosts(timeoutMs: Int = 1_800): List<DiscoveredHost> =
        withContext(Dispatchers.IO) {
            val found = linkedMapOf<String, DiscoveredHost>()
            runCatching {
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.soTimeout = 450
                    val payload = ConnectProtocol.DISCOVER_REQUEST.toByteArray(Charsets.UTF_8)
                    val broadcastAddr = InetAddress.getByName("255.255.255.255")
                    socket.send(DatagramPacket(payload, payload.size, broadcastAddr, ConnectProtocol.DISCOVERY_PORT))

                    val deadline = System.currentTimeMillis() + timeoutMs
                    val buffer = ByteArray(256)
                    while (System.currentTimeMillis() < deadline) {
                        try {
                            val packet = DatagramPacket(buffer, buffer.size)
                            socket.receive(packet)
                            val ip = packet.address.hostAddress.orEmpty()
                            if (!ConnectProtocol.isPrivateLanHost(ip)) continue
                            val text = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                            if (!text.startsWith(ConnectProtocol.DISCOVER_RESPONSE_PREFIX)) continue
                            val rest = text.removePrefix(ConnectProtocol.DISCOVER_RESPONSE_PREFIX)
                            val port = rest.substringBefore(':').toIntOrNull() ?: continue
                            val name = rest.substringAfter(':', "Neuro-PC").ifBlank { "Neuro-PC" }
                            found["$ip:$port"] = DiscoveredHost(ip, port, name)
                        } catch (_: Exception) {
                        }
                    }
                }
            }
            found.values.toList()
        }

    suspend fun fetchState(host: String, port: Int, pin: String): ConnectState? =
        withContext(Dispatchers.IO) {
            val body = sendRequest(host, port, "GET", "/state", pin, null) ?: return@withContext null
            ConnectProtocol.decodeState(body)
        }

    suspend fun sendCommand(
        host: String,
        port: Int,
        pin: String,
        command: ConnectCommand,
    ): ConnectState? = withContext(Dispatchers.IO) {
        val json = ConnectProtocol.encodeCommand(command)
        val body = sendRequest(host, port, "POST", "/command", pin, json) ?: return@withContext null
        ConnectProtocol.decodeState(body)
    }

    suspend fun pullBackup(host: String, port: Int, pin: String): String? =
        withContext(Dispatchers.IO) {
            sendRequest(host, port, "GET", "/backup", pin, null, maxBytes = MAX_BACKUP_BYTES)
        }

    suspend fun pushBackup(host: String, port: Int, pin: String, backupJson: String): Boolean =
        withContext(Dispatchers.IO) {
            sendRequest(host, port, "POST", "/backup", pin, backupJson, maxBytes = MAX_RESPONSE_BYTES) != null
        }

    suspend fun fetchTracks(host: String, port: Int, pin: String): List<ConnectTrackItem> =
        withContext(Dispatchers.IO) {
            val body = sendRequest(host, port, "GET", "/tracks", pin, null, maxBytes = 512 * 1024)
                ?: return@withContext emptyList()
            ConnectProtocol.decodeTrackList(body)
        }

    suspend fun sendHandoff(host: String, port: Int, pin: String, payload: HandoffPayload): Boolean =
        withContext(Dispatchers.IO) {
            val json = ConnectProtocol.encodeHandoff(payload)
            sendRequest(host, port, "POST", "/handoff", pin, json, maxBytes = MAX_RESPONSE_BYTES) != null
        }

    suspend fun downloadTrackToMusic(
        context: Context,
        host: String,
        port: Int,
        pin: String,
        track: ConnectTrackItem,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!ConnectProtocol.isPrivateLanHost(host) || port !in 1..65535) return@withContext false
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host.trim(), port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = 15_000
                val header = buildString {
                    append("GET /download?index=").append(track.index).append(" HTTP/1.1\r\n")
                    append("Host: ").append(host.trim()).append(':').append(port).append("\r\n")
                    append(ConnectProtocol.PIN_HEADER).append(": ").append(pin.trim()).append("\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(Charsets.UTF_8)
                val out = socket.getOutputStream()
                out.write(header)
                out.flush()

                val input = BufferedInputStream(socket.getInputStream())
                val statusBuf = ByteArrayOutputStream()
                var prev = -1
                var matchState = 0
                while (statusBuf.size() < 8_192) {
                    val b = input.read()
                    if (b < 0) return@use false
                    statusBuf.write(b)
                    matchState = when {
                        matchState == 0 && b == '\r'.code -> 1
                        matchState == 1 && b == '\n'.code -> 2
                        matchState == 2 && b == '\r'.code -> 3
                        matchState == 3 && b == '\n'.code -> 4
                        b == '\r'.code -> 1
                        else -> 0
                    }
                    if (matchState == 4) break
                    prev = b
                }
                val respHeader = statusBuf.toString(Charsets.UTF_8.name())
                val statusLine = respHeader.substringBefore("\r\n")
                if (!statusLine.contains(" 200 ")) return@use false

                val safeName = track.fileName
                    .substringAfterLast('/').substringAfterLast('\\')
                    .replace(Regex("""[\\/:*?"<>|]"""), "_")
                    .ifBlank { "neuro_${track.index}.mp3" }
                val mime = when (safeName.substringAfterLast('.', "").lowercase()) {
                    "wav" -> "audio/wav"
                    "ogg" -> "audio/ogg"
                    "flac" -> "audio/flac"
                    "m4a" -> "audio/mp4"
                    else -> "audio/mpeg"
                }
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Audio.Media.TITLE, track.title.ifBlank { safeName.substringBeforeLast('.') })
                    put(MediaStore.Audio.Media.ARTIST, track.artist)
                    put(MediaStore.Audio.Media.MIME_TYPE, mime)
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/NeuroTransfers")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                }
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(collection, values) ?: return@use false
                val ok = runCatching {
                    resolver.openOutputStream(uri)?.use { mediaOut ->
                        input.copyTo(mediaOut, bufferSize = 32_768)
                    } != null
                }.getOrDefault(false)
                if (ok && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                ok
            }
        }.getOrDefault(false)
    }

    suspend fun uploadSongToDesktop(
        context: Context,
        host: String,
        port: Int,
        pin: String,
        audio: AudioFile,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!ConnectProtocol.isPrivateLanHost(host) || port !in 1..65535) return@withContext false
        runCatching {
            val resolver = context.contentResolver
            val fileSize = resolver.openAssetFileDescriptor(audio.uri, "r")?.use { it.length } ?: -1L
            if (fileSize <= 0L || fileSize > 100L * 1024L * 1024L) return@runCatching false
            val rawName = "${audio.artist} - ${audio.title}".trim(' ', '-')
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                .ifBlank { "track_${audio.id}" }
            val safeName = if (rawName.contains('.')) rawName else "$rawName.mp3"

            Socket().use { socket ->
                socket.connect(InetSocketAddress(host.trim(), port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = 20_000
                val header = buildString {
                    append("POST /upload HTTP/1.1\r\n")
                    append("Host: ").append(host.trim()).append(':').append(port).append("\r\n")
                    append(ConnectProtocol.PIN_HEADER).append(": ").append(pin.trim()).append("\r\n")
                    append("X-BeatBox-Filename: ").append(safeName).append("\r\n")
                    append("Content-Type: application/octet-stream\r\n")
                    append("Content-Length: ").append(fileSize).append("\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(Charsets.UTF_8)
                val out = socket.getOutputStream()
                out.write(header)
                resolver.openInputStream(audio.uri)?.use { input ->
                    input.copyTo(out, bufferSize = 32_768)
                } ?: return@use false
                out.flush()

                val resp = socket.getInputStream().bufferedReader(Charsets.UTF_8).readLine().orEmpty()
                resp.contains(" 200 ")
            }
        }.getOrDefault(false)
    }

    private fun sendRequest(
        host: String,
        port: Int,
        method: String,
        path: String,
        pin: String,
        body: String?,
        maxBytes: Int = MAX_RESPONSE_BYTES,
    ): String? {
        if (!ConnectProtocol.isPrivateLanHost(host)) return null
        if (port !in 1..65535) return null
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host.trim(), port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = READ_TIMEOUT_MS
                val bodyBytes = body?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
                val header = buildString {
                    append(method).append(' ').append(path).append(" HTTP/1.1\r\n")
                    append("Host: ").append(host.trim()).append(':').append(port).append("\r\n")
                    append(ConnectProtocol.PIN_HEADER).append(": ").append(pin.trim()).append("\r\n")
                    if (bodyBytes.isNotEmpty()) {
                        append("Content-Type: application/json; charset=utf-8\r\n")
                        append("Content-Length: ").append(bodyBytes.size).append("\r\n")
                    }
                    append("Connection: close\r\n\r\n")
                }.toByteArray(Charsets.UTF_8)

                val out = socket.getOutputStream()
                out.write(header)
                if (bodyBytes.isNotEmpty()) out.write(bodyBytes)
                out.flush()

                val input = socket.getInputStream()
                val raw = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                while (raw.size() < maxBytes) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    raw.write(buf, 0, read)
                }
                val response = raw.toString(Charsets.UTF_8.name())
                val statusLine = response.substringBefore("\r\n")
                if (!statusLine.contains(" 200 ")) return@use null
                response.substringAfter("\r\n\r\n", "")
            }
        }.getOrNull()
    }
}

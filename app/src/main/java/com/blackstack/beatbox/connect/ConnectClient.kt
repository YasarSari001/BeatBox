package com.blackstack.beatbox.connect

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
                            val name = rest.substringAfter(':', "BeatBox-PC").ifBlank { "BeatBox-PC" }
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

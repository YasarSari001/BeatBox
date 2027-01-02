package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.connect.ConnectCommand
import com.blackstack.beatbox.connect.ConnectProtocol
import com.blackstack.beatbox.connect.ConnectState
import com.blackstack.beatbox.connect.ConnectTrackItem
import com.blackstack.beatbox.connect.HandoffPayload
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketException
import java.security.SecureRandom
import java.util.concurrent.Executors

/**
 * BeatBox Connect masaüstü sunucusu.
 *
 * Yerel Wi-Fi üzerinden Android uygulamasının çalmayı kontrol etmesini sağlar.
 * Her oturumda rastgele 6 haneli bir PIN üretir; `GET /state` ve `POST /command`
 * istekleri `X-BeatBox-Pin` başlığı olmadan reddedilir.
 */
class DesktopConnectServer(
    private val stateProvider: () -> ConnectState,
    private val commandHandler: (ConnectCommand) -> Unit,
    private val backupExporter: (() -> String)? = null,
    private val backupImporter: ((String) -> Boolean)? = null,
    private val tracksProvider: (() -> List<ConnectTrackItem>)? = null,
    private val trackFileResolver: ((Int) -> File?)? = null,
    private val uploadDirProvider: (() -> File?)? = null,
    private val onFileUploaded: ((File) -> Unit)? = null,
    private val handoffHandler: ((HandoffPayload) -> Boolean)? = null,
) {
    private val maxBodyBytes = 4096
    private val maxBackupBytes = 512 * 1024
    private val maxUploadBytes = 100L * 1024L * 1024L
    private var httpServer: HttpServer? = null
    private var discoverySocket: DatagramSocket? = null
    @Volatile private var discoveryRunning = false
    private var discoveryThread: Thread? = null

    @Volatile var pin: String = generatePin()
        private set

    @Volatile var boundPort: Int = ConnectProtocol.DEFAULT_HTTP_PORT
        private set

    @Volatile var lastClientAddress: String? = null
        private set

    @Volatile var lastClientSeenMs: Long = 0L
        private set

    @Volatile var lastStartError: String? = null
        private set

    val isRunning: Boolean get() = httpServer != null

    val allLocalAddresses: List<String> get() = findAllLocalLanIps().ifEmpty { listOf("127.0.0.1") }

    val localAddress: String get() = allLocalAddresses.first()

    fun isClientConnected(nowMs: Long = System.currentTimeMillis()): Boolean =
        isRunning && lastClientSeenMs > 0L && (nowMs - lastClientSeenMs) <= 6_000L

    private fun recordClientActivity(exchange: HttpExchange) {
        lastClientAddress = exchange.remoteAddress?.address?.hostAddress
        lastClientSeenMs = System.currentTimeMillis()
    }

    fun regeneratePin(): String {
        val next = generatePin()
        pin = next
        return next
    }

    fun start(): Boolean {
        if (httpServer != null) return true
        return runCatching {
            val server = try {
                HttpServer.create(InetSocketAddress(ConnectProtocol.DEFAULT_HTTP_PORT), 0)
            } catch (_: Exception) {
                HttpServer.create(InetSocketAddress(0), 0)
            }
            boundPort = server.address.port
            server.executor = Executors.newFixedThreadPool(2) { r ->
                Thread(r, "BeatBox-Connect-HTTP").apply { isDaemon = true }
            }
            server.createContext("/state") { exchange -> handleState(exchange) }
            server.createContext("/command") { exchange -> handleCommand(exchange) }
            server.createContext("/backup") { exchange -> handleBackup(exchange) }
            server.createContext("/tracks") { exchange -> handleTracks(exchange) }
            server.createContext("/download") { exchange -> handleDownload(exchange) }
            server.createContext("/upload") { exchange -> handleUpload(exchange) }
            server.createContext("/handoff") { exchange -> handleHandoff(exchange) }
            server.start()
            httpServer = server
            lastStartError = null
            startDiscoveryResponder()
            true
        }.getOrElse { err ->
            lastStartError = err.message ?: err.javaClass.simpleName
            stop()
            false
        }
    }

    fun stop() {
        discoveryRunning = false
        lastClientAddress = null
        lastClientSeenMs = 0L
        runCatching { discoverySocket?.close() }
        discoverySocket = null
        discoveryThread = null
        runCatching { httpServer?.stop(0) }
        httpServer = null
    }

    private fun handleState(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
                send(exchange, 405, """{"error":"method_not_allowed"}""")
                return
            }
            send(exchange, 200, ConnectProtocol.encodeState(stateProvider()))
        } finally {
            exchange.close()
        }
    }

    private fun handleCommand(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
                send(exchange, 405, """{"error":"method_not_allowed"}""")
                return
            }
            val bodyBytes = exchange.requestBody.readNBytes(maxBodyBytes + 1)
            if (bodyBytes.size > maxBodyBytes) {
                send(exchange, 413, """{"error":"payload_too_large"}""")
                return
            }
            val command = ConnectProtocol.decodeCommand(String(bodyBytes, Charsets.UTF_8))
            if (command == null) {
                send(exchange, 400, """{"error":"invalid_command"}""")
                return
            }
            commandHandler(command)
            send(exchange, 200, ConnectProtocol.encodeState(stateProvider()))
        } finally {
            exchange.close()
        }
    }

    private fun handleBackup(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            when {
                exchange.requestMethod.equals("GET", ignoreCase = true) -> {
                    val exporter = backupExporter
                    if (exporter == null) {
                        send(exchange, 404, """{"error":"unsupported"}""")
                        return
                    }
                    send(exchange, 200, exporter())
                }
                exchange.requestMethod.equals("POST", ignoreCase = true) -> {
                    val importer = backupImporter
                    if (importer == null) {
                        send(exchange, 404, """{"error":"unsupported"}""")
                        return
                    }
                    val bodyBytes = exchange.requestBody.readNBytes(maxBackupBytes + 1)
                    if (bodyBytes.size > maxBackupBytes) {
                        send(exchange, 413, """{"error":"payload_too_large"}""")
                        return
                    }
                    val ok = importer(String(bodyBytes, Charsets.UTF_8))
                    if (ok) {
                        send(exchange, 200, """{"ok":true}""")
                    } else {
                        send(exchange, 400, """{"error":"invalid_backup"}""")
                    }
                }
                else -> send(exchange, 405, """{"error":"method_not_allowed"}""")
            }
        } finally {
            exchange.close()
        }
    }

    private fun handleTracks(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
                send(exchange, 405, """{"error":"method_not_allowed"}""")
                return
            }
            val list = tracksProvider?.invoke().orEmpty()
            send(exchange, 200, ConnectProtocol.encodeTrackList(list))
        } finally {
            exchange.close()
        }
    }

    private fun handleDownload(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
                send(exchange, 405, """{"error":"method_not_allowed"}""")
                return
            }
            val query = exchange.requestURI.query.orEmpty()
            val idx = query.split('&')
                .firstOrNull { it.startsWith("index=") }
                ?.removePrefix("index=")
                ?.toIntOrNull()
            val file = if (idx != null) trackFileResolver?.invoke(idx) else null
            if (file == null || !file.isFile || !file.canRead()) {
                send(exchange, 404, """{"error":"not_found"}""")
                return
            }
            val safeName = sanitizeFilename(file.name)
            exchange.responseHeaders.set("Content-Type", "application/octet-stream")
            exchange.responseHeaders.set("X-BeatBox-Filename", safeName)
            exchange.sendResponseHeaders(200, file.length())
            FileInputStream(file).use { input ->
                exchange.responseBody.use { out ->
                    input.copyTo(out, bufferSize = 32_768)
                }
            }
        } finally {
            exchange.close()
        }
    }

    private fun handleUpload(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
                send(exchange, 405, """{"error":"method_not_allowed"}""")
                return
            }
            val baseDir = uploadDirProvider?.invoke()
            if (baseDir == null) {
                send(exchange, 404, """{"error":"no_folder"}""")
                return
            }
            val rawName = exchange.requestHeaders.getFirst("X-BeatBox-Filename").orEmpty()
            val safeName = sanitizeFilename(rawName)
            val ext = safeName.substringAfterLast('.', "").lowercase()
            if (ext !in audioExtensions) {
                send(exchange, 400, """{"error":"unsupported_format"}""")
                return
            }
            val targetDir = File(baseDir, "NeuroTransfers").apply { mkdirs() }
            val targetFile = File(targetDir, safeName)
            var totalBytes = 0L
            val buf = ByteArray(32_768)
            val ok = runCatching {
                FileOutputStream(targetFile).use { out ->
                    val input = exchange.requestBody
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > maxUploadBytes) error("File too large")
                        out.write(buf, 0, read)
                    }
                }
                totalBytes > 0L
            }.getOrElse {
                runCatching { targetFile.delete() }
                false
            }
            if (ok) {
                onFileUploaded?.invoke(targetFile)
                send(exchange, 200, """{"ok":true}""")
            } else {
                send(exchange, 413, """{"error":"upload_failed"}""")
            }
        } finally {
            exchange.close()
        }
    }

    private fun handleHandoff(exchange: HttpExchange) {
        try {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, """{"error":"unauthorized"}""")
                return
            }
            recordClientActivity(exchange)
            if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
                send(exchange, 405, """{"error":"method_not_allowed"}""")
                return
            }
            val bodyBytes = exchange.requestBody.readNBytes(maxBodyBytes + 1)
            if (bodyBytes.size > maxBodyBytes) {
                send(exchange, 413, """{"error":"payload_too_large"}""")
                return
            }
            val payload = ConnectProtocol.decodeHandoff(String(bodyBytes, Charsets.UTF_8))
            if (payload == null) {
                send(exchange, 400, """{"error":"invalid_handoff"}""")
                return
            }
            val matched = handoffHandler?.invoke(payload) == true
            if (matched) {
                send(exchange, 200, """{"ok":true}""")
            } else {
                send(exchange, 404, """{"error":"track_not_found"}""")
            }
        } finally {
            exchange.close()
        }
    }

    private fun sanitizeFilename(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_")
            .trim()
        return base.ifBlank { "transfer_${System.currentTimeMillis()}.mp3" }
    }

    private fun isAuthorized(exchange: HttpExchange): Boolean {
        val provided = exchange.requestHeaders.getFirst(ConnectProtocol.PIN_HEADER)?.trim().orEmpty()
        return provided.isNotEmpty() && ConnectProtocol.constantTimeEquals(pin, provided)
    }

    private fun send(exchange: HttpExchange, code: Int, json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(code, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun startDiscoveryResponder() {
        discoveryRunning = true
        runCatching {
            val socket = DatagramSocket(ConnectProtocol.DISCOVERY_PORT).apply {
                reuseAddress = true
                broadcast = true
            }
            discoverySocket = socket
            discoveryThread = Thread({
                val buf = ByteArray(256)
                while (discoveryRunning) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        socket.receive(packet)
                        val msg = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                        if (msg == ConnectProtocol.DISCOVER_REQUEST) {
                            val hostName = runCatching { InetAddress.getLocalHost().hostName }
                                .getOrDefault("Neuro-PC")
                                .replace(':', '_')
                            val reply = "${ConnectProtocol.DISCOVER_RESPONSE_PREFIX}$boundPort:$hostName"
                                .toByteArray(Charsets.UTF_8)
                            socket.send(DatagramPacket(reply, reply.size, packet.address, packet.port))
                        }
                    } catch (_: SocketException) {
                        break
                    } catch (_: Exception) {
                    }
                }
            }, "BeatBox-Connect-UDP").apply {
                isDaemon = true
                start()
            }
        }
    }

    companion object {
        private val random = SecureRandom()

        fun generatePin(): String = "%06d".format(random.nextInt(1_000_000))

        private val VIRTUAL_KEYWORDS = listOf(
            "vethernet", "wsl", "hyper-v", "virtual", "vmware", "vbox", "docker",
            "tailscale", "zerotier", "hamachi", "radmin", "tap", "tun",
            "bluetooth", "npcap", "loopback",
        )

        internal fun interfacePriority(name: String, displayName: String, ip: String): Int {
            val label = "$name $displayName".lowercase()
            var score = 0
            if (VIRTUAL_KEYWORDS.any { it in label }) score -= 100
            if ("wi-fi" in label || "wifi" in label || "wlan" in label || "wireless" in label) score += 50
            if ("ethernet" in label || "eth" in label || "en0" in label || "en1" in label) score += 40
            score += when {
                ip.startsWith("192.168.56.") -> -80 // VirtualBox host-only
                ip.startsWith("192.168.") -> 20
                ip.startsWith("10.") -> 10
                ip.startsWith("172.") -> 5
                else -> 0
            }
            return score
        }

        private fun probeOutboundLanIp(): String? = runCatching {
            DatagramSocket().use { socket ->
                socket.connect(InetAddress.getByName("1.1.1.1"), 53)
                val ip = (socket.localAddress as? Inet4Address)?.hostAddress.orEmpty()
                if (ip.isNotBlank() && ConnectProtocol.isPrivateLanHost(ip)) ip else null
            }
        }.getOrNull()

        fun findAllLocalLanIps(): List<String> = runCatching {
            val ordered = LinkedHashSet<String>()
            val candidates = mutableListOf<Pair<Int, String>>()
            val interfaces = NetworkInterface.getNetworkInterfaces()
            if (interfaces != null) {
                for (iface in interfaces) {
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    for (addr in iface.inetAddresses) {
                        val ip = addr.hostAddress.orEmpty()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && ConnectProtocol.isPrivateLanHost(ip)) {
                            candidates.add(interfacePriority(iface.name.orEmpty(), iface.displayName.orEmpty(), ip) to ip)
                        }
                    }
                }
            }
            probeOutboundLanIp()?.let { probed ->
                val score = candidates.firstOrNull { it.second == probed }?.first ?: 0
                if (score >= 0) ordered.add(probed)
            }
            candidates.sortedByDescending { it.first }.forEach { (_, ip) -> ordered.add(ip) }
            ordered.toList()
        }.getOrDefault(emptyList())

        fun findLocalLanIp(): String? = findAllLocalLanIps().firstOrNull()
    }
}

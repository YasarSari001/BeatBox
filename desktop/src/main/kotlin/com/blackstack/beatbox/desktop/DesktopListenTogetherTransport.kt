package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.listentogether.ListenTogetherCrypto
import com.blackstack.beatbox.listentogether.MqttPacket
import com.blackstack.beatbox.listentogether.MqttWsCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pure JVM OkHttp WebSocket MQTT-over-WSS transport with automatic global broker
 * failover, keepalive pings, and clean reconnection. Protocol-compatible with
 * Android's ListenTogetherTransport so Desktop and Phone rooms interoperate worldwide.
 */
class DesktopListenTogetherTransport(
    private val customBrokerUrl: String?,
    private val subscribeTopics: List<String>,
    private val onConnected: (brokerUrl: String) -> Unit,
    private val onDisconnected: (reconnecting: Boolean) -> Unit,
    private val onMessage: (topic: String, payload: ByteArray) -> Unit,
    private val onFatalError: (String) -> Unit,
) {
    companion object {
        val DEFAULT_BROKERS = listOf(
            "wss://broker.hivemq.com:8884/mqtt",
            "wss://broker.emqx.io:8084/mqtt",
        )
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val closedByUser = AtomicBoolean(false)
    private val packetIdSeq = AtomicInteger(1)
    private val brokers: List<String> = buildList {
        val custom = customBrokerUrl?.trim()?.takeIf { it.isNotBlank() }
        if (custom != null && ListenTogetherCrypto.isAllowedRelayUrl(custom)) {
            add(custom)
        }
        DEFAULT_BROKERS.forEach { if (it !in this) add(it) }
    }

    @Volatile private var webSocket: WebSocket? = null
    @Volatile private var ready: Boolean = false
    @Volatile private var brokerIndex: Int = 0
    @Volatile private var reconnectAttempts: Int = 0
    private var keepAliveJob: Job? = null
    private var reconnectJob: Job? = null
    private val decoder = MqttWsCodec.FrameDecoder(maxPacketBytes = 256 * 1024)
    private val clientId = "neuro_pc_" + UUID.randomUUID().toString().replace("-", "").take(14)

    val activeBrokerUrl: String
        get() = brokers.getOrElse(brokerIndex) { DEFAULT_BROKERS.first() }

    fun connect() {
        closedByUser.set(false)
        openSocket(brokers[brokerIndex])
    }

    fun publish(topic: String, payload: ByteArray): Boolean {
        val ws = webSocket ?: return false
        if (!ready) return false
        val frame = MqttWsCodec.encodePublish(topic, payload)
        return runCatching { ws.send(frame.toByteString()) }.getOrDefault(false)
    }

    fun disconnect() {
        closedByUser.set(true)
        ready = false
        keepAliveJob?.cancel()
        reconnectJob?.cancel()
        val ws = webSocket
        webSocket = null
        if (ws != null) {
            runCatching { ws.send(MqttWsCodec.encodeDisconnect().toByteString()) }
            runCatching { ws.close(1000, "bye") }
        }
        runCatching { client.dispatcher.executorService.shutdown() }
    }

    private fun openSocket(url: String) {
        if (closedByUser.get()) return
        val req = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()
        val ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (closedByUser.get()) {
                    webSocket.close(1000, "cancelled")
                    return
                }
                val connectPkt = MqttWsCodec.encodeConnect(clientId, keepAliveSec = 25)
                webSocket.send(connectPkt.toByteString())
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val packets = decoder.push(bytes.toByteArray())
                for (pkt in packets) {
                    when (pkt) {
                        is MqttPacket.ConnAck -> {
                            if (pkt.returnCode == 0) {
                                val pid = packetIdSeq.getAndIncrement() and 0xFFFF
                                val sub = MqttWsCodec.encodeSubscribe(pid.coerceAtLeast(1), subscribeTopics)
                                webSocket.send(sub.toByteString())
                            } else {
                                System.err.println("[Neuro-LT] CONNACK rejected: ${pkt.returnCode}")
                                webSocket.close(1002, "connack_${pkt.returnCode}")
                            }
                        }
                        is MqttPacket.SubAck -> {
                            ready = true
                            reconnectAttempts = 0
                            startKeepAlive()
                            onConnected(url)
                        }
                        is MqttPacket.Publish -> {
                            onMessage(pkt.topic, pkt.payload)
                        }
                        is MqttPacket.PingResp, is MqttPacket.Other -> Unit
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                handleDrop()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                System.err.println("[Neuro-LT] WebSocket failure on $url: ${t.message}")
                handleDrop()
            }
        })
        webSocket = ws
    }

    private fun startKeepAlive() {
        keepAliveJob?.cancel()
        keepAliveJob = scope.launch {
            while (isActive && !closedByUser.get() && ready) {
                delay(20_000L)
                val ws = webSocket ?: break
                runCatching { ws.send(MqttWsCodec.encodePingReq().toByteString()) }
            }
        }
    }

    private fun handleDrop() {
        ready = false
        keepAliveJob?.cancel()
        webSocket = null
        if (closedByUser.get()) return

        reconnectAttempts++
        if (reconnectAttempts > 12) {
            onFatalError("Unable to reach relay servers")
            onDisconnected(false)
            return
        }
        onDisconnected(true)
        brokerIndex = (brokerIndex + 1) % brokers.size
        val delayMs = (1_000L * minOf(reconnectAttempts, 6)).coerceAtMost(6_000L)
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!closedByUser.get()) {
                openSocket(brokers[brokerIndex])
            }
        }
    }
}

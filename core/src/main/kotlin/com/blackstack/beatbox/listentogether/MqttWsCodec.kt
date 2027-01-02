package com.blackstack.beatbox.listentogether

import java.io.ByteArrayOutputStream

/**
 * Pure Kotlin MQTT 3.1.1 binary packet codec for WebSocket transports (`wss://.../mqtt`).
 * Zero external dependencies — supports fragmented and coalesced WebSocket frames cleanly.
 */
sealed interface MqttPacket {
    data class ConnAck(val sessionPresent: Boolean, val returnCode: Int) : MqttPacket
    data class SubAck(val packetId: Int) : MqttPacket
    data class Publish(val topic: String, val payload: ByteArray) : MqttPacket {
        override fun equals(other: Any?): Boolean =
            other is Publish && topic == other.topic && payload.contentEquals(other.payload)

        override fun hashCode(): Int = 31 * topic.hashCode() + payload.contentHashCode()
    }
    data object PingResp : MqttPacket
    data class Other(val type: Int) : MqttPacket
}

object MqttWsCodec {
    private const val TYPE_CONNECT = 0x10
    private const val TYPE_CONNACK = 0x20
    private const val TYPE_PUBLISH = 0x30
    private const val TYPE_SUBSCRIBE = 0x82
    private const val TYPE_SUBACK = 0x90
    private const val TYPE_PINGREQ = 0xC0
    private const val TYPE_PINGRESP = 0xD0
    private const val TYPE_DISCONNECT = 0xE0

    fun encodeConnect(clientId: String, keepAliveSec: Int = 25): ByteArray {
        val varHeader = ByteArrayOutputStream().apply {
            // Protocol Name "MQTT"
            write(0x00)
            write(0x04)
            write('M'.code)
            write('Q'.code)
            write('T'.code)
            write('T'.code)
            // Protocol Level 4 (3.1.1)
            write(0x04)
            // Connect Flags: Clean Session (0x02)
            write(0x02)
            // Keep Alive (big-endian uint16)
            val ka = keepAliveSec.coerceIn(5, 65535)
            write((ka ushr 8) and 0xFF)
            write(ka and 0xFF)
        }
        writeUtf8String(varHeader, clientId)
        val body = varHeader.toByteArray()
        return frame(TYPE_CONNECT, body)
    }

    fun encodeSubscribe(packetId: Int, topics: List<String>, qos: Int = 0): ByteArray {
        require(topics.isNotEmpty()) { "At least one topic is required" }
        val buf = ByteArrayOutputStream()
        buf.write((packetId ushr 8) and 0xFF)
        buf.write(packetId and 0xFF)
        for (topic in topics) {
            writeUtf8String(buf, topic)
            buf.write(qos and 0x03)
        }
        return frame(TYPE_SUBSCRIBE, buf.toByteArray())
    }

    fun encodePublish(topic: String, payload: ByteArray): ByteArray {
        val buf = ByteArrayOutputStream(topic.length + 2 + payload.size)
        writeUtf8String(buf, topic)
        buf.write(payload)
        return frame(TYPE_PUBLISH, buf.toByteArray())
    }

    fun encodePingReq(): ByteArray = byteArrayOf(TYPE_PINGREQ.toByte(), 0x00)

    fun encodeDisconnect(): ByteArray = byteArrayOf(TYPE_DISCONNECT.toByte(), 0x00)

    private fun frame(fixedHeader: Int, body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(1 + 4 + body.size)
        out.write(fixedHeader)
        var x = body.size
        do {
            var digit = x and 0x7F
            x = x ushr 7
            if (x > 0) digit = digit or 0x80
            out.write(digit)
        } while (x > 0)
        out.write(body)
        return out.toByteArray()
    }

    private fun writeUtf8String(out: ByteArrayOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.write((bytes.size ushr 8) and 0xFF)
        out.write(bytes.size and 0xFF)
        out.write(bytes)
    }

    /**
     * Stateful streaming decoder handling partial/split and multi-packet WebSocket frames.
     */
    class FrameDecoder(private val maxPacketBytes: Int = 512 * 1024) {
        private var buffer = ByteArray(0)

        fun push(chunk: ByteArray): List<MqttPacket> {
            if (chunk.isEmpty()) return emptyList()
            val merged = ByteArray(buffer.size + chunk.size)
            System.arraycopy(buffer, 0, merged, 0, buffer.size)
            System.arraycopy(chunk, 0, merged, buffer.size, chunk.size)
            buffer = merged

            val packets = mutableListOf<MqttPacket>()
            var offset = 0
            while (offset < buffer.size) {
                if (buffer.size - offset < 2) break
                val first = buffer[offset].toInt() and 0xFF
                val packetType = first and 0xF0

                // Decode variable-length remaining length
                var multiplier = 1
                var remainingLength = 0
                var lenBytes = 0
                var completeLen = false
                while (offset + 1 + lenBytes < buffer.size) {
                    val digit = buffer[offset + 1 + lenBytes].toInt() and 0xFF
                    lenBytes++
                    remainingLength += (digit and 0x7F) * multiplier
                    if ((digit and 0x80) == 0) {
                        completeLen = true
                        break
                    }
                    multiplier *= 128
                    if (lenBytes >= 4) {
                        // Malformed remaining length — drop buffer to resync
                        buffer = ByteArray(0)
                        return packets
                    }
                }
                if (!completeLen) break
                if (remainingLength < 0 || remainingLength > maxPacketBytes) {
                    buffer = ByteArray(0)
                    return packets
                }
                val headerSize = 1 + lenBytes
                val totalPacketSize = headerSize + remainingLength
                if (buffer.size - offset < totalPacketSize) break

                val bodyStart = offset + headerSize
                val bodyEnd = bodyStart + remainingLength
                decodePacket(packetType, first and 0x0F, buffer, bodyStart, bodyEnd)?.let(packets::add)
                offset += totalPacketSize
            }

            if (offset > 0) {
                val left = buffer.size - offset
                buffer = if (left > 0) buffer.copyOfRange(offset, buffer.size) else ByteArray(0)
            }
            return packets
        }

        private fun decodePacket(
            type: Int,
            flags: Int,
            data: ByteArray,
            start: Int,
            end: Int,
        ): MqttPacket? {
            val len = end - start
            return when (type) {
                TYPE_CONNACK -> {
                    if (len < 2) return null
                    val sp = (data[start].toInt() and 0x01) != 0
                    val rc = data[start + 1].toInt() and 0xFF
                    MqttPacket.ConnAck(sp, rc)
                }
                TYPE_SUBACK -> {
                    if (len < 2) return null
                    val pid = ((data[start].toInt() and 0xFF) shl 8) or (data[start + 1].toInt() and 0xFF)
                    MqttPacket.SubAck(pid)
                }
                TYPE_PUBLISH -> {
                    if (len < 2) return null
                    val topicLen = ((data[start].toInt() and 0xFF) shl 8) or (data[start + 1].toInt() and 0xFF)
                    val topicStart = start + 2
                    val topicEnd = topicStart + topicLen
                    if (topicEnd > end) return null
                    val topic = String(data, topicStart, topicLen, Charsets.UTF_8)
                    val qos = (flags ushr 1) and 0x03
                    val payloadStart = if (qos > 0) topicEnd + 2 else topicEnd
                    if (payloadStart > end) return null
                    val payload = data.copyOfRange(payloadStart, end)
                    MqttPacket.Publish(topic, payload)
                }
                TYPE_PINGRESP -> MqttPacket.PingResp
                else -> MqttPacket.Other(type)
            }
        }
    }
}

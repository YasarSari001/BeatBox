package com.blackstack.beatbox.listentogether

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ListenTogetherCoreTest : StringSpec({

    "MQTT codec encodes and decodes CONNECT, SUBSCRIBE, small/large PUBLISH, and fragmented frames" {
        val decoder = MqttWsCodec.FrameDecoder()
        val connBytes = MqttWsCodec.encodeConnect("neuro_client_1")
        connBytes[0].toInt() and 0xFF shouldBe 0x10

        val subBytes = MqttWsCodec.encodeSubscribe(7, listOf("neuro/lt/v1/abc/ctrl", "neuro/lt/v1/abc/audio"))
        subBytes[0].toInt() and 0xFF shouldBe 0x82

        val bigPayload = ByteArray(20 * 1024) { (it % 251).toByte() }
        val pubPacket = MqttWsCodec.encodePublish("neuro/lt/v1/abc/audio", bigPayload)
        val pingResp = byteArrayOf(0xD0.toByte(), 0x00)
        val combined = pubPacket + pingResp

        // Feed split across arbitrary chunk boundaries
        val decoded = mutableListOf<MqttPacket>()
        decoded += decoder.push(combined.copyOfRange(0, 5))
        decoded += decoder.push(combined.copyOfRange(5, 1024))
        decoded += decoder.push(combined.copyOfRange(1024, combined.size))

        decoded.size shouldBe 2
        val first = decoded[0] as MqttPacket.Publish
        first.topic shouldBe "neuro/lt/v1/abc/audio"
        first.payload.contentEquals(bigPayload) shouldBe true
        decoded[1] shouldBe MqttPacket.PingResp
    }

    "AES-256-GCM crypto round-trips, rejects wrong PIN, rejects tampering, and validates relay URLs" {
        val code = ListenTogetherCrypto.generateRoomCode()
        ListenTogetherCrypto.isValidRoomCode(code) shouldBe true

        val keyRight = ListenTogetherCrypto.deriveKey(code, "1234")
        val keyWrong = ListenTogetherCrypto.deriveKey(code, "9999")
        val secret = "hello neuro worldwide".toByteArray(Charsets.UTF_8)

        val encrypted = ListenTogetherCrypto.encrypt(secret, keyRight)
        ListenTogetherCrypto.decrypt(encrypted, keyRight)?.decodeToString() shouldBe "hello neuro worldwide"
        ListenTogetherCrypto.decrypt(encrypted, keyWrong) shouldBe null

        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        ListenTogetherCrypto.decrypt(tampered, keyRight) shouldBe null

        ListenTogetherCrypto.deriveTopicBase(code.lowercase()) shouldBe ListenTogetherCrypto.deriveTopicBase(code)

        ListenTogetherCrypto.isAllowedRelayUrl("wss://broker.hivemq.com:8884/mqtt") shouldBe true
        ListenTogetherCrypto.isAllowedRelayUrl("ws://192.168.1.10:8083/mqtt") shouldBe true
        ListenTogetherCrypto.isAllowedRelayUrl("ws://broker.hivemq.com:8000/mqtt") shouldBe false
        ListenTogetherCrypto.isAllowedRelayUrl("https://broker.hivemq.com") shouldBe false
    }

    "protocol encodes and decodes control messages and binary audio chunks" {
        val meta = ListenControlMessage.TrackMeta(
            SharedTrackMeta(
                trackId = "trk_42",
                title = "Midnight \"City\"",
                artist = "M83",
                album = "Hurry Up",
                durationMs = 243_000L,
                ext = "mp3",
                fileSizeBytes = 3_400_000L,
                chunkSize = 16_384,
                totalChunks = 208,
            ),
        )
        val decodedMeta = ListenTogetherProtocol.decodeControl(ListenTogetherProtocol.encodeControl(meta))
        decodedMeta shouldBe meta

        val roster = ListenControlMessage.Roster(
            hostId = "h1",
            participants = listOf(
                RoomParticipant("h1", "Alice", isHost = true),
                RoomParticipant("l1", "Bob", isHost = false),
            ),
        )
        ListenTogetherProtocol.decodeControl(ListenTogetherProtocol.encodeControl(roster)) shouldBe roster

        val chunkBytes = ByteArray(1024) { (it and 0xFF).toByte() }
        val encodedChunk = ListenTogetherProtocol.encodeAudioChunk("trk_42", 3, 10, chunkBytes)
        val decodedChunk = ListenTogetherProtocol.decodeAudioChunk(encodedChunk)
        decodedChunk shouldNotBe null
        decodedChunk!!.trackId shouldBe "trk_42"
        decodedChunk.chunkIndex shouldBe 3
        decodedChunk.totalChunks shouldBe 10
        decodedChunk.data.contentEquals(chunkBytes) shouldBe true
    }

    "ClockSyncTracker calculates host offset and drift correction threshold" {
        val tracker = ClockSyncTracker()
        // Host clock is +5000ms ahead of listener clock, RTT = 100ms
        tracker.recordPong(clientSentMs = 1_000L, hostTimeMs = 6_050L, clientReceivedMs = 1_100L)
        tracker.rttMs shouldBe 100L
        tracker.clockOffsetMs shouldBe 5_000L

        val state = PlaybackSyncState("t1", isPlaying = true, positionMs = 10_000L, hostTimeMs = 6_000L)
        tracker.expectedPositionMs(state, localNowMs = 3_000L) shouldBe 12_000L
        tracker.needsSeekCorrection(localPosMs = 11_500L, expectedPosMs = 12_000L) shouldBe false
        tracker.needsSeekCorrection(localPosMs = 10_000L, expectedPosMs = 12_000L) shouldBe true
    }
})

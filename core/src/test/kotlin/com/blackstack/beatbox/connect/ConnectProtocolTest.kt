package com.blackstack.beatbox.connect

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ConnectProtocolTest : StringSpec({

    "state ve command json dongusu kayipsiz" {
        val state = ConnectState(
            title = "Gülümse \"Canlı\"",
            artist = "Sezen \\ Aksu",
            isPlaying = true,
            positionSec = 42.5,
            durationSec = 245.0,
            volume = 0.75f,
            hostName = "Ev-PC",
        )
        val decoded = ConnectProtocol.decodeState(ConnectProtocol.encodeState(state))
        decoded shouldBe state

        val cmd = ConnectCommand(ConnectAction.SEEK, 90.25)
        ConnectProtocol.decodeCommand(ConnectProtocol.encodeCommand(cmd)) shouldBe cmd
    }

    "yalnizca ozel yerel ag adreslerine izin verir" {
        ConnectProtocol.isPrivateLanHost("192.168.1.42") shouldBe true
        ConnectProtocol.isPrivateLanHost("10.0.0.5") shouldBe true
        ConnectProtocol.isPrivateLanHost("172.20.1.9") shouldBe true
        ConnectProtocol.isPrivateLanHost("127.0.0.1") shouldBe true
        ConnectProtocol.isPrivateLanHost("localhost") shouldBe true
        ConnectProtocol.isPrivateLanHost("8.8.8.8") shouldBe false
        ConnectProtocol.isPrivateLanHost("example.com") shouldBe false
        ConnectProtocol.isPrivateLanHost("172.32.0.1") shouldBe false
    }

    "sabit sureli pin karsilastirmasi calisir" {
        ConnectProtocol.constantTimeEquals("123456", "123456") shouldBe true
        ConnectProtocol.constantTimeEquals("123456", "123457") shouldBe false
        ConnectProtocol.constantTimeEquals("123456", "12345") shouldBe false
    }
})

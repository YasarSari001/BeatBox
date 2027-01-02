package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.connect.ConnectAction
import com.blackstack.beatbox.connect.ConnectCommand
import com.blackstack.beatbox.connect.ConnectProtocol
import com.blackstack.beatbox.connect.ConnectState
import java.net.HttpURLConnection
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopConnectServerTest {

    @Test
    fun `pin olmadan reddeder dogru pin ile durum ve komut calisir`() {
        var received: ConnectCommand? = null
        val server = DesktopConnectServer(
            stateProvider = {
                ConnectState("Test", "Artist", true, 12.0, 120.0, 0.5f, "Host")
            },
            commandHandler = { received = it },
        )
        assertTrue(server.start())
        try {
            val port = server.boundPort
            val unauth = (URI.create("http://127.0.0.1:$port/state").toURL().openConnection() as HttpURLConnection)
            assertEquals(401, unauth.responseCode)
            unauth.disconnect()

            val get = (URI.create("http://127.0.0.1:$port/state").toURL().openConnection() as HttpURLConnection).apply {
                setRequestProperty(ConnectProtocol.PIN_HEADER, server.pin)
            }
            assertEquals(200, get.responseCode)
            val body = get.inputStream.bufferedReader(Charsets.UTF_8).readText()
            get.disconnect()
            val decoded = ConnectProtocol.decodeState(body)
            assertNotNull(decoded)
            assertEquals("Test", decoded.title)

            val post = (URI.create("http://127.0.0.1:$port/command").toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty(ConnectProtocol.PIN_HEADER, server.pin)
                setRequestProperty("Content-Type", "application/json")
            }
            post.outputStream.use {
                it.write(ConnectProtocol.encodeCommand(ConnectCommand(ConnectAction.NEXT)).toByteArray(Charsets.UTF_8))
            }
            assertEquals(200, post.responseCode)
            post.disconnect()
            assertEquals(ConnectAction.NEXT, received?.action)
            assertTrue(server.isClientConnected())
            assertNotNull(server.lastClientAddress)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `arayuz onceliklendirmesi gercek ag adaptoru sanal adaptorlerin ustunde tutar`() {
        val wifi = DesktopConnectServer.interfacePriority("wlan0", "Intel(R) Wi-Fi 6 AX201", "192.168.1.25")
        val ethernet = DesktopConnectServer.interfacePriority("eth0", "Realtek PCIe GbE Family Controller Ethernet", "192.168.1.50")
        val wsl = DesktopConnectServer.interfacePriority("eth1", "vEthernet (WSL)", "172.24.0.1")
        val vbox = DesktopConnectServer.interfacePriority("eth2", "VirtualBox Host-Only Ethernet Adapter", "192.168.56.1")
        val vmware = DesktopConnectServer.interfacePriority("eth3", "VMware Network Adapter VMnet8", "192.168.152.1")
        val tailscale = DesktopConnectServer.interfacePriority("tun0", "Tailscale Tunnel", "100.64.0.1")

        assertTrue(wifi > wsl)
        assertTrue(wifi > vbox)
        assertTrue(wifi > vmware)
        assertTrue(wifi > tailscale)
        assertTrue(ethernet > wsl)
        assertTrue(ethernet > vbox)
    }
}

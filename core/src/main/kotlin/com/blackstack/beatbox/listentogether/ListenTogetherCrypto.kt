package com.blackstack.beatbox.listentogether

import com.blackstack.beatbox.connect.ConnectProtocol
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * End-to-end encryption & room addressing helpers for worldwide Listen Together.
 * Every control packet and audio chunk is encrypted with AES-256-GCM before leaving the device.
 */
object ListenTogetherCrypto {
    private const val ROOM_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val ROOM_CODE_LEN = 6
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    private val random = SecureRandom()

    fun generateRoomCode(): String = buildString(ROOM_CODE_LEN) {
        repeat(ROOM_CODE_LEN) {
            append(ROOM_ALPHABET[random.nextInt(ROOM_ALPHABET.length)])
        }
    }

    fun normalizeRoomCode(raw: String): String =
        raw.uppercase(Locale.ROOT)
            .filter { it in 'A'..'Z' || it in '0'..'9' }
            .take(ROOM_CODE_LEN)

    fun isValidRoomCode(raw: String): Boolean {
        val code = normalizeRoomCode(raw)
        return code.length == ROOM_CODE_LEN
    }

    fun deriveKey(roomCode: String, pin: String = ""): ByteArray {
        val norm = normalizeRoomCode(roomCode)
        val material = "neuro-lt-v1:$norm:${pin.trim()}".toByteArray(Charsets.UTF_8)
        return MessageDigest.getInstance("SHA-256").digest(material)
    }

    fun deriveTopicBase(roomCode: String): String {
        val norm = normalizeRoomCode(roomCode)
        val hash = MessageDigest.getInstance("SHA-256")
            .digest("neuro-lt-topic-v1:$norm".toByteArray(Charsets.UTF_8))
        val hex = hash.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        return "neuro/lt/v1/${hex.take(24)}"
    }

    fun encrypt(plaintext: ByteArray, key: ByteArray): ByteArray {
        val iv = ByteArray(GCM_IV_LEN)
        random.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plaintext)
        return ByteArray(GCM_IV_LEN + ct.size).apply {
            System.arraycopy(iv, 0, this, 0, GCM_IV_LEN)
            System.arraycopy(ct, 0, this, GCM_IV_LEN, ct.size)
        }
    }

    fun decrypt(ciphertext: ByteArray, key: ByteArray): ByteArray? {
        if (ciphertext.size <= GCM_IV_LEN + 16) return null
        return runCatching {
            val iv = ciphertext.copyOfRange(0, GCM_IV_LEN)
            val body = ciphertext.copyOfRange(GCM_IV_LEN, ciphertext.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(body)
        }.getOrNull()
    }

    /** Allows `wss://` everywhere; allows `ws://` only for loopback / RFC1918 LAN addresses. */
    fun isAllowedRelayUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (uri.port != -1 && uri.port !in 1..65535) return false
        return when (scheme) {
            "wss" -> true
            "ws" -> ConnectProtocol.isPrivateLanHost(host)
            else -> false
        }
    }
}

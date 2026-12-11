package com.example.core.security

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SecurityEngine {
    private const val INTERNAL_SECRET = "BIDELAGUN-E2EE-CUSTODY-2026-HMAC"

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hmacSha256Hex(input: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(INTERNAL_SECRET.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val bytes = mac.doFinal(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun custodySeal(timestampUtc: String, coords: String, triggerSource: String, audioDb: Int): String {
        val sig = hmacSha256Hex("$timestampUtc|$coords|$triggerSource|$audioDb").uppercase(Locale.ROOT)
        return "E2EE-${sig.substring(0, 12)}"
    }
}

package com.example.crc.core

import com.example.crc.core.security.Redactor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedactorTest {
    @Test
    fun redactsKnownSecretPatterns() {
        val redacted = Redactor.redact(
            "OPENAI_API_KEY=abc ~/.codex/auth.json token: secret-value",
        )

        assertFalse(redacted.contains("abc"))
        assertFalse(redacted.contains("auth.json"))
        assertFalse(redacted.contains("secret-value"))
        assertTrue(redacted.contains("[redacted]"))
    }
}

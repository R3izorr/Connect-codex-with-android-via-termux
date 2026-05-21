package com.example.crc.core.security

object Redactor {
    private val rules = listOf(
        Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----"),
        Regex("(?i)OPENAI_API_KEY\\s*=\\s*\\S+"),
        Regex("(?i)(password|passphrase|token|secret)\\s*[:=]\\s*\\S+"),
        Regex("~/.codex/auth\\.json"),
    )

    fun redact(value: String): String = rules.fold(value) { current, rule ->
        current.replace(rule, "[redacted]")
    }
}

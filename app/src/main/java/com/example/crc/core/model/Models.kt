package com.example.crc.core.model

data class SshProfile(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String,
    val projectPath: String,
    val tmuxSessionName: String,
    val authMethod: AuthMethod = AuthMethod.NotConfigured,
    val knownHostFingerprint: String? = null,
    val lastConnectedAtMillis: Long? = null,
)

sealed interface AuthMethod {
    data class PrivateKey(
        val keyId: String,
        val displayName: String,
        val requiresPassphrase: Boolean,
    ) : AuthMethod

    data object NotConfigured : AuthMethod
}

sealed interface ConnectionState {
    data object Idle : ConnectionState
    data class Connecting(val host: String, val port: Int) : ConnectionState
    data class Authenticating(val username: String) : ConnectionState
    data class Connected(val profileId: String) : ConnectionState
    data class TerminalOpen(val profileId: String, val cols: Int, val rows: Int) : ConnectionState
    data class Failed(val message: String) : ConnectionState
    data object Disconnected : ConnectionState
}

data class TmuxSession(
    val name: String,
    val windowCount: Int?,
    val createdAtText: String?,
    val attached: Boolean,
    val rawLine: String,
)

enum class TerminalControlKey {
    CtrlC,
    CtrlD,
    CtrlB,
    Escape,
    Tab,
    Backspace,
    Enter,
    ArrowUp,
    ArrowDown,
    ArrowLeft,
    ArrowRight,
}

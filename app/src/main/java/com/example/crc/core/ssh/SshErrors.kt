package com.example.crc.core.ssh

sealed class SshConnectResult {
    data object Connected : SshConnectResult()
    data class FingerprintNotTrusted(val fingerprint: String) : SshConnectResult()
    data class FingerprintChanged(val expected: String, val actual: String) : SshConnectResult()
    data class Failed(val message: String) : SshConnectResult()
}

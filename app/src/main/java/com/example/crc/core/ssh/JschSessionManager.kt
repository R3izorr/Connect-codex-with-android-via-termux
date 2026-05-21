package com.example.crc.core.ssh

import com.example.crc.core.model.AuthMethod
import com.example.crc.core.model.SshProfile
import com.example.crc.core.security.Redactor
import com.example.crc.core.security.SecureKeyStore
import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Properties
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class JschSessionManager(
    private val secureKeyStore: SecureKeyStore,
) {
    private var session: Session? = null
    private var shell: ChannelShell? = null
    private var input: OutputStream? = null
    private var readerThread: Thread? = null
    private val running = AtomicBoolean(false)

    fun connect(
        profile: SshProfile,
        passphrase: String,
        terminalCols: Int = 80,
        terminalRows: Int = 24,
        terminalPixelWidth: Int = terminalCols * 8,
        terminalPixelHeight: Int = terminalRows * 16,
        trustedOverride: String? = null,
        onOutput: (String) -> Unit,
        onClosed: () -> Unit = {},
    ): SshConnectResult {
        disconnect()
        val auth = profile.authMethod as? AuthMethod.PrivateKey
            ?: return SshConnectResult.Failed("SSH private key is not configured")
        val key = secureKeyStore.loadPrivateKey(auth.keyId)
            ?: return SshConnectResult.Failed("SSH private key is missing")
        return try {
            val expectedFingerprint = trustedOverride ?: profile.knownHostFingerprint
            val verifier = FingerprintRepository(expectedFingerprint)
            val jsch = JSch().apply {
                hostKeyRepository = verifier
                addIdentity(profile.id, key.toByteArray(), null, passphrase.ifEmpty { null }?.toByteArray())
            }
            val nextSession = jsch.getSession(profile.username, profile.host, profile.port).apply {
                setConfig(Properties().apply {
                    put("StrictHostKeyChecking", "yes")
                    put("PreferredAuthentications", "publickey")
                    put("PasswordAuthentication", "no")
                    put("PubkeyAuthentication", "yes")
                })
                connect(20_000)
            }
            val nextShell = nextSession.openChannel("shell") as ChannelShell
            nextShell.setPtyType("xterm-256color", terminalCols, terminalRows, terminalPixelWidth, terminalPixelHeight)
            val stream = nextShell.inputStream
            nextShell.connect(10_000)
            session = nextSession
            shell = nextShell
            input = nextShell.outputStream
            startReader(stream, onOutput, onClosed)
            SshConnectResult.Connected
        } catch (error: Exception) {
            disconnect()
            when {
                error.message?.contains("reject HostKey", ignoreCase = true) == true && FingerprintRepository.lastActual != null ->
                    SshConnectResult.FingerprintNotTrusted(FingerprintRepository.lastActual.orEmpty())
                error.message?.contains("HostKey has been changed", ignoreCase = true) == true ->
                    SshConnectResult.FingerprintChanged(profile.knownHostFingerprint.orEmpty(), FingerprintRepository.lastActual.orEmpty())
                else -> SshConnectResult.Failed(Redactor.redact(error.message ?: error::class.java.simpleName))
            }
        }
    }

    fun send(text: String): String? {
        val stream = input ?: return "SSH terminal is not connected"
        return try {
            stream.write(text.toByteArray())
            stream.flush()
            null
        } catch (error: Exception) {
            Redactor.redact(error.message ?: error::class.java.simpleName)
        }
    }

    fun resize(cols: Int, rows: Int, pixelWidth: Int = cols * 8, pixelHeight: Int = rows * 16) {
        shell?.setPtySize(cols, rows, pixelWidth, pixelHeight)
    }

    fun disconnect() {
        running.set(false)
        try {
            input?.close()
        } catch (_: Exception) {
        }
        shell?.disconnect()
        session?.disconnect()
        shell = null
        session = null
        input = null
    }

    private fun startReader(stream: InputStream, onOutput: (String) -> Unit, onClosed: () -> Unit) {
        running.set(true)
        readerThread = thread(name = "ssh-pty-reader", isDaemon = true) {
            val buffer = ByteArray(4096)
            val decoder = SshOutputDecoder()
            while (running.get()) {
                val count = try {
                    stream.read(buffer)
                } catch (_: Exception) {
                    -1
                }
                if (count <= 0) break
                decoder.decode(buffer, count).takeIf { it.isNotEmpty() }?.let(onOutput)
            }
            if (running.get()) {
                running.set(false)
                onClosed()
            }
        }
    }

    private class FingerprintRepository(private val expected: String?) : HostKeyRepository {
        override fun check(host: String?, key: ByteArray?): Int {
            val actual = key?.let(::fingerprint).orEmpty()
            lastActual = actual
            if (expected.isNullOrBlank()) return HostKeyRepository.NOT_INCLUDED
            return if (actual == expected) HostKeyRepository.OK else HostKeyRepository.CHANGED
        }

        override fun add(hostkey: HostKey?, ui: com.jcraft.jsch.UserInfo?) = Unit
        override fun remove(host: String?, type: String?) = Unit
        override fun remove(host: String?, type: String?, key: ByteArray?) = Unit
        override fun getKnownHostsRepositoryID(): String = "CodexRemoteController"
        override fun getHostKey(): Array<HostKey> = emptyArray()
        override fun getHostKey(host: String?, type: String?): Array<HostKey> = emptyArray()

        companion object {
            var lastActual: String? = null

            private fun fingerprint(key: ByteArray): String {
                val digest = MessageDigest.getInstance("SHA-256").digest(key)
                return "SHA256:" + android.util.Base64.encodeToString(
                    digest,
                    android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
                )
            }
        }
    }
}

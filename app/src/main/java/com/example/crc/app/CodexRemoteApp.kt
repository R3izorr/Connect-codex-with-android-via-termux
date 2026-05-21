package com.example.crc.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crc.core.model.ConnectionState
import com.example.crc.core.model.ProfileDraft
import com.example.crc.core.model.SshProfile
import com.example.crc.core.model.toDraft
import com.example.crc.core.model.validateProfile
import com.example.crc.core.security.Redactor
import com.example.crc.core.security.SecureKeyStore
import com.example.crc.core.ssh.JschSessionManager
import com.example.crc.core.ssh.SshConnectResult
import com.example.crc.core.storage.ProfileRepository
import com.example.crc.core.terminal.TerminalGeometry
import com.example.crc.core.terminal.TerminalScreenBuffer
import com.example.crc.core.terminal.sequence
import com.example.crc.ui.theme.CrcTerminalBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen(val label: String) {
    Profiles("Profiles"),
    Connect("Connect"),
    Terminal("Terminal"),
    Help("Help"),
    Settings("Settings"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodexRemoteApp() {
    val context = LocalContext.current
    val repository = remember { ProfileRepository(context) }
    val secureKeyStore = remember { SecureKeyStore(context) }
    val ssh = remember { JschSessionManager(secureKeyStore) }
    var terminalGeometry by remember { mutableStateOf(TerminalGeometry(cols = 80, rows = 24, pixelWidth = 640, pixelHeight = 384)) }
    var terminalBuffer by remember { mutableStateOf(TerminalScreenBuffer(cols = terminalGeometry.cols, rows = terminalGeometry.rows)) }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(Screen.Profiles) }
    var profile by remember { mutableStateOf<SshProfile?>(null) }
    var draft by remember { mutableStateOf(ProfileDraft()) }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var connection by remember { mutableStateOf<ConnectionState>(ConnectionState.Idle) }
    var terminal by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var pendingFingerprint by remember { mutableStateOf<String?>(null) }
    var lastError by remember { mutableStateOf<String?>(null) }

    fun goToConnect() {
        lastError = null
        screen = Screen.Connect
    }

    fun disconnectAndReturnToConnect() {
        ssh.disconnect()
        connection = ConnectionState.Disconnected
        lastError = null
        screen = Screen.Connect
    }

    LaunchedEffect(Unit) {
        profile = repository.load()
        draft = profile?.toDraft() ?: ProfileDraft()
    }

    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val keyText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (looksLikeBlockedSecret(keyText)) {
                errors = errors + ("key" to "Rejected: not an SSH private key or contains blocked secret text")
            } else {
                val keyId = secureKeyStore.savePrivateKey(keyText)
                draft = draft.copy(keyId = keyId, keyDisplayName = displayName(context, uri))
                errors = errors - "key"
            }
        }
    }

    fun saveDraft() {
        val nextErrors = validateProfile(draft)
        errors = nextErrors
        if (nextErrors.isEmpty()) {
            draft.toProfile()?.let {
                repository.save(it)
                profile = it
                screen = Screen.Connect
            }
        }
    }

    fun send(text: String) {
        scope.launch {
            val error = withContext(Dispatchers.IO) {
                ssh.send(text)
            }
            if (error != null) {
                lastError = "Send failed: $error"
                ssh.disconnect()
                connection = ConnectionState.Disconnected
            }
        }
    }

    fun connect(trustedOverride: String? = null) {
        val current = profile ?: return
        connection = ConnectionState.Connecting(current.host, current.port)
        terminalBuffer.reset()
        terminal = ""
        lastError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ssh.connect(
                    profile = current,
                    passphrase = passphrase,
                    terminalCols = terminalGeometry.cols,
                    terminalRows = terminalGeometry.rows,
                    terminalPixelWidth = terminalGeometry.pixelWidth,
                    terminalPixelHeight = terminalGeometry.pixelHeight,
                    trustedOverride = trustedOverride,
                    onOutput = { output ->
                        scope.launch(Dispatchers.Main) {
                            terminal = terminalBuffer.consume(Redactor.redact(output), ::send)
                        }
                    },
                    onClosed = {
                        scope.launch(Dispatchers.Main) {
                            if (connection is ConnectionState.TerminalOpen) {
                                connection = ConnectionState.Disconnected
                                lastError = null
                                screen = Screen.Connect
                            }
                        }
                    },
                )
            }
            when (result) {
                SshConnectResult.Connected -> {
                    repository.markConnected()
                    profile = repository.load()
                    connection = ConnectionState.TerminalOpen(current.id, terminalGeometry.cols, terminalGeometry.rows)
                    screen = Screen.Terminal
                }
                is SshConnectResult.FingerprintNotTrusted -> {
                    pendingFingerprint = result.fingerprint
                    connection = ConnectionState.Disconnected
                }
                is SshConnectResult.FingerprintChanged -> {
                    lastError = "Host fingerprint changed. Expected ${result.expected}, got ${result.actual}. Connection blocked."
                    connection = ConnectionState.Failed(lastError.orEmpty())
                }
                is SshConnectResult.Failed -> {
                    lastError = result.message
                    connection = ConnectionState.Failed(result.message)
                }
            }
        }
    }

    Scaffold(
        containerColor = if (screen == Screen.Terminal) {
            CrcTerminalBackground
        } else {
            MaterialTheme.colorScheme.background
        },
        topBar = {
            if (screen != Screen.Terminal) {
                TopAppBar(
                    title = { Text("Codex Remote Controller") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        },
        bottomBar = {
            if (screen != Screen.Terminal) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Screen.entries.forEach { item ->
                        NavigationBarItem(
                            selected = screen == item,
                            onClick = { screen = item },
                            label = {
                                Text(
                                    text = item.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 12.sp,
                                    ),
                                )
                            },
                            icon = {},
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.tertiary,
                                unselectedTextColor = MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(if (screen == Screen.Terminal) CrcTerminalBackground else MaterialTheme.colorScheme.background)
                .padding(if (screen == Screen.Terminal) 0.dp else 16.dp),
        ) {
            lastError?.let { CrcErrorBanner(it) }
            when (screen) {
                Screen.Profiles -> ProfileEditorScreen(
                    profile = profile,
                    draft = draft,
                    errors = errors,
                    onDraft = { draft = it },
                    onImportKey = { keyPicker.launch(arrayOf("*/*")) },
                    onSave = ::saveDraft,
                    onDelete = {
                        profile?.authMethod?.let { method ->
                            (method as? com.example.crc.core.model.AuthMethod.PrivateKey)?.let { secureKeyStore.deletePrivateKey(it.keyId) }
                        }
                        repository.delete()
                        profile = null
                        draft = ProfileDraft()
                    },
                )
                Screen.Connect -> ConnectScreen(
                    profile = profile,
                    connection = connection,
                    passphrase = passphrase,
                    onPassphrase = { passphrase = it },
                    onConnect = { connect() },
                    onDisconnect = {
                        disconnectAndReturnToConnect()
                    },
                    onOpenTailscale = { openTailscale(context) },
                )
                Screen.Terminal -> TerminalScreen(
                    output = terminal,
                    connected = connection is ConnectionState.TerminalOpen,
                    onInput = ::send,
                    onControl = { send(it.sequence()) },
                    onGeometryChange = { geometry ->
                        if (geometry != terminalGeometry) {
                            terminalGeometry = geometry
                            terminalBuffer.resize(geometry.cols, geometry.rows)
                            terminal = terminalBuffer.render()
                            if (connection is ConnectionState.TerminalOpen) {
                                val profileId = (connection as ConnectionState.TerminalOpen).profileId
                                connection = ConnectionState.TerminalOpen(profileId, geometry.cols, geometry.rows)
                                scope.launch(Dispatchers.IO) {
                                    ssh.resize(geometry.cols, geometry.rows, geometry.pixelWidth, geometry.pixelHeight)
                                }
                            }
                        }
                    },
                )
                Screen.Help -> HelpScreen()
                Screen.Settings -> SettingsScreen(
                    profile = profile,
                    onClearFingerprint = {
                        profile?.let {
                            val next = it.copy(knownHostFingerprint = null)
                            repository.save(next)
                            profile = next
                            draft = next.toDraft()
                        }
                    },
                )
            }
        }
    }

    BackHandler(enabled = screen == Screen.Terminal) {
        goToConnect()
    }

    pendingFingerprint?.let { fingerprint ->
        AlertDialog(
            onDismissRequest = { pendingFingerprint = null },
            title = { Text("Trust host fingerprint?") },
            text = { Text("Server fingerprint:\n$fingerprint\n\nOnly trust this over Tailscale after verifying it on Ubuntu.") },
            confirmButton = {
                Button(onClick = {
                    repository.trustFingerprint(fingerprint)
                    profile = repository.load()
                    draft = profile?.toDraft() ?: draft
                    pendingFingerprint = null
                    connect(fingerprint)
                }) { Text("Trust and connect") }
            },
            dismissButton = {
                TextButton(onClick = { pendingFingerprint = null }) { Text("Cancel") }
            },
        )
    }
}

private fun openTailscale(context: Context) {
    val packageName = TailscalePackageName
    val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        ?: Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(packageName)
            .takeIf { it.resolveActivity(context.packageManager) != null }
    if (launch != null) {
        context.startActivity(launch)
        return
    }

    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
    try {
        context.startActivity(market)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TailscaleDownloadUrl)))
    }
}

private fun displayName(context: Context, uri: Uri): String {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            } else {
                null
            }
        }
    return name?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "Imported key"
}

private fun looksLikeBlockedSecret(value: String): Boolean {
    val trimmed = value.trim()
    return !trimmed.contains("PRIVATE KEY") ||
        trimmed.contains("OPENAI_API_KEY", ignoreCase = true) ||
        trimmed.contains(".codex/auth.json", ignoreCase = true)
}

private const val TailscalePackageName = "com.tailscale.ipn"
private const val TailscaleDownloadUrl = "https://tailscale.com/download/android"

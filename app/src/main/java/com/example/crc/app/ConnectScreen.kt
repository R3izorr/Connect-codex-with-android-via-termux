package com.example.crc.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.crc.core.model.ConnectionState
import com.example.crc.core.model.SshProfile

@Composable
internal fun ConnectScreen(
    profile: SshProfile?,
    connection: ConnectionState,
    passphrase: String,
    onPassphrase: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenTailscale: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CrcStatusCard("Profile", profile?.let { "${it.username}@${it.host}:${it.port}" } ?: "No profile saved")
        CrcStatusCard("Connection", connection.toText())
        OutlinedTextField(
            value = passphrase,
            onValueChange = onPassphrase,
            label = { Text("SSH key passphrase, if needed") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onConnect, enabled = profile != null) { Text("Connect") }
            OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
            OutlinedButton(onClick = onOpenTailscale) { Text("Open Tailscale") }
        }
    }
}

internal fun ConnectionState.toText(): String = when (this) {
    ConnectionState.Idle -> "Idle"
    is ConnectionState.Connecting -> "Connecting to $host:$port"
    is ConnectionState.Authenticating -> "Authenticating $username"
    is ConnectionState.Connected -> "Connected"
    is ConnectionState.TerminalOpen -> "Terminal open"
    is ConnectionState.Failed -> "Failed: $message"
    ConnectionState.Disconnected -> "Disconnected"
}

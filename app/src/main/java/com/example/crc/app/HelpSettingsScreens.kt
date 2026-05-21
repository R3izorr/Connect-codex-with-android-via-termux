package com.example.crc.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.crc.core.model.SshProfile

@Composable
internal fun HelpScreen() {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Help / Safety", style = MaterialTheme.typography.titleMedium)
        Text("Android is only the remote controller. Ubuntu runs Codex, owns project files, and stores Codex sign-in.")
        Text("Use the official Tailscale app first, then connect to the Ubuntu Tailscale host over SSH.")
        Text("Never copy OPENAI_API_KEY, ~/.codex/auth.json, Codex auth files, tokens, or SSH private key text into terminal prompts.")
        Text("For ChatGPT subscription mode on Ubuntu: unset OPENAI_API_KEY and OPENAI_BASE_URL, then run codex and sign in on Ubuntu.")
        Text("Keep Codex alive by using tmux. Detach with Ctrl-b then d instead of quitting Codex.")
        Text("Changed host fingerprints are blocked. Only clear trust after verifying Ubuntu host keys out of band.")
    }
}

@Composable
internal fun SettingsScreen(profile: SshProfile?, onClearFingerprint: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Settings", style = MaterialTheme.typography.titleMedium)
        CrcStatusCard("Known host fingerprint", profile?.knownHostFingerprint ?: "Not trusted yet")
        OutlinedButton(onClick = onClearFingerprint, enabled = profile?.knownHostFingerprint != null) {
            Text("Clear trusted fingerprint")
        }
        Text("Backups are disabled for app data. Profile export and SFTP upload are intentionally not in MVP.")
    }
}

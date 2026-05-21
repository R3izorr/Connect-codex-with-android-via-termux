package com.example.crc.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.crc.core.model.ProfileDraft
import com.example.crc.core.model.SshProfile

@Composable
internal fun ProfileEditorScreen(
    profile: SshProfile?,
    draft: ProfileDraft,
    errors: Map<String, String>,
    onDraft: (ProfileDraft) -> Unit,
    onImportKey: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (profile == null) "Create one Ubuntu SSH profile" else "Edit Ubuntu SSH profile", style = MaterialTheme.typography.titleMedium)
        CrcField("Ubuntu Tailscale host/IP", draft.host, errors["host"]) { onDraft(draft.copy(host = it)) }
        CrcField("Port", draft.portText, errors["port"], KeyboardType.Number) { onDraft(draft.copy(portText = it)) }
        CrcField("Ubuntu username", draft.username, errors["username"]) { onDraft(draft.copy(username = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onImportKey) {
                Text(if (draft.keyId == null) "Import SSH key" else "Replace SSH key")
            }
            Text(draft.keyDisplayName.ifBlank { errors["key"] ?: "No key imported" }, Modifier.padding(top = 12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave) { Text("Save profile") }
            OutlinedButton(onClick = onDelete, enabled = profile != null) { Text("Delete") }
        }
    }
}

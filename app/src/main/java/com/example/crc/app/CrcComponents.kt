package com.example.crc.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crc.ui.theme.CrcMonoFontFamily
import com.example.crc.ui.theme.CrcTerminalMuted
import com.example.crc.ui.theme.CrcTerminalText

@Composable
internal fun CrcField(
    label: String,
    value: String,
    error: String?,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValue: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun CrcStatusCard(title: String, value: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun CrcErrorBanner(message: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error),
    ) {
        Text(message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onError)
    }
}

@Composable
internal fun RowScope.CrcTermuxKey(
    label: String,
    enabled: Boolean,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(TerminalKeyButtonHeight)
            .background(if (active) MaterialTheme.colorScheme.tertiary else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = TerminalKeyHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = when {
                active -> MaterialTheme.colorScheme.onTertiary
                enabled -> CrcTerminalText
                else -> CrcTerminalMuted.copy(alpha = 0.55f)
            },
            style = TextStyle(
                fontFamily = CrcMonoFontFamily,
                fontSize = TerminalKeyFontSize,
            ),
            maxLines = 1,
            overflow = TextOverflow.Clip,
            softWrap = false,
        )
    }
}

internal val TerminalKeyButtonHeight = 36.dp
internal val TerminalKeyHorizontalPadding = 2.dp
internal val TerminalKeyFontSize = 12.sp

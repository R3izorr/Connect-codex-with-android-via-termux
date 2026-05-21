package com.example.crc.core.model

data class ProfileDraft(
    val id: String = "default",
    val name: String = DefaultProfileName,
    val host: String = "",
    val portText: String = "22",
    val username: String = "",
    val projectPath: String = DefaultProjectPath,
    val tmuxSessionName: String = DefaultTmuxSessionName,
    val keyDisplayName: String = "",
    val keyId: String? = null,
    val knownHostFingerprint: String? = null,
) {
    fun toProfile(): SshProfile? {
        val port = portText.toIntOrNull() ?: return null
        return SshProfile(
            id = id,
            name = name.trim().ifBlank { DefaultProfileName },
            host = host.trim(),
            port = port,
            username = username.trim(),
            projectPath = DefaultProjectPath,
            tmuxSessionName = DefaultTmuxSessionName,
            authMethod = keyId?.let {
                AuthMethod.PrivateKey(it, keyDisplayName.ifBlank { "Imported key" }, true)
            } ?: AuthMethod.NotConfigured,
            knownHostFingerprint = knownHostFingerprint,
        )
    }
}

fun SshProfile.toDraft(): ProfileDraft = ProfileDraft(
    id = id,
    name = name,
    host = host,
    portText = port.toString(),
    username = username,
    projectPath = projectPath,
    tmuxSessionName = tmuxSessionName,
    keyDisplayName = (authMethod as? AuthMethod.PrivateKey)?.displayName.orEmpty(),
    keyId = (authMethod as? AuthMethod.PrivateKey)?.keyId,
    knownHostFingerprint = knownHostFingerprint,
)

fun validateProfile(draft: ProfileDraft): Map<String, String> {
    val errors = linkedMapOf<String, String>()
    val port = draft.portText.toIntOrNull()
    if (draft.host.isBlank()) errors["host"] = "Required"
    if (port == null || port !in 1..65535) errors["port"] = "Use 1-65535"
    if (draft.username.isBlank()) errors["username"] = "Required"
    if (draft.keyId == null) errors["key"] = "Import an SSH private key"
    return errors
}

const val DefaultProfileName = "Ubuntu SSH"
const val DefaultProjectPath = "."
const val DefaultTmuxSessionName = "codex"

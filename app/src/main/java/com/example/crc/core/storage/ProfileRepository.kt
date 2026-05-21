package com.example.crc.core.storage

import android.content.Context
import com.example.crc.core.model.AuthMethod
import com.example.crc.core.model.DefaultProfileName
import com.example.crc.core.model.DefaultProjectPath
import com.example.crc.core.model.DefaultTmuxSessionName
import com.example.crc.core.model.SshProfile
import org.json.JSONObject

class ProfileRepository(context: Context) {
    private val prefs = context.getSharedPreferences("profiles", Context.MODE_PRIVATE)

    fun load(): SshProfile? = prefs.getString(KEY_PROFILE, null)?.let(::decode)

    fun save(profile: SshProfile) {
        prefs.edit().putString(KEY_PROFILE, encode(profile)).apply()
    }

    fun delete() {
        prefs.edit().remove(KEY_PROFILE).apply()
    }

    fun trustFingerprint(fingerprint: String) {
        load()?.let { save(it.copy(knownHostFingerprint = fingerprint)) }
    }

    fun markConnected() {
        load()?.let { save(it.copy(lastConnectedAtMillis = System.currentTimeMillis())) }
    }

    private fun encode(profile: SshProfile): String {
        val auth = JSONObject()
        when (val method = profile.authMethod) {
            is AuthMethod.PrivateKey -> auth
                .put("type", "privateKey")
                .put("keyId", method.keyId)
                .put("displayName", method.displayName)
                .put("requiresPassphrase", method.requiresPassphrase)
            AuthMethod.NotConfigured -> auth.put("type", "none")
        }
        return JSONObject()
            .put("id", profile.id)
            .put("name", profile.name)
            .put("host", profile.host)
            .put("port", profile.port)
            .put("username", profile.username)
            .put("projectPath", profile.projectPath)
            .put("tmuxSessionName", profile.tmuxSessionName)
            .put("knownHostFingerprint", profile.knownHostFingerprint)
            .put("lastConnectedAtMillis", profile.lastConnectedAtMillis)
            .put("authMethod", auth)
            .toString()
    }

    private fun decode(raw: String): SshProfile {
        val json = JSONObject(raw)
        val auth = json.getJSONObject("authMethod")
        val authMethod = when (auth.optString("type")) {
            "privateKey" -> AuthMethod.PrivateKey(
                keyId = auth.getString("keyId"),
                displayName = auth.optString("displayName", "Imported key"),
                requiresPassphrase = auth.optBoolean("requiresPassphrase", true),
            )
            else -> AuthMethod.NotConfigured
        }
        return SshProfile(
            id = json.getString("id"),
            name = json.optString("name", DefaultProfileName).ifBlank { DefaultProfileName },
            host = json.getString("host"),
            port = json.optInt("port", 22),
            username = json.getString("username"),
            projectPath = DefaultProjectPath,
            tmuxSessionName = DefaultTmuxSessionName,
            authMethod = authMethod,
            knownHostFingerprint = json.optString("knownHostFingerprint").ifBlank { null },
            lastConnectedAtMillis = if (json.isNull("lastConnectedAtMillis")) null else json.optLong("lastConnectedAtMillis"),
        )
    }

    companion object {
        private const val KEY_PROFILE = "single_profile"
    }
}

package com.example.crc.core.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.UUID

class SecureKeyStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "secure_keys",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun savePrivateKey(keyText: String): String {
        require(!keyText.contains("OPENAI_API_KEY", ignoreCase = true))
        require(!keyText.contains(".codex/auth.json", ignoreCase = true))
        val id = UUID.randomUUID().toString()
        prefs.edit().putString(id, keyText).apply()
        return id
    }

    fun loadPrivateKey(keyId: String): String? = prefs.getString(keyId, null)

    fun deletePrivateKey(keyId: String) {
        prefs.edit().remove(keyId).apply()
    }
}

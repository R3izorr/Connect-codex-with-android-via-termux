package com.example.crc.core

import com.example.crc.core.model.ProfileDraft
import com.example.crc.core.model.validateProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileValidationTest {
    @Test
    fun validProfilePasses() {
        val errors = validateProfile(
            ProfileDraft(
                name = "Laptop",
                host = "ubuntu.tailnet.ts.net",
                portText = "22",
                username = "ubuntu",
                projectPath = "/home/ubuntu/project",
                tmuxSessionName = "codex-main",
                keyId = "key-1",
                keyDisplayName = "id_ed25519",
            ),
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun hiddenProfileFieldsUseDefaults() {
        val draft = ProfileDraft(
            host = "host",
            username = "ubuntu",
            keyId = "key-1",
        )

        val errors = validateProfile(draft)
        val profile = draft.toProfile()

        assertTrue(errors.isEmpty())
        assertEquals("Ubuntu SSH", profile?.name)
        assertEquals(".", profile?.projectPath)
        assertEquals("codex", profile?.tmuxSessionName)
    }

    @Test
    fun staleHiddenTmuxNameDoesNotBlockSave() {
        val draft = ProfileDraft(
            name = "Laptop",
            host = "host",
            username = "ubuntu",
            projectPath = "/repo",
            tmuxSessionName = "codex; rm -rf /",
            keyId = "key-1",
        )

        val errors = validateProfile(draft)
        val profile = draft.toProfile()

        assertTrue(errors.isEmpty())
        assertEquals(".", profile?.projectPath)
        assertEquals("codex", profile?.tmuxSessionName)
    }

    @Test
    fun visibleFieldsStillValidate() {
        val errors = validateProfile(
            ProfileDraft(
                host = "",
                portText = "70000",
                username = "",
                keyId = null,
            ),
        )

        assertTrue(errors.containsKey("host"))
        assertTrue(errors.containsKey("port"))
        assertTrue(errors.containsKey("username"))
        assertTrue(errors.containsKey("key"))
    }
}

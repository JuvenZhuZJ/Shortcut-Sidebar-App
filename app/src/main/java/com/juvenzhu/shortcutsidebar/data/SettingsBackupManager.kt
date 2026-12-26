package com.juvenzhu.shortcutsidebar.data

import com.juvenzhu.shortcutsidebar.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class SettingsBackupEnvelope(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val settings: SidebarSettings
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/**
 * Privacy-safe JSON backup & restore for Shortcut Sidebar presets, themes, and preferences.
 * Never exports personal tokens (such as githubToken) and preserves local service/token state on restore.
 */
object SettingsBackupManager {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun defaultFileName(nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(nowMs))
        return "ShortcutSidebar-backup-$stamp.json"
    }

    fun exportToJson(settings: SidebarSettings, nowMs: Long = System.currentTimeMillis()): String {
        val sanitized = settings.normalized().copy(githubToken = "")
        val envelope = SettingsBackupEnvelope(
            schemaVersion = SettingsBackupEnvelope.CURRENT_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAtEpochMs = nowMs,
            settings = sanitized
        )
        return json.encodeToString(envelope)
    }

    fun parseBackupJson(rawJson: String): Result<SidebarSettings> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Backup file is empty"))
        }
        // Try versioned envelope first, then fall back to raw SidebarSettings JSON
        val envelopeResult = runCatching {
            val env = json.decodeFromString<SettingsBackupEnvelope>(trimmed)
            env.settings.normalized().copy(githubToken = "")
        }
        if (envelopeResult.isSuccess) {
            return envelopeResult
        }
        return runCatching {
            json.decodeFromString<SidebarSettings>(trimmed).normalized().copy(githubToken = "")
        }
    }

    fun mergeRestored(current: SidebarSettings, restored: SidebarSettings): SidebarSettings {
        return restored.normalized().copy(
            serviceEnabled = current.serviceEnabled,
            githubToken = current.githubToken
        )
    }
}

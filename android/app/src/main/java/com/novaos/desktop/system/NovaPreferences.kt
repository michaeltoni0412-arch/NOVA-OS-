package com.novaos.desktop.system

import android.content.Context
import com.novaos.desktop.model.NovaWindow
import com.novaos.desktop.model.NovaWindowManager
import com.novaos.desktop.model.WorkspaceProfile
import org.json.JSONArray
import org.json.JSONObject

data class NovaSettingsState(
    val backdropIndex: Int = 0,
    val accentIndex: Int = 0,
    val darkMode: Boolean = true,
    val largeTouchTargets: Boolean = false,
    val use24HourClock: Boolean = true,
    val restoreSessionOnLaunch: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val activeWorkspace: Int = 0,
    val activeProfileId: String = "default",
    val profiles: List<WorkspaceProfile> = listOf(
        WorkspaceProfile(id = "default", name = "Primary Workspace", suspended = false, storageFolder = "primary")
    ),
)

class NovaPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("nova_os_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): NovaSettingsState {
        val profiles = parseProfiles(prefs.getString(KEY_PROFILES, null))
        val activeId = prefs.getString(KEY_ACTIVE_PROFILE, "default") ?: "default"
        val resolvedActive = if (profiles.any { it.id == activeId }) activeId else profiles.first().id
        return NovaSettingsState(
            backdropIndex = prefs.getInt(KEY_BACKDROP, 0).coerceIn(0, 3),
            accentIndex = prefs.getInt(KEY_ACCENT, 0).coerceIn(0, 3),
            darkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            largeTouchTargets = prefs.getBoolean(KEY_LARGE_TOUCH, false),
            use24HourClock = prefs.getBoolean(KEY_CLOCK_24H, true),
            restoreSessionOnLaunch = prefs.getBoolean(KEY_RESTORE_SESSION, true),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
            activeWorkspace = prefs.getInt(KEY_ACTIVE_WORKSPACE, 0).coerceIn(0, NovaWindowManager.WORKSPACE_COUNT - 1),
            activeProfileId = resolvedActive,
            profiles = profiles,
        )
    }

    fun saveSettings(state: NovaSettingsState) {
        prefs.edit()
            .putInt(KEY_BACKDROP, state.backdropIndex)
            .putInt(KEY_ACCENT, state.accentIndex)
            .putBoolean(KEY_DARK_MODE, state.darkMode)
            .putBoolean(KEY_LARGE_TOUCH, state.largeTouchTargets)
            .putBoolean(KEY_CLOCK_24H, state.use24HourClock)
            .putBoolean(KEY_RESTORE_SESSION, state.restoreSessionOnLaunch)
            .putBoolean(KEY_NOTIFICATIONS, state.notificationsEnabled)
            .putInt(KEY_ACTIVE_WORKSPACE, state.activeWorkspace)
            .putString(KEY_ACTIVE_PROFILE, state.activeProfileId)
            .putString(KEY_PROFILES, serializeProfiles(state.profiles))
            .apply()
    }

    fun saveWindowSession(windows: List<NovaWindow>) {
        prefs.edit().putString(KEY_SESSION_WINDOWS, NovaWindowManager.serializeSession(windows)).apply()
    }

    fun loadWindowSession(): List<NovaWindow> {
        val raw = prefs.getString(KEY_SESSION_WINDOWS, "") ?: ""
        return NovaWindowManager.restoreSession(raw)
    }

    fun exportBackupJson(state: NovaSettingsState, notesMap: Map<String, String>): String {
        val root = JSONObject()
        root.put("format", "nova-os-backup-v1")
        root.put("backdropIndex", state.backdropIndex)
        root.put("accentIndex", state.accentIndex)
        root.put("darkMode", state.darkMode)
        root.put("largeTouchTargets", state.largeTouchTargets)
        root.put("use24HourClock", state.use24HourClock)
        root.put("restoreSessionOnLaunch", state.restoreSessionOnLaunch)
        root.put("notificationsEnabled", state.notificationsEnabled)
        root.put("activeProfileId", state.activeProfileId)
        val notesObj = JSONObject()
        notesMap.forEach { (k, v) -> notesObj.put(k, v) }
        root.put("notes", notesObj)
        return root.toString(2)
    }

    fun importBackupJson(raw: String, current: NovaSettingsState): Pair<NovaSettingsState, Map<String, String>>? {
        return runCatching {
            val obj = JSONObject(raw)
            if (obj.optString("format") != "nova-os-backup-v1") return null
            val updated = current.copy(
                backdropIndex = obj.optInt("backdropIndex", current.backdropIndex).coerceIn(0, 3),
                accentIndex = obj.optInt("accentIndex", current.accentIndex).coerceIn(0, 3),
                darkMode = obj.optBoolean("darkMode", current.darkMode),
                largeTouchTargets = obj.optBoolean("largeTouchTargets", current.largeTouchTargets),
                use24HourClock = obj.optBoolean("use24HourClock", current.use24HourClock),
                restoreSessionOnLaunch = obj.optBoolean("restoreSessionOnLaunch", current.restoreSessionOnLaunch),
                notificationsEnabled = obj.optBoolean("notificationsEnabled", current.notificationsEnabled),
            )
            val notesMap = mutableMapOf<String, String>()
            val notesObj = obj.optJSONObject("notes")
            if (notesObj != null) {
                val keys = notesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    notesMap[key] = notesObj.optString(key, "")
                }
            }
            saveSettings(updated)
            updated to notesMap
        }.getOrNull()
    }

    private fun serializeProfiles(profiles: List<WorkspaceProfile>): String {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("suspended", p.suspended)
                    .put("storageFolder", p.storageFolder)
            )
        }
        return arr.toString()
    }

    private fun parseProfiles(raw: String?): List<WorkspaceProfile> {
        val defaultList = listOf(WorkspaceProfile("default", "Primary Workspace", false, "primary"))
        if (raw.isNullOrBlank()) return defaultList
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<WorkspaceProfile>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                if (id.isBlank()) continue
                val name = o.optString("name").ifBlank { "Workspace $i" }
                val folder = o.optString("storageFolder").ifBlank { id }
                out += WorkspaceProfile(id, name, o.optBoolean("suspended", false), folder)
            }
            if (out.isEmpty()) defaultList else out
        }.getOrDefault(defaultList)
    }

    companion object {
        private const val KEY_BACKDROP = "backdrop_index"
        private const val KEY_ACCENT = "accent_index"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_LARGE_TOUCH = "large_touch"
        private const val KEY_CLOCK_24H = "clock_24h"
        private const val KEY_RESTORE_SESSION = "restore_session"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_ACTIVE_WORKSPACE = "active_workspace"
        private const val KEY_ACTIVE_PROFILE = "active_profile"
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_SESSION_WINDOWS = "session_windows"
    }
}
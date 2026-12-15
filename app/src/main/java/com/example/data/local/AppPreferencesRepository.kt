package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppExperienceMode
import com.example.domain.WorkspaceViewMode
import com.example.ui.theme.AppThemeSkin
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.hoodFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hoodflow_app_preferences"
)

data class AppPreferencesSnapshot(
    val themeSkin: AppThemeSkin = AppThemeSkin.ROYAL_NAVY_GOLD,
    val experienceMode: AppExperienceMode = AppExperienceMode.CONSULTANT,
    val workspaceViewMode: WorkspaceViewMode = WorkspaceViewMode.SCROLL_DOWN,
    val lastActiveProjectId: String? = null,
    val offlineSuperUsername: String = DEFAULT_SUPER_USER,
    val hasCustomSuperPin: Boolean = false
) {
    companion object {
        const val DEFAULT_SUPER_USER = "superadmin"
        const val DEFAULT_SUPER_PIN = "2026"
    }
}

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_SKIN = stringPreferencesKey("theme_skin")
        val EXPERIENCE_MODE = stringPreferencesKey("experience_mode")
        val WORKSPACE_VIEW_MODE = stringPreferencesKey("workspace_view_mode")
        val LAST_PROJECT_ID = stringPreferencesKey("last_active_project_id")
        val SUPER_USER_NAME = stringPreferencesKey("offline_super_username")
        val SUPER_USER_PIN_HASH = stringPreferencesKey("offline_super_pin_hash")
    }

    val preferencesFlow: Flow<AppPreferencesSnapshot> = context.hoodFlowDataStore.data.map { prefs ->
        val skin = AppThemeSkin.entries.firstOrNull { it.name == prefs[Keys.THEME_SKIN] }
            ?: AppThemeSkin.ROYAL_NAVY_GOLD
        val expMode = AppExperienceMode.entries.firstOrNull { it.name == prefs[Keys.EXPERIENCE_MODE] }
            ?: AppExperienceMode.CONSULTANT
        val viewMode = WorkspaceViewMode.entries.firstOrNull { it.name == prefs[Keys.WORKSPACE_VIEW_MODE] }
            ?: WorkspaceViewMode.SCROLL_DOWN
        AppPreferencesSnapshot(
            themeSkin = skin,
            experienceMode = expMode,
            workspaceViewMode = viewMode,
            lastActiveProjectId = prefs[Keys.LAST_PROJECT_ID],
            offlineSuperUsername = prefs[Keys.SUPER_USER_NAME]
                ?: AppPreferencesSnapshot.DEFAULT_SUPER_USER,
            hasCustomSuperPin = prefs[Keys.SUPER_USER_PIN_HASH] != null
        )
    }

    suspend fun saveThemeSkin(skin: AppThemeSkin) {
        context.hoodFlowDataStore.edit { it[Keys.THEME_SKIN] = skin.name }
    }

    suspend fun saveExperienceMode(mode: AppExperienceMode) {
        context.hoodFlowDataStore.edit { it[Keys.EXPERIENCE_MODE] = mode.name }
    }

    suspend fun saveWorkspaceViewMode(mode: WorkspaceViewMode) {
        context.hoodFlowDataStore.edit { it[Keys.WORKSPACE_VIEW_MODE] = mode.name }
    }

    suspend fun saveLastActiveProjectId(projectId: String?) {
        context.hoodFlowDataStore.edit { prefs ->
            if (projectId == null) {
                prefs.remove(Keys.LAST_PROJECT_ID)
            } else {
                prefs[Keys.LAST_PROJECT_ID] = projectId
            }
        }
    }

    suspend fun verifyOfflineSuperUser(username: String, pin: String): Boolean {
        val prefs = context.hoodFlowDataStore.data.first()
        val storedUser = (prefs[Keys.SUPER_USER_NAME] ?: AppPreferencesSnapshot.DEFAULT_SUPER_USER)
            .trim()
            .lowercase(Locale.US)
        val expectedHash = prefs[Keys.SUPER_USER_PIN_HASH]
            ?: sha256(AppPreferencesSnapshot.DEFAULT_SUPER_PIN)
        return username.trim().lowercase(Locale.US) == storedUser &&
            sha256(pin.trim()) == expectedHash
    }

    suspend fun updateOfflineSuperUserCredentials(newUsername: String, newPin: String) {
        val cleanUser = newUsername.trim().ifBlank { AppPreferencesSnapshot.DEFAULT_SUPER_USER }
        val cleanPin = newPin.trim().ifBlank { AppPreferencesSnapshot.DEFAULT_SUPER_PIN }
        context.hoodFlowDataStore.edit { prefs ->
            prefs[Keys.SUPER_USER_NAME] = cleanUser
            prefs[Keys.SUPER_USER_PIN_HASH] = sha256(cleanPin)
        }
    }

    companion object {
        fun sha256(value: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}

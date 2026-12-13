package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.card.BirthdayCardConfig
import com.example.ui.card.DEFAULT_APP_SHARE_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.sunnyQuantDataStore by preferencesDataStore(name = "sunny_quant_prefs")

class UserPrefsRepository(private val context: Context) {

    private object Keys {
        val SUNNY_PHOTO_PATH = stringPreferencesKey("sunny_photo_path")
        val COMPLETED_PLAYBOOK_STEPS = stringSetPreferencesKey("completed_playbook_steps")
        val CARD_RECIPIENT_NAME = stringPreferencesKey("card_recipient_name")
        val CARD_BIRTHDAY_DATE = stringPreferencesKey("card_birthday_date")
        val CARD_CUSTOM_NOTE = stringPreferencesKey("card_custom_note")
        val CARD_ATTACHED_APP_URL = stringPreferencesKey("card_attached_app_url")
    }

    val sunnyPhotoPath: Flow<String?> = context.sunnyQuantDataStore.data.map { prefs ->
        val path = prefs[Keys.SUNNY_PHOTO_PATH]
        if (!path.isNullOrBlank() && File(path).exists()) path else null
    }

    val completedPlaybookSteps: Flow<Set<Int>> = context.sunnyQuantDataStore.data.map { prefs ->
        prefs[Keys.COMPLETED_PLAYBOOK_STEPS]
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    val birthdayCardConfig: Flow<BirthdayCardConfig> = context.sunnyQuantDataStore.data.map { prefs ->
        BirthdayCardConfig(
            recipientName = prefs[Keys.CARD_RECIPIENT_NAME]?.ifBlank { "SUNNY" } ?: "SUNNY",
            birthdayDate = prefs[Keys.CARD_BIRTHDAY_DATE]?.ifBlank { "DECEMBER 14" } ?: "DECEMBER 14",
            customNote = prefs[Keys.CARD_CUSTOM_NOTE]?.ifBlank {
                "To a disciplined trader — may your setups be clean, your risk tight, and your wins consistent."
            } ?: "To a disciplined trader — may your setups be clean, your risk tight, and your wins consistent.",
            attachedAppUrl = prefs[Keys.CARD_ATTACHED_APP_URL]?.ifBlank { DEFAULT_APP_SHARE_URL }
                ?: DEFAULT_APP_SHARE_URL
        )
    }

    /**
     * Copies the user-selected Photo Picker URI into internal app storage so Sunny's portrait
     * persists across restarts without requiring any broad external storage permissions.
     */
    suspend fun saveSunnyPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val targetFile = File(context.filesDir, "sunny_portrait_${System.currentTimeMillis()}.jpg")
            // Remove older portrait files to keep storage tidy
            context.filesDir.listFiles { f -> f.name.startsWith("sunny_portrait_") }
                ?.forEach { it.delete() }

            context.contentResolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            context.sunnyQuantDataStore.edit { prefs ->
                prefs[Keys.SUNNY_PHOTO_PATH] = targetFile.absolutePath
            }
            targetFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveBirthdayCardConfig(config: BirthdayCardConfig) {
        context.sunnyQuantDataStore.edit { prefs ->
            prefs[Keys.CARD_RECIPIENT_NAME] = config.recipientName.trim().ifBlank { "SUNNY" }
            prefs[Keys.CARD_BIRTHDAY_DATE] = config.birthdayDate.trim().ifBlank { "DECEMBER 14" }
            prefs[Keys.CARD_CUSTOM_NOTE] = config.customNote.trim()
            prefs[Keys.CARD_ATTACHED_APP_URL] = config.attachedAppUrl.trim().ifBlank { DEFAULT_APP_SHARE_URL }
        }
    }

    suspend fun togglePlaybookStep(stepId: Int) {
        context.sunnyQuantDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_PLAYBOOK_STEPS]?.toMutableSet() ?: mutableSetOf()
            val key = stepId.toString()
            if (current.contains(key)) current.remove(key) else current.add(key)
            prefs[Keys.COMPLETED_PLAYBOOK_STEPS] = current
        }
    }
}

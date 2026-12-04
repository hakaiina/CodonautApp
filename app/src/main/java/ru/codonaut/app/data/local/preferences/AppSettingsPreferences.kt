package ru.codonaut.app.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "codonaut_app_settings")

enum class LessonTextSize(val factor: Float, val label: String) {
    SMALL(0.9f, "Маленький"), MEDIUM(1f, "Средний"), LARGE(1.15f, "Крупный");

    companion object {
        fun fromStored(value: String?): LessonTextSize = entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

enum class AppThemeMode(val label: String) {
    LIGHT("Светлая"), DARK("Тёмная"), SYSTEM("Как в системе");

    companion object {
        fun fromStored(value: String?): AppThemeMode = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

class AppSettingsPreferences(context: Context) {
    private val store = context.applicationContext.appSettingsDataStore
    private val textSizeKey = stringPreferencesKey("lesson_text_size")
    private val confirmExitKey = booleanPreferencesKey("confirm_lesson_exit")
    private val themeModeKey = stringPreferencesKey("app_theme_mode")

    val lessonTextSize: Flow<LessonTextSize> = store.data.map { LessonTextSize.fromStored(it[textSizeKey]) }
    val confirmLessonExit: Flow<Boolean> = store.data.map { it[confirmExitKey] ?: true }
    val themeMode: Flow<AppThemeMode> = store.data.map { AppThemeMode.fromStored(it[themeModeKey]) }

    suspend fun setLessonTextSize(value: LessonTextSize) { store.edit { it[textSizeKey] = value.name } }
    suspend fun setConfirmLessonExit(value: Boolean) { store.edit { it[confirmExitKey] = value } }
    suspend fun setThemeMode(value: AppThemeMode) { store.edit { it[themeModeKey] = value.name } }
}

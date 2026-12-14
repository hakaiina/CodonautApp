package ru.codonaut.app.features.progress

import ru.codonaut.app.domain.model.ProgrammingLanguage

// ProgressUiState описывает данные экрана и статистику языка. Содержит склонение слова «урок»

data class ProgressUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val totalXp: Long = 0,
    val level: Long = 1,
    val xpIntoLevel: Long = 0,
    val levelProgress: Float = 0f,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val solvedTasks: Int = 0,
    val languages: List<LanguageProgressUiModel> = emptyList(),
    val nextAvailableLanguage: ProgrammingLanguage? = null
) {
    val allLessonsCompleted: Boolean
        get() = totalLessons > 0 && completedLessons >= totalLessons

    val hasProgress: Boolean
        get() = completedLessons > 0 || solvedTasks > 0 || totalXp > 0
}

data class LanguageProgressUiModel(
    val language: ProgrammingLanguage,
    val completedLessons: Int,
    val totalLessons: Int,
    val xp: Long
) {
    val fraction: Float
        get() = if (totalLessons <= 0) 0f else completedLessons.toFloat() / totalLessons
}

internal fun russianLessonWord(count: Int): String {
    val lastTwoDigits = count % 100
    val lastDigit = count % 10
    return when {
        lastTwoDigits in 11..14 -> "уроков"
        lastDigit == 1 -> "урок"
        lastDigit in 2..4 -> "урока"
        else -> "уроков"
    }
}

package ru.codonaut.app.features.home

import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.usecase.RecommendationKind

// HomeUiState хранит данные карточек и вспомогательный расчёт доли пройденных уроков

data class HomeUiState(
    val isLoading: Boolean = true,
    val profileId: String? = null,
    val selectedLanguages: List<ProgrammingLanguage> = emptyList(),
    val languageProgress: Map<ProgrammingLanguage, LanguageLessonProgress> = emptyMap(),
    val totalXp: Long = 0,
    val levelTitle: String? = null,
    val levelProgress: Float? = null,
    val levelProgressLabel: String? = null,
    val currentLesson: CurrentLessonUiModel? = null,
    val recommendation: RecommendationUiModel? = null
)

data class LanguageLessonProgress(
    val completedLessons: Int,
    val totalLessons: Int
) {
    val fraction: Float
        get() = if (totalLessons <= 0) 0f else completedLessons.toFloat() / totalLessons
}

internal fun calculateLanguageLessonProgress(
    courseLessonIds: Collection<String>,
    completedLessonIds: Collection<String>
): LanguageLessonProgress {
    val lessonIds = courseLessonIds.toSet()
    return LanguageLessonProgress(
        completedLessons = (lessonIds intersect completedLessonIds.toSet()).size,
        totalLessons = lessonIds.size
    )
}

data class CurrentLessonUiModel(
    val language: ProgrammingLanguage,
    val lessonNumber: Int,
    val topic: String,
    val lessonId: String
)

data class RecommendationUiModel(
    val kind: RecommendationKind,
    val language: ProgrammingLanguage?,
    val topic: String?,
    val lessonId: String?,
    val description: String
)

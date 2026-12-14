package ru.codonaut.app.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import ru.codonaut.app.CodonautApplication
import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.usecase.LessonAccessRules
import ru.codonaut.app.domain.usecase.LearningProgressRules

// HomeViewModel Собирает XP, прогресс языков, текущий урок и рекомендацию для активного профиля

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    activeProfileId: kotlinx.coroutines.flow.Flow<String?>,
    private val profileRepository: ru.codonaut.app.domain.repository.ProfileRepository,
    private val selectedLanguageRepository: ru.codonaut.app.domain.repository.SelectedLanguageRepository,
    private val lessonProgressDao: ru.codonaut.app.data.local.dao.LessonProgressDao,
    private val lessonRunDao: ru.codonaut.app.data.local.dao.LessonRunDao,
    private val taskAttemptDao: ru.codonaut.app.data.local.dao.TaskAttemptDao,
    private val courseRepository: ru.codonaut.app.data.repository.AssetCourseContentRepository
) : ViewModel() {

    val uiState = activeProfileId
        .flatMapLatest { profileId ->
            if (profileId.isNullOrBlank()) {
                flowOf(HomeUiState(isLoading = false))
            } else {
                combine(
                    profileRepository.observeById(profileId),
                    selectedLanguageRepository.observeSelectedLanguageIds(profileId),
                    lessonProgressDao.observeTotalXp(profileId),
                    lessonProgressDao.observeForProfile(profileId),
                    combine(
                        lessonRunDao.observeForProfile(profileId),
                        taskAttemptDao.observeForProfile(profileId)
                    ) { runs, attempts -> runs to attempts }
                ) { profile, languageIds, totalXp, progress, learningHistory ->
                    HomeInputs(
                        HomeUiState(
                            isLoading = false,
                            profileId = profile?.profileId,
                            selectedLanguages = languageIds.mapNotNull(ProgrammingLanguage::fromId),
                            totalXp = totalXp.coerceAtLeast(0)
                        ),
                        progress, learningHistory.first, learningHistory.second
                    )
                }.mapLatest { inputs ->
                    val base = inputs.state
                    val completedIds = inputs.progress.filter { it.completedAt != null }.map { it.lessonId }.toSet()
                    val selectedIds = base.selectedLanguages
                    val courseData = withContext(Dispatchers.IO) {
                        selectedIds.mapNotNull { language ->
                            val lessons = courseRepository.getLessons(language.id)
                            if (lessons.isEmpty()) null else language to lessons
                        }
                    }
                    val languageProgress = courseData.associate { (language, lessons) ->
                        language to calculateLanguageLessonProgress(
                            courseLessonIds = lessons.map { it.id },
                            completedLessonIds = completedIds
                        )
                    }
                    val lesson = courseData.asSequence().mapNotNull { (language, lessons) ->
                        LessonAccessRules.firstAvailable(lessons, completedIds)?.let { language to it }
                    }.firstOrNull()
                    val recommendation = ru.codonaut.app.domain.usecase.LearningRecommendationRules.choose(
                        courses = courseData.map { (language, lessons) ->
                            ru.codonaut.app.domain.usecase.RecommendationCourse(language, lessons)
                        },
                        completedLessonIds = completedIds,
                        runs = inputs.runs.map { ru.codonaut.app.domain.usecase.RecommendationRun(it.runId, it.lessonId, it.createdAt) },
                        attempts = inputs.attempts.map {
                            ru.codonaut.app.domain.usecase.RecommendationAttempt(it.runId, it.isCorrect, it.isReinforcement)
                        }
                    )
                    val level = LearningProgressRules.level(base.totalXp)
                    base.copy(
                        languageProgress = languageProgress,
                        currentLesson = lesson?.let { (language, content) ->
                            CurrentLessonUiModel(language, content.order, content.title, content.id)
                        },
                        recommendation = recommendation.toUiModel(),
                        levelTitle = "Уровень ${level.level}",
                        levelProgress = level.progress,
                        levelProgressLabel = "${level.xpIntoLevel} / 150 XP до следующего уровня"
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState()
        )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[
                    ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY
                ] as CodonautApplication
                val container = application.container
                HomeViewModel(
                    activeProfileId = container.sessionRepository.activeProfileId,
                    profileRepository = container.profileRepository,
                    selectedLanguageRepository = container.selectedLanguageRepository,
                    lessonProgressDao = container.database.lessonProgressDao(),
                    lessonRunDao = container.database.lessonRunDao(),
                    taskAttemptDao = container.database.taskAttemptDao(),
                    courseRepository = container.courseContentRepository
                )
            }
        }
    }

    private data class HomeInputs(
        val state: HomeUiState,
        val progress: List<ru.codonaut.app.data.local.entity.LessonProgressEntity>,
        val runs: List<ru.codonaut.app.data.local.entity.LessonRunEntity>,
        val attempts: List<ru.codonaut.app.data.local.entity.TaskAttemptEntity>
    )

    private fun ru.codonaut.app.domain.usecase.LearningRecommendation.toUiModel() =
        RecommendationUiModel(
            kind = kind,
            language = language,
            topic = lesson?.title,
            lessonId = lesson?.id,
            description = when (kind) {
                ru.codonaut.app.domain.usecase.RecommendationKind.REVIEW -> "В последнем прохождении было ошибок: $wrongAnswers. Повтори материал и закрепи знания."
                ru.codonaut.app.domain.usecase.RecommendationKind.CONTINUE -> "Ты успешно освоил предыдущий материал. Пора перейти к следующей теме."
                ru.codonaut.app.domain.usecase.RecommendationKind.START -> "Изучи основные понятия программирования и выполни первые задания."
                ru.codonaut.app.domain.usecase.RecommendationKind.COMPLETE -> "Ты завершил все уроки выбранных направлений. Можешь повторить темы или выбрать другой язык."
                ru.codonaut.app.domain.usecase.RecommendationKind.CHOOSE_LANGUAGE -> "Выбери язык программирования, чтобы начать обучение."
            }
        )
}

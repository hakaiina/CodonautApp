package ru.codonaut.app.features.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import ru.codonaut.app.CodonautApplication
import ru.codonaut.app.data.local.entity.LessonProgressEntity
import ru.codonaut.app.data.local.entity.TaskAttemptEntity
import ru.codonaut.app.data.repository.AssetCourseContentRepository
import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.TaskRole
import ru.codonaut.app.domain.repository.SessionRepository
import ru.codonaut.app.domain.usecase.LessonAccessRules
import ru.codonaut.app.domain.usecase.LearningProgressRules

// ProgressViewModel объединяет данные курсов и Room, считает XP, завершённые уроки и уникальные решённые задания

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    private val sessions: SessionRepository,
    private val lessonProgressDao: ru.codonaut.app.data.local.dao.LessonProgressDao,
    private val taskAttemptDao: ru.codonaut.app.data.local.dao.TaskAttemptDao,
    private val courseRepository: AssetCourseContentRepository
) : ViewModel() {

    val uiState = sessions.activeProfileId.flatMapLatest { profileId ->
        if (profileId.isNullOrBlank()) {
            flowOf(ProgressUiState(isLoading = false, error = "Не удалось определить активный профиль."))
        } else {
            combine(
                lessonProgressDao.observeForProfile(profileId),
                taskAttemptDao.observeForProfile(profileId)
            ) { lessonRows, taskAttempts -> lessonRows to taskAttempts }
                .mapLatest { (lessonRows, taskAttempts) ->
                    try {
                        val courses = withContext(Dispatchers.IO) {
                            ProgrammingLanguage.entries.associateWith { language ->
                                courseRepository.getLessons(language.id)
                            }
                        }
                        calculateProgressState(courses, lessonRows, taskAttempts)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        ProgressUiState(
                            isLoading = false,
                            error = "Не удалось загрузить статистику. Попробуй открыть экран ещё раз."
                        )
                    }
                }
        }
    }.catch {
        emit(ProgressUiState(
            isLoading = false,
            error = "Не удалось загрузить статистику. Попробуй открыть экран ещё раз."
        ))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState()
    )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[
                    ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY
                ] as CodonautApplication
                val container = application.container
                ProgressViewModel(
                    sessions = container.sessionRepository,
                    lessonProgressDao = container.database.lessonProgressDao(),
                    taskAttemptDao = container.database.taskAttemptDao(),
                    courseRepository = container.courseContentRepository
                )
            }
        }
    }
}

internal fun calculateProgressState(
    courses: Map<ProgrammingLanguage, List<LessonContent>>,
    lessonRows: List<LessonProgressEntity>,
    taskAttempts: List<TaskAttemptEntity>
): ProgressUiState {
    require(ProgrammingLanguage.entries.all { !courses[it].isNullOrEmpty() }) {
        "Содержимое одного или нескольких курсов недоступно"
    }

    val lessonLanguage = buildMap {
        courses.forEach { (language, lessons) ->
            lessons.forEach { lesson ->
                require(put(lesson.id, language) == null) { "Идентификатор урока повторяется в курсах" }
            }
        }
    }
    val validCompletedRows = lessonRows
        .asSequence()
        .filter { it.completedAt != null && it.lessonId in lessonLanguage }
        .distinctBy { it.lessonId }
        .toList()
    val completedById = validCompletedRows.associateBy { it.lessonId }
    val totalXp = validCompletedRows.sumOf { it.xpEarned.coerceAtLeast(0).toLong() }
    val level = LearningProgressRules.level(totalXp)
    val languageStats = ProgrammingLanguage.entries.map { language ->
        val lessons = courses.getValue(language)
        val completed = lessons.mapNotNull { completedById[it.id] }
        LanguageProgressUiModel(
            language = language,
            completedLessons = completed.size,
            totalLessons = lessons.map { it.id }.distinct().size,
            xp = completed.sumOf { it.xpEarned.coerceAtLeast(0).toLong() }
        )
    }

    val requiredTaskIds = courses.values.flatten()
        .flatMap { lesson -> lesson.tasks.filter { it.role == TaskRole.REQUIRED }.map { it.id } }
        .toSet()
    val solvedTasks = taskAttempts.asSequence()
        .filter { it.isCorrect && !it.isReinforcement && it.taskId in requiredTaskIds }
        .map { it.taskId }
        .toSet()
    val completedLessonIds = validCompletedRows.map { it.lessonId }.toSet()
    val nextAvailableLanguage = ProgrammingLanguage.entries.firstOrNull { language ->
        LessonAccessRules.firstAvailable(courses.getValue(language), completedLessonIds) != null
    }

    return ProgressUiState(
        isLoading = false,
        totalXp = totalXp,
        level = level.level,
        xpIntoLevel = level.xpIntoLevel,
        levelProgress = level.progress,
        completedLessons = validCompletedRows.size,
        totalLessons = courses.values.sumOf { lessons -> lessons.map { it.id }.distinct().size },
        solvedTasks = solvedTasks.size,
        languages = languageStats,
        nextAvailableLanguage = nextAvailableLanguage
    )
}

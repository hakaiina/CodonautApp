package ru.codonaut.app.features.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.codonaut.app.CodonautApplication
import ru.codonaut.app.data.local.preferences.AppSettingsPreferences
import ru.codonaut.app.data.local.preferences.LessonTextSize
import ru.codonaut.app.data.local.entity.LessonRunEntity
import ru.codonaut.app.data.repository.LocalLearningRepository
import ru.codonaut.app.domain.model.content.AdaptiveDifficulty
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.TaskContent
import ru.codonaut.app.domain.model.content.TaskRole
import ru.codonaut.app.domain.usecase.AdaptiveDifficultyRules
import ru.codonaut.app.domain.usecase.TaskAnswerChecker

// LessonViewModel ведёт урок от теории до завершения, проверяет ответы и выбирает сложность третьего задания

data class LessonUiState(
    val lesson: LessonContent? = null,
    val run: LessonRunEntity? = null,
    val selectedDifficulty: AdaptiveDifficulty? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val answerCorrect: Boolean? = null,
    val answeredTask: TaskContent? = null,
    val explanation: String? = null,
    val xpAwarded: Int = 0,
    val isSubmitting: Boolean = false,
    val completionError: String? = null
)

class LessonViewModel(
    private val languageId: String,
    private val lessonId: String,
    private val sessions: ru.codonaut.app.domain.repository.SessionRepository,
    private val courses: ru.codonaut.app.data.repository.AssetCourseContentRepository,
    private val learning: LocalLearningRepository,
    preferences: AppSettingsPreferences
) : ViewModel() {
    private val mutableState = MutableStateFlow(LessonUiState())
    val uiState = mutableState.asStateFlow()
    val textSize = preferences.lessonTextSize.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LessonTextSize.MEDIUM)
    val confirmLessonExit = preferences.confirmLessonExit.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    init {
        viewModelScope.launch {
            runCatching {
                val profileId = sessions.activeProfileId.first()?.takeIf(String::isNotBlank)
                    ?: error("Не найден активный профиль")
                val lesson = withContext(Dispatchers.IO) { courses.getLesson(languageId, lessonId) }
                    ?: error("Урок недоступен")
                val savedRun = learning.startOrResume(profileId, lessonId)
                val run = if (savedRun.reinforcementPending) learning.continueAfterFeedback(savedRun) else savedRun
                val selectedDifficulty = if (run.taskOrder >= 2) chooseThirdTaskDifficulty(lesson, run) else null
                LessonUiState(lesson = lesson, run = run, selectedDifficulty = selectedDifficulty, isLoading = false)
            }.onSuccess { mutableState.value = it }
                .onFailure { mutableState.value = LessonUiState(isLoading = false, error = "Не удалось открыть урок: ${it.message ?: "ошибка данных"}") }
        }
    }

    val currentTask: TaskContent?
        get() {
            val state = mutableState.value
            val lesson = state.lesson ?: return null
            val run = state.run ?: return null
            if (state.answeredTask != null) return state.answeredTask
            if (run.phase == "REINFORCEMENT") return lesson.tasks.firstOrNull { it.role == TaskRole.REINFORCEMENT }
            val requiredTasks = lesson.tasks.filter { it.role == TaskRole.REQUIRED }.sortedBy { it.order }
            if (run.taskOrder == 2) {
                val difficulty = state.selectedDifficulty ?: AdaptiveDifficulty.MEDIUM
                return AdaptiveDifficultyRules.selectThirdTask(lesson, difficulty)
            }
            return requiredTasks.getOrNull(run.taskOrder)
        }

    fun nextTheory() {
        val state = mutableState.value
        val lesson = state.lesson ?: return
        val run = state.run ?: return
        viewModelScope.launch {
            val nextIndex = run.theoryIndex + 1
            val updated = if (nextIndex >= lesson.theoryBlocks.size) learning.finishTheory(run)
            else learning.saveTheory(run, nextIndex)
            mutableState.value = state.copy(run = updated)
        }
    }

    fun submitAnswer(answer: String) {
        val state = mutableState.value
        val task = currentTask ?: return
        val run = state.run ?: return
        if (state.answerCorrect != null || state.isSubmitting) return
        mutableState.value = state.copy(isSubmitting = true)
        viewModelScope.launch {
            try {
                val correct = TaskAnswerChecker.check(task, answer)
                val reinforcement = run.phase == "REINFORCEMENT"
                val result = learning.submitAnswer(run, task.id, correct, reinforcement,
                    state.lesson!!.tasks.count { it.role == TaskRole.REQUIRED })
                val selectedDifficulty = if (result.run.taskOrder >= 2 && state.selectedDifficulty == null) {
                    chooseThirdTaskDifficulty(state.lesson!!, result.run)
                } else state.selectedDifficulty
                mutableState.value = state.copy(run = result.run, selectedDifficulty = selectedDifficulty,
                    answerCorrect = correct, answeredTask = task,
                    explanation = if (correct) task.correctExplanation else task.incorrectExplanation,
                    xpAwarded = result.xpAwarded, isSubmitting = false)
            } catch (_: Exception) {
                mutableState.value = state.copy(isSubmitting = false,
                    explanation = "Не удалось сохранить ответ. Попробуй ещё раз.")
            }
        }
    }

    fun continueAfterAnswer() {
        val state = mutableState.value
        val run = state.run ?: return
        if (state.isSubmitting) return
        viewModelScope.launch {
            val task = state.answeredTask
            val requiredCount = state.lesson?.tasks?.count { it.role == TaskRole.REQUIRED } ?: 0
            val isFinalCorrectAnswer = state.answerCorrect == true &&
                task?.role == TaskRole.REQUIRED && requiredCount > 0 &&
                run.taskOrder == requiredCount - 1
            if (isFinalCorrectAnswer) {
                mutableState.value = state.copy(isSubmitting = true, completionError = null)
                runCatching { learning.completeLesson(run, requiredCount) }
                    .onSuccess { result ->
                        mutableState.value = state.copy(
                            run = result.run,
                            xpAwarded = result.xpAwarded,
                            answerCorrect = null,
                            answeredTask = null,
                            explanation = null,
                            isSubmitting = false,
                            completionError = null
                        )
                    }
                    .onFailure {
                        mutableState.value = mutableState.value.copy(
                            isSubmitting = false,
                            completionError = "Не удалось сохранить завершение урока. Нажми «Продолжить», чтобы повторить попытку."
                        )
                    }
            } else {
                runCatching { learning.continueAfterFeedback(run) }
                    .onSuccess { updated -> mutableState.value = state.copy(run = updated,
                        answerCorrect = null, answeredTask = null, explanation = null,
                        xpAwarded = 0, isSubmitting = false, completionError = null) }
                    .onFailure {
                        mutableState.value = state.copy(isSubmitting = false,
                            completionError = "Не удалось сохранить прогресс. Нажми «Продолжить», чтобы повторить попытку.")
                    }
            }
        }
    }

    private suspend fun chooseThirdTaskDifficulty(lesson: LessonContent, run: LessonRunEntity): AdaptiveDifficulty {
        val firstTasks = lesson.tasks.filter { it.role == TaskRole.REQUIRED }
            .sortedBy { it.order }
            .take(2)
        if (firstTasks.size < 2) return AdaptiveDifficulty.MEDIUM

        val firstTaskIds = firstTasks.map { it.id }
        val attempts = learning.getAttemptsForTasksInRun(run.profileId, run.runId, firstTaskIds)
        val answeredTaskCount = firstTaskIds.count { taskId -> attempts.any { it.taskId == taskId } }
        val incorrectAttempts = if (answeredTaskCount == firstTaskIds.size) {
            attempts.count { !it.isCorrect && !it.isReinforcement }
        } else null
        return AdaptiveDifficultyRules.choose(incorrectAttempts, answeredTaskCount)
    }

    companion object {
        fun factory(languageId: String, lessonId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CodonautApplication
                LessonViewModel(languageId, lessonId, app.container.sessionRepository,
                    app.container.courseContentRepository, app.container.learningRepository,
                    app.container.appSettingsPreferences)
            }
        }
    }
}

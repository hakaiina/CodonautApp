package ru.codonaut.app.features.profile

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.codonaut.app.CodonautApplication
import ru.codonaut.app.data.local.entity.LessonProgressEntity
import ru.codonaut.app.data.local.entity.TaskAttemptEntity
import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.TaskRole
import ru.codonaut.app.domain.repository.ProfileRepository
import ru.codonaut.app.domain.repository.SessionRepository
import ru.codonaut.app.domain.usecase.LearningProgressRules

// ProfileViewModel	собирает данные профиля, рассчитывает достижения и обрабатывает смену аватара

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val sessions: SessionRepository,
    private val profiles: ProfileRepository,
    private val lessonProgressDao: ru.codonaut.app.data.local.dao.LessonProgressDao,
    private val taskAttemptDao: ru.codonaut.app.data.local.dao.TaskAttemptDao,
    private val courseRepository: ru.codonaut.app.data.repository.AssetCourseContentRepository,
    private val avatarStorage: ru.codonaut.app.data.local.ProfileAvatarStorage,
    private val contentResolver: ContentResolver
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    private val profileState = sessions.activeProfileId.flatMapLatest { profileId ->
        if (profileId.isNullOrBlank()) {
            flowOf(ProfileUiState(isLoading = false))
        } else {
            flow {
                emit(ProfileUiState(isLoading = true, profileId = profileId))
                emitAllForProfile(profileId)
            }
        }
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(ProfileUiState(isLoading = false, message = "Не удалось загрузить профиль"))
    }

    val uiState = combine(profileState, message) { state, text -> state.copy(message = text ?: state.message) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private suspend fun kotlinx.coroutines.flow.FlowCollector<ProfileUiState>.emitAllForProfile(profileId: String) {
        val profileFlow = profiles.observeById(profileId)
        combine(
            profileFlow,
            lessonProgressDao.observeForProfile(profileId),
            taskAttemptDao.observeForProfile(profileId)
        ) { profile, progress, attempts -> ProfileInputs(profile, progress, attempts) }
            .mapLatest { inputs ->
                val courses = withContext(Dispatchers.IO) {
                    ProgrammingLanguage.entries.associateWith { courseRepository.getLessons(it.id) }
                }
                calculateProfileState(profileId, inputs.profile, inputs.progress, inputs.attempts, courses)
            }
            .collect { emit(it) }
    }

    fun selectAvatar(uri: Uri) {
        val profileId = uiState.value.profileId ?: return
        val previousPath = uiState.value.avatarPath
        viewModelScope.launch {
            var importedPath: String? = null
            try {
                val savedPath = withContext(Dispatchers.IO) {
                    avatarStorage.import(contentResolver, uri, profileId)
                }
                importedPath = savedPath
                if (!profiles.updateAvatarPath(profileId, savedPath)) {
                    withContext(Dispatchers.IO) { avatarStorage.delete(savedPath) }
                    message.value = "Не удалось обновить профиль. Попробуй ещё раз."
                    return@launch
                }
                if (previousPath != savedPath) {
                    withContext(Dispatchers.IO) {
                        runCatching { avatarStorage.delete(previousPath) }
                    }
                }
                message.value = null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                withContext(Dispatchers.IO) { avatarStorage.delete(importedPath) }
                message.value = "Не удалось сохранить фото. Проверь, что выбранный файл — изображение, и попробуй ещё раз."
            }
        }
    }

    fun resetAvatar() {
        val current = uiState.value
        val profileId = current.profileId ?: return
        val oldPath = current.avatarPath ?: return
        viewModelScope.launch {
            try {
                if (profiles.updateAvatarPath(profileId, null)) {
                    withContext(Dispatchers.IO) { avatarStorage.delete(oldPath) }
                    message.value = null
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message.value = "Не удалось сбросить аватар. Попробуй ещё раз."
            }
        }
    }

    fun dismissMessage() { message.value = null }

    private data class ProfileInputs(
        val profile: ru.codonaut.app.domain.model.UserProfile?,
        val progress: List<LessonProgressEntity>,
        val attempts: List<TaskAttemptEntity>
    )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CodonautApplication
                val container = app.container
                ProfileViewModel(
                    sessions = container.sessionRepository,
                    profiles = container.profileRepository,
                    lessonProgressDao = container.database.lessonProgressDao(),
                    taskAttemptDao = container.database.taskAttemptDao(),
                    courseRepository = container.courseContentRepository,
                    avatarStorage = container.profileAvatarStorage,
                    contentResolver = app.applicationContext.contentResolver
                )
            }
        }
    }
}

internal fun calculateProfileState(
    profileId: String,
    profile: ru.codonaut.app.domain.model.UserProfile?,
    progress: List<LessonProgressEntity>,
    attempts: List<TaskAttemptEntity>,
    courses: Map<ProgrammingLanguage, List<LessonContent>>
): ProfileUiState {
    val lessonLanguages = buildMap<String, ProgrammingLanguage> {
        courses.forEach { (language, lessons) -> lessons.forEach { put(it.id, language) } }
    }
    val completed = progress.asSequence()
        .filter { it.profileId == profileId && it.completedAt != null && it.lessonId in lessonLanguages }
        .distinctBy { it.lessonId }
        .toList()
    val xp = completed.sumOf { it.xpEarned.coerceAtLeast(0).toLong() }
    val completedIds = completed.map { it.lessonId }.toSet()
    val completedLanguageCount = completedIds.mapNotNull(lessonLanguages::get).distinct().size
    val requiredTaskOrder = courses.values.flatten().associate { lesson ->
        lesson.id to lesson.tasks.filter { it.role == TaskRole.REQUIRED }.sortedBy { it.order }.map { it.id }
    }
    val requiredTaskIds = requiredTaskOrder.values.flatten().toSet()
    val hasAccuracy = attempts.asSequence()
        .filter { it.profileId == profileId && !it.isReinforcement && it.taskId in requiredTaskIds && it.runId != null }
        .groupBy { it.runId }
        .values.any { runAttempts -> hasThreeConsecutiveCorrect(runAttempts, requiredTaskOrder) }
    val earned = listOf(completed.isNotEmpty(), completedLanguageCount >= 2, hasAccuracy)
    val level = LearningProgressRules.level(xp)
    val base = defaultAchievements()
    return ProfileUiState(
        isLoading = false,
        profileId = profileId,
        displayName = profile?.nickname?.takeIf { it.isNotBlank() } ?: "Космонавт",
        isGuest = profile?.authUid == null,
        avatarPath = profile?.avatarPath,
        totalXp = xp,
        level = level.level,
        achievements = base.mapIndexed { index, achievement -> achievement.copy(isEarned = earned[index]) }
    )
}

private fun hasThreeConsecutiveCorrect(
    attempts: List<TaskAttemptEntity>,
    requiredTaskOrder: Map<String, List<String>>
): Boolean {
    val taskOrder = requiredTaskOrder.values.firstOrNull { tasks -> attempts.any { it.taskId in tasks } } ?: return false
    val taskIndex = taskOrder.withIndex().associate { it.value to it.index }
    var streak = 0
    var lastCorrectIndex = -2
    for (attempt in attempts.sortedBy { it.answeredAt }) {
        val index = taskIndex[attempt.taskId] ?: continue
        if (!attempt.isCorrect) {
            streak = 0
            lastCorrectIndex = -2
            continue
        }
        streak = if (index == lastCorrectIndex + 1) streak + 1 else 1
        lastCorrectIndex = index
        if (streak >= 3) return true
    }
    return false
}

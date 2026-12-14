package ru.codonaut.app.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.codonaut.app.CodonautApplication
import ru.codonaut.app.data.local.preferences.AppSettingsPreferences
import ru.codonaut.app.data.local.preferences.AppThemeMode
import ru.codonaut.app.data.local.preferences.LessonTextSize
import ru.codonaut.app.domain.repository.AuthRepository
import ru.codonaut.app.domain.repository.ProfileRepository
import ru.codonaut.app.domain.repository.SelectedLanguageRepository
import ru.codonaut.app.domain.repository.SessionRepository
import ru.codonaut.app.domain.usecase.AccountSessionCoordinator

// SettingsUiState загружает и сохраняет настройки, обновляет выбранные языки и выполняет выход

data class SettingsUiState(
    val isLoading: Boolean = true,
    val isGuest: Boolean? = null,
    val email: String? = null,
    val selectedLanguages: Set<String> = emptySet(),
    val textSize: LessonTextSize = LessonTextSize.MEDIUM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val confirmLessonExit: Boolean = true,
    val isSigningOut: Boolean = false,
    val errorMessage: String? = null
)

sealed interface SettingsEvent { data object SignedOut : SettingsEvent }

class SettingsViewModel(
    private val accountSessionCoordinator: AccountSessionCoordinator,
    private val authRepository: AuthRepository,
    private val sessions: SessionRepository,
    profiles: ProfileRepository,
    private val languages: SelectedLanguageRepository,
    private val preferences: AppSettingsPreferences
) : ViewModel() {
    private val signingOut = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val eventsFlow = MutableSharedFlow<SettingsEvent>()
    val events = eventsFlow.asSharedFlow()
    private val profileInfo = sessions.activeProfileId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(Triple(true, true, emptySet<String>()))
        else combine(
            profiles.observeById(id),
            languages.observeSelectedLanguageIds(id)
        ) { profile, ids -> Triple(false, profile?.authUid == null, ids.toSet()) }
    }.catch { cause ->
        if (cause is CancellationException) throw cause
        emit(Triple(false, true, emptySet()))
    }
    private val settingsState = combine(
        combine(preferences.lessonTextSize, preferences.confirmLessonExit) { size, confirm -> size to confirm },
        preferences.themeMode
    ) { settings, themeMode -> Triple(settings.first, settings.second, themeMode) }

    val uiState = combine(profileInfo, settingsState, signingOut, error) { profile, settings, isSigningOut, message ->
        SettingsUiState(
            isLoading = profile.first,
            isGuest = if (profile.first) null else profile.second,
            email = authRepository.getCurrentUser()?.email,
            selectedLanguages = profile.third,
            textSize = settings.first,
            themeMode = settings.third,
            confirmLessonExit = settings.second,
            isSigningOut = isSigningOut,
            errorMessage = message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun saveLanguages(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                val profileId = activeProfileId() ?: return@launch
                languages.saveSelectedLanguageIds(profileId, ids)
            } catch (cause: CancellationException) { throw cause }
            catch (_: Exception) { error.value = "Не удалось сохранить языки. Попробуй ещё раз." }
        }
    }

    private suspend fun activeProfileId(): String? = sessions.getActiveProfile()?.profileId

    fun setTextSize(size: LessonTextSize) { viewModelScope.launch { preferences.setLessonTextSize(size) } }
    fun setThemeMode(mode: AppThemeMode) { viewModelScope.launch { preferences.setThemeMode(mode) } }
    fun setConfirmLessonExit(value: Boolean) { viewModelScope.launch { preferences.setConfirmLessonExit(value) } }

    fun signOut() {
        if (uiState.value.isGuest != false || signingOut.value) return
        viewModelScope.launch {
            signingOut.value = true; error.value = null
            try { accountSessionCoordinator.signOut(); eventsFlow.emit(SettingsEvent.SignedOut) }
            catch (cause: CancellationException) { throw cause }
            catch (_: Exception) { error.value = "Не удалось выйти из аккаунта. Попробуй ещё раз." }
            finally { signingOut.value = false }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CodonautApplication
                val c = app.container
                SettingsViewModel(c.accountSessionCoordinator, c.authRepository, c.sessionRepository,
                    c.profileRepository, c.selectedLanguageRepository, c.appSettingsPreferences)
            }
        }
    }
}

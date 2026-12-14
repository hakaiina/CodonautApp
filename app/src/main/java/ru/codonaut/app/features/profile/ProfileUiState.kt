package ru.codonaut.app.features.profile

// ProfileUiState описывает состояние профиля и модели достижений

data class ProfileUiState(
    val isLoading: Boolean = true,
    val profileId: String? = null,
    val displayName: String = "Космонавт",
    val isGuest: Boolean = true,
    val avatarPath: String? = null,
    val totalXp: Long = 0,
    val level: Long = 1,
    val achievements: List<ProfileAchievement> = defaultAchievements(),
    val message: String? = null
)

data class ProfileAchievement(
    val id: String,
    val title: String,
    val description: String,
    val condition: String,
    val iconRes: Int,
    val isEarned: Boolean
)

internal fun defaultAchievements(): List<ProfileAchievement> = listOf(
    ProfileAchievement("first_step", "Первый шаг", "За старт обучения", "Заверши первый урок", ru.codonaut.app.R.drawable.start_learning_achievment, false),
    ProfileAchievement("researcher", "Исследователь", "За новый язык", "Заверши уроки на двух языках", ru.codonaut.app.R.drawable.researcher_achievment, false),
    ProfileAchievement("accuracy", "Точность", "За серию ответов", "Реши три обязательных задания подряд без ошибок", ru.codonaut.app.R.drawable.accuracy_achievmnent, false)
)

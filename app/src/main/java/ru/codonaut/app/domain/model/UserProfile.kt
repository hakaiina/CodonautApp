package ru.codonaut.app.domain.model

// UserProfile модель локального профиля с ником, аватаром и привязкой к аккаунту

data class UserProfile(
    val profileId: String,
    val authUid: String?,
    val nickname: String?,
    val createdAt: Long,
    val avatarPath: String? = null
)

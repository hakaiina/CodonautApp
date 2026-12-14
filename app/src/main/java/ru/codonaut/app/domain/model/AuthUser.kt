package ru.codonaut.app.domain.model

// AuthUser модель авторизованного пользователя с UID, почтой и статусом подтверждения.

data class AuthUser (
    val uid: String,
    val email: String?,
    val isEmailVerified: Boolean
)
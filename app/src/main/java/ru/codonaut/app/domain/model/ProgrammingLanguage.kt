package ru.codonaut.app.domain.model

// ProgrammingLanguage перечисляет Python, JavaScript и Java и задаёт их постоянные идентификаторы

enum class ProgrammingLanguage(
    val id: String,
    val displayName: String
) {
    PYTHON("python", "Python"),
    JAVASCRIPT("javascript", "JavaScript"),
    JAVA("java", "Java");

    companion object {
        fun fromId(id: String): ProgrammingLanguage? =
            entries.firstOrNull { it.id == id }
    }
}

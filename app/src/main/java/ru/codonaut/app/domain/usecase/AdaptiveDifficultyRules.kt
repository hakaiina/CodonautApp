package ru.codonaut.app.domain.usecase

import ru.codonaut.app.domain.model.content.AdaptiveDifficulty
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.TaskContent
import ru.codonaut.app.domain.model.content.TaskRole

// AdaptiveDifficultyRules выбирает сложность третьего задания
// по ошибкам в первых двух и находит нужный вариант в уроке

object AdaptiveDifficultyRules {
    fun choose(incorrectAttempts: Int?, answeredFirstTasks: Int): AdaptiveDifficulty {
        if (incorrectAttempts == null || answeredFirstTasks < 2) return AdaptiveDifficulty.MEDIUM
        return when {
            incorrectAttempts <= 0 -> AdaptiveDifficulty.HARD
            incorrectAttempts == 1 -> AdaptiveDifficulty.MEDIUM
            else -> AdaptiveDifficulty.EASY
        }
    }

    fun selectThirdTask(lesson: LessonContent, difficulty: AdaptiveDifficulty): TaskContent? {
        if (difficulty != AdaptiveDifficulty.MEDIUM) {
            lesson.tasks.firstOrNull {
                it.role == TaskRole.ADAPTIVE_VARIANT && it.adaptiveDifficulty == difficulty
            }?.let { return it }
        }
        return lesson.tasks
            .filter { it.role == TaskRole.REQUIRED }
            .sortedBy { it.order }
            .getOrNull(2)
    }
}

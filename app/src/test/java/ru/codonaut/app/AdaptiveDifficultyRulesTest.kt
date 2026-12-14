package ru.codonaut.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import ru.codonaut.app.domain.model.content.AdaptiveDifficulty
import ru.codonaut.app.domain.model.content.CodeComparisonMode
import ru.codonaut.app.domain.model.content.CodeCompletionTaskContent
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.TaskRole
import ru.codonaut.app.domain.usecase.AdaptiveDifficultyRules

class AdaptiveDifficultyRulesTest {
    @Test fun noIncorrectAttemptsSelectsHard() {
        assertEquals(AdaptiveDifficulty.HARD, AdaptiveDifficultyRules.choose(0, answeredFirstTasks = 2))
    }

    @Test fun oneIncorrectAttemptSelectsMedium() {
        assertEquals(AdaptiveDifficulty.MEDIUM, AdaptiveDifficultyRules.choose(1, answeredFirstTasks = 2))
    }

    @Test fun twoOrMoreIncorrectAttemptsSelectEasy() {
        assertEquals(AdaptiveDifficulty.EASY, AdaptiveDifficultyRules.choose(2, answeredFirstTasks = 2))
        assertEquals(AdaptiveDifficulty.EASY, AdaptiveDifficultyRules.choose(5, answeredFirstTasks = 2))
    }

    @Test fun missingAttemptHistoryOrUnansweredTaskDefaultsToMedium() {
        assertEquals(AdaptiveDifficulty.MEDIUM, AdaptiveDifficultyRules.choose(null, answeredFirstTasks = 2))
        assertEquals(AdaptiveDifficulty.MEDIUM, AdaptiveDifficultyRules.choose(0, answeredFirstTasks = 1))
    }

    @Test fun thirdTaskSelectionReturnsChosenVariantAndSupportsLegacyLessons() {
        val easy = task("easy", TaskRole.ADAPTIVE_VARIANT, AdaptiveDifficulty.EASY)
        val first = task("first", TaskRole.REQUIRED, order = 1)
        val second = task("second", TaskRole.REQUIRED, order = 2)
        val medium = task("medium", TaskRole.REQUIRED, order = 3)
        val hard = task("hard", TaskRole.ADAPTIVE_VARIANT, AdaptiveDifficulty.HARD)
        val fourth = task("fourth", TaskRole.REQUIRED, order = 4)
        val lesson = LessonContent("lesson", 1, "Тема", "Цель", emptyList(), listOf(first, second, easy, medium, hard, fourth))

        assertEquals("easy", AdaptiveDifficultyRules.selectThirdTask(lesson, AdaptiveDifficulty.EASY)?.id)
        assertEquals("medium", AdaptiveDifficultyRules.selectThirdTask(lesson, AdaptiveDifficulty.MEDIUM)?.id)
        assertEquals("hard", AdaptiveDifficultyRules.selectThirdTask(lesson, AdaptiveDifficulty.HARD)?.id)

        val legacyLesson = lesson.copy(tasks = listOf(first, second, medium, fourth))
        assertNotNull(AdaptiveDifficultyRules.selectThirdTask(legacyLesson, AdaptiveDifficulty.HARD))
        assertEquals("medium", AdaptiveDifficultyRules.selectThirdTask(legacyLesson, AdaptiveDifficulty.HARD)?.id)
    }

    private fun task(
        id: String,
        role: TaskRole,
        difficulty: AdaptiveDifficulty? = null,
        order: Int = 3
    ) =
        CodeCompletionTaskContent(
            id = id, order = order, role = role, question = "Заполни пропуск",
            correctExplanation = "Верно", incorrectExplanation = "Попробуй ещё раз",
            codeTemplate = "value = ____", placeholder = null, acceptedAnswers = listOf("1"),
            comparisonMode = CodeComparisonMode.TRIM_OUTER_WHITESPACE,
            adaptiveDifficulty = difficulty
        )
}

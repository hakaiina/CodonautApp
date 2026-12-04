package ru.codonaut.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.codonaut.app.data.local.entity.LessonProgressEntity
import ru.codonaut.app.data.local.entity.TaskAttemptEntity
import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.model.UserProfile
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.SingleChoiceTaskContent
import ru.codonaut.app.domain.model.content.TaskRole
import ru.codonaut.app.features.profile.calculateProfileState

class ProfileAchievementRulesTest {
    private val firstTasks = (1..5).map { index ->
        SingleChoiceTaskContent(
            id = "python.lesson_01.task_0$index",
            order = index,
            role = TaskRole.REQUIRED,
            question = "Question $index",
            correctExplanation = "Correct",
            incorrectExplanation = "Try again",
            options = emptyList(),
            correctOptionId = "answer"
        )
    }

    private val courses = mapOf(
        ProgrammingLanguage.PYTHON to listOf(lesson("python.lesson_01", firstTasks)),
        ProgrammingLanguage.JAVASCRIPT to listOf(lesson("javascript.lesson_01", emptyList())),
        ProgrammingLanguage.JAVA to emptyList()
    )

    @Test
    fun completedLessonsAndRequiredAnswerStreakUnlockAchievements() {
        val progress = listOf(
            LessonProgressEntity("profile", "python.lesson_01", completedAt = 10, xpEarned = 150),
            LessonProgressEntity("profile", "javascript.lesson_01", completedAt = 20, xpEarned = 50)
        )
        val attempts = firstTasks.take(3).mapIndexed { index, task -> attempt(task.id, index.toLong(), true) }

        val state = calculateProfileState("profile", guestProfile(), progress, attempts, courses)

        assertEquals(200L, state.totalXp)
        assertEquals(2L, state.level)
        assertTrue(state.achievements.all { it.isEarned })
    }

    @Test
    fun wrongRequiredAnswerBreaksAccuracyStreak() {
        val attempts = listOf(
            attempt(firstTasks[0].id, 1, true),
            attempt(firstTasks[1].id, 2, true),
            attempt(firstTasks[2].id, 3, false),
            attempt(firstTasks[2].id, 4, true),
            attempt(firstTasks[3].id, 5, true)
        )

        val state = calculateProfileState("profile", guestProfile(), emptyList(), attempts, courses)

        assertFalse(state.achievements.first { it.id == "accuracy" }.isEarned)
        assertFalse(state.achievements.first { it.id == "first_step" }.isEarned)
    }

    @Test
    fun threeCorrectRequiredTasksAfterAnErrorUnlockAccuracy() {
        val attempts = listOf(
            attempt(firstTasks[0].id, 1, true),
            attempt(firstTasks[1].id, 2, false),
            attempt(firstTasks[1].id, 3, true),
            attempt(firstTasks[2].id, 4, true),
            attempt(firstTasks[3].id, 5, true)
        )

        val state = calculateProfileState("profile", guestProfile(), emptyList(), attempts, courses)

        assertTrue(state.achievements.first { it.id == "accuracy" }.isEarned)
    }

    private fun attempt(taskId: String, answeredAt: Long, correct: Boolean) = TaskAttemptEntity(
        attemptId = "attempt-$answeredAt",
        profileId = "profile",
        taskId = taskId,
        isCorrect = correct,
        answeredAt = answeredAt,
        runId = "run"
    )

    private fun lesson(id: String, tasks: List<SingleChoiceTaskContent>) = LessonContent(
        id = id,
        order = 1,
        title = "Lesson",
        objective = "Learn",
        theoryBlocks = emptyList(),
        tasks = tasks
    )

    private fun guestProfile() = UserProfile(
        profileId = "profile",
        authUid = null,
        nickname = null,
        createdAt = 0
    )
}

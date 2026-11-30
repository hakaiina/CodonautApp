package ru.codonaut.app

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.codonaut.app.data.local.entity.LessonProgressEntity
import ru.codonaut.app.data.local.entity.TaskAttemptEntity
import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.model.content.CodeComparisonMode
import ru.codonaut.app.domain.model.content.CodeCompletionTaskContent
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.model.content.TaskRole
import ru.codonaut.app.features.progress.calculateProgressState
import ru.codonaut.app.features.progress.russianLessonWord

class ProgressStatisticsTest {
    private val courses = ProgrammingLanguage.entries.associateWith { language ->
        (1..6).map { order ->
            val lessonId = "${language.id}.lesson_$order"
            LessonContent(
                id = lessonId,
                order = order,
                title = "Урок $order",
                objective = "Цель",
                theoryBlocks = emptyList(),
                tasks = listOf(
                    CodeCompletionTaskContent(
                        id = "$lessonId.task_01",
                        order = 1,
                        role = TaskRole.REQUIRED,
                        question = "Вставь ответ",
                        correctExplanation = "Верно",
                        incorrectExplanation = "Попробуй ещё",
                        codeTemplate = "answer = ____",
                        placeholder = null,
                        acceptedAnswers = listOf("1"),
                        comparisonMode = CodeComparisonMode.TRIM_OUTER_WHITESPACE
                    )
                )
            )
        }
    }

    @Test
    fun calculatesCompletedLessonsAndXpPerLanguageAndOverall() {
        val pythonIds = courses.getValue(ProgrammingLanguage.PYTHON).take(3).map { it.id }
        val rows = pythonIds.mapIndexed { index, id ->
            LessonProgressEntity("profile", id, completedAt = index.toLong() + 1, xpEarned = 50)
        } + LessonProgressEntity("profile", "python.lesson_04", completedAt = null, xpEarned = 0)

        val state = calculateProgressState(courses, rows, emptyList())

        assertEquals(3, state.completedLessons)
        assertEquals(18, state.totalLessons)
        assertEquals(150L, state.totalXp)
        assertEquals(2L, state.level)
        assertEquals(0f, state.levelProgress)
        assertEquals(3, state.languages.first { it.language == ProgrammingLanguage.PYTHON }.completedLessons)
        assertEquals(150L, state.languages.first { it.language == ProgrammingLanguage.PYTHON }.xp)
        assertEquals(0, state.languages.first { it.language == ProgrammingLanguage.JAVA }.completedLessons)
    }

    @Test
    fun progressBarsUseActualCourseSizeAtZeroOneAndSixCompletions() {
        val pythonLessons = courses.getValue(ProgrammingLanguage.PYTHON)
        val zero = calculateProgressState(courses, emptyList(), emptyList())
        assertEquals(0f, zero.languages.first { it.language == ProgrammingLanguage.PYTHON }.fraction)

        val one = calculateProgressState(
            courses,
            listOf(LessonProgressEntity("profile", pythonLessons[0].id, 10, 50)),
            emptyList()
        )
        assertEquals(1f / 6f, one.languages.first { it.language == ProgrammingLanguage.PYTHON }.fraction, 0.0001f)

        val allPythonLessons = calculateProgressState(
            courses,
            pythonLessons.mapIndexed { index, lesson ->
                LessonProgressEntity("profile", lesson.id, index.toLong() + 1, 50)
            },
            emptyList()
        )
        assertEquals(1f, allPythonLessons.languages.first { it.language == ProgrammingLanguage.PYTHON }.fraction)
        assertEquals(300L, allPythonLessons.languages.first { it.language == ProgrammingLanguage.PYTHON }.xp)
    }

    @Test
    fun countsUniqueCorrectRequiredTasksAndIgnoresIncorrectAndReinforcementAttempts() {
        val requiredTaskId = "python.lesson_1.task_01"
        val reinforcementId = "python.lesson_1.task_extra"
        val attempts = listOf(
            attempt("a1", requiredTaskId, correct = true),
            attempt("a2", requiredTaskId, correct = true),
            attempt("a3", "javascript.lesson_1.task_01", correct = false),
            attempt("a4", reinforcementId, correct = true, reinforcement = true)
        )

        val state = calculateProgressState(courses, emptyList(), attempts)

        assertEquals(1, state.solvedTasks)
    }

    @Test
    fun formatsRussianLessonCountPluralForms() {
        assertEquals("урок", russianLessonWord(1))
        assertEquals("урока", russianLessonWord(2))
        assertEquals("урока", russianLessonWord(4))
        assertEquals("уроков", russianLessonWord(0))
        assertEquals("уроков", russianLessonWord(5))
        assertEquals("уроков", russianLessonWord(12))
        assertEquals("урок", russianLessonWord(21))
    }

    private fun attempt(
        id: String,
        taskId: String,
        correct: Boolean,
        reinforcement: Boolean = false
    ) = TaskAttemptEntity(
        attemptId = id,
        profileId = "profile",
        taskId = taskId,
        isCorrect = correct,
        answeredAt = 1,
        isReinforcement = reinforcement
    )
}

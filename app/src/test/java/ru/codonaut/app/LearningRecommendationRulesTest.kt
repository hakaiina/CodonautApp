package ru.codonaut.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.model.content.LessonContent
import ru.codonaut.app.domain.usecase.LearningRecommendationRules
import ru.codonaut.app.domain.usecase.RecommendationAttempt
import ru.codonaut.app.domain.usecase.RecommendationCourse
import ru.codonaut.app.domain.usecase.RecommendationKind
import ru.codonaut.app.domain.usecase.RecommendationRun

class LearningRecommendationRulesTest {
    private val first = lesson("python-1", 1, "Основы")
    private val second = lesson("python-2", 2, "Условия")
    private val python = RecommendationCourse(ProgrammingLanguage.PYTHON, listOf(first, second))

    @Test fun newProfileStartsFirstSelectedLesson() {
        val result = LearningRecommendationRules.choose(listOf(python), emptySet(), emptyList(), emptyList())
        assertEquals(RecommendationKind.START, result.kind)
        assertEquals(first.id, result.lesson?.id)
    }

    @Test fun afterCompletionRecommendsNextAvailableLesson() {
        val result = LearningRecommendationRules.choose(listOf(python), setOf(first.id), emptyList(), emptyList())
        assertEquals(RecommendationKind.CONTINUE, result.kind)
        assertEquals(second.id, result.lesson?.id)
    }

    @Test fun latestRunErrorsTriggerReviewAndOlderErrorsDoNotAccumulate() {
        val runs = listOf(
            RecommendationRun("old", first.id, 1),
            RecommendationRun("latest", first.id, 2)
        )
        val attempts = listOf(
            RecommendationAttempt("old", false, false),
            RecommendationAttempt("old", false, false),
            RecommendationAttempt("old", false, false),
            RecommendationAttempt("latest", false, false)
        )
        val result = LearningRecommendationRules.choose(listOf(python), emptySet(), runs, attempts)
        assertEquals(RecommendationKind.CONTINUE, result.kind)
    }

    @Test fun successfulRetryClearsReviewAndReinforcementIsIgnored() {
        val result = LearningRecommendationRules.choose(
            listOf(python), setOf(first.id), listOf(RecommendationRun("latest", first.id, 2)),
            listOf(
                RecommendationAttempt("latest", false, false),
                RecommendationAttempt("latest", false, true),
                RecommendationAttempt("latest", true, false)
            )
        )
        assertEquals(RecommendationKind.CONTINUE, result.kind)
        assertEquals(second.id, result.lesson?.id)
    }

    @Test fun reviewTargetsOnlyAccessibleLessonAndHighestErrorCountWins() {
        val third = lesson("python-3", 3, "Циклы")
        val course = RecommendationCourse(ProgrammingLanguage.PYTHON, listOf(first, second, third))
        val runs = listOf(
            RecommendationRun("one", first.id, 1),
            RecommendationRun("two", second.id, 2),
            RecommendationRun("locked", third.id, 3)
        )
        val attempts = listOf(
            RecommendationAttempt("one", false, false), RecommendationAttempt("one", false, false),
            RecommendationAttempt("two", false, false), RecommendationAttempt("two", false, false),
            RecommendationAttempt("two", false, false), RecommendationAttempt("locked", false, false),
            RecommendationAttempt("locked", false, false), RecommendationAttempt("locked", false, false),
            RecommendationAttempt("locked", false, false), RecommendationAttempt("locked", false, false)
        )
        val result = LearningRecommendationRules.choose(listOf(course), setOf(first.id), runs, attempts)
        assertEquals(RecommendationKind.REVIEW, result.kind)
        assertEquals(second.id, result.lesson?.id)
        assertEquals(3, result.wrongAnswers)
    }

    @Test fun allSelectedLessonsCompletedReturnsCompletionState() {
        val result = LearningRecommendationRules.choose(listOf(python), setOf(first.id, second.id), emptyList(), emptyList())
        assertEquals(RecommendationKind.COMPLETE, result.kind)
        assertNull(result.lesson)
    }

    private fun lesson(id: String, order: Int, title: String) = LessonContent(
        id = id, order = order, title = title, objective = "Цель",
        theoryBlocks = emptyList(), tasks = emptyList()
    )
}

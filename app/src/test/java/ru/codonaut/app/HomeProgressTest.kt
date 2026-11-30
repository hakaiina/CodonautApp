package ru.codonaut.app

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.codonaut.app.features.home.calculateLanguageLessonProgress

class HomeProgressTest {
    private val courseLessons = (1..6).map { "lesson_$it" }

    @Test
    fun countsOnlyUniqueCompletedLessonsThatBelongToTheCourse() {
        val progress = calculateLanguageLessonProgress(
            courseLessonIds = courseLessons,
            completedLessonIds = listOf("lesson_1", "lesson_3", "lesson_3", "other.lesson")
        )

        assertEquals(2, progress.completedLessons)
        assertEquals(6, progress.totalLessons)
        assertEquals(2f / 6f, progress.fraction, 0.0001f)
    }

    @Test
    fun supportsZeroPartialAndCompleteCourseProgress() {
        assertEquals(0f, calculateLanguageLessonProgress(courseLessons, emptyList()).fraction)
        assertEquals(0.5f, calculateLanguageLessonProgress(courseLessons, courseLessons.take(3)).fraction)
        assertEquals(1f, calculateLanguageLessonProgress(courseLessons, courseLessons + "other.lesson").fraction)
    }
}

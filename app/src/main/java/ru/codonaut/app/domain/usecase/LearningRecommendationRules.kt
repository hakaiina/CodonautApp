package ru.codonaut.app.domain.usecase

import ru.codonaut.app.domain.model.ProgrammingLanguage
import ru.codonaut.app.domain.model.content.LessonContent

// LearningRecommendationRules решает, что предложить на главной:
// начать, продолжить, повторить урок или выбрать язык

data class RecommendationCourse(val language: ProgrammingLanguage, val lessons: List<LessonContent>)
data class RecommendationRun(val runId: String, val lessonId: String, val createdAt: Long)
data class RecommendationAttempt(
    val runId: String?,
    val isCorrect: Boolean,
    val isReinforcement: Boolean
)

enum class RecommendationKind { REVIEW, CONTINUE, START, COMPLETE, CHOOSE_LANGUAGE }

data class LearningRecommendation(
    val kind: RecommendationKind,
    val language: ProgrammingLanguage? = null,
    val lesson: LessonContent? = null,
    val wrongAnswers: Int = 0
)

object LearningRecommendationRules {
    fun choose(
        courses: List<RecommendationCourse>,
        completedLessonIds: Set<String>,
        runs: List<RecommendationRun>,
        attempts: List<RecommendationAttempt>
    ): LearningRecommendation {
        if (courses.isEmpty()) return LearningRecommendation(RecommendationKind.CHOOSE_LANGUAGE)

        val selectedIds = courses.flatMap { it.lessons }.map { it.id }.toSet()
        val latestRunByLesson = runs.asSequence()
            .filter { it.lessonId in selectedIds }
            .groupBy { it.lessonId }
            .mapValues { (_, lessonRuns) -> lessonRuns.maxByOrNull { it.createdAt }!! }
        val runErrors = attempts.asSequence()
            .filter { !it.isCorrect && !it.isReinforcement && it.runId != null }
            .groupingBy { it.runId!! }
            .eachCount()

        val preferredLanguage = runs.asSequence()
            .filter { it.lessonId in selectedIds }
            .maxByOrNull { it.createdAt }
            ?.lessonId
            ?.let { lessonId -> courses.firstOrNull { course -> course.lessons.any { it.id == lessonId } }?.language }
        val orderedCourses = if (preferredLanguage == null) courses
            else courses.sortedBy { if (it.language == preferredLanguage) 0 else 1 }

        val lessonLocation = courses.flatMap { course ->
            course.lessons.map { lesson -> Triple(course.language, lesson, course.lessons) }
        }.associateBy { it.second.id }
        val problems = latestRunByLesson.values.mapNotNull { run ->
            val location = lessonLocation[run.lessonId] ?: return@mapNotNull null
            val (language, lesson, courseLessons) = location
            val errorCount = runErrors[run.runId] ?: 0
            val accessible = lesson.id in completedLessonIds ||
                LessonAccessRules.firstAvailable(courseLessons, completedLessonIds)?.id == lesson.id
            if (errorCount >= 2 && accessible) Problem(language, lesson, errorCount, run.createdAt) else null
        }
        problems.sortedWith(
            compareByDescending<Problem> { it.errors }
                .thenByDescending { it.createdAt }
                .thenBy { courseIndex(orderedCourses, it.language) }
                .thenBy { it.lesson.order }
        ).firstOrNull()?.let { return LearningRecommendation(RecommendationKind.REVIEW, it.language, it.lesson, it.errors) }

        orderedCourses.forEach { course ->
            LessonAccessRules.firstAvailable(course.lessons, completedLessonIds)?.let { lesson ->
                val kind = if (runs.isEmpty() && attempts.isEmpty() && completedLessonIds.isEmpty()) {
                    RecommendationKind.START
                } else RecommendationKind.CONTINUE
                return LearningRecommendation(kind, course.language, lesson)
            }
        }
        return LearningRecommendation(RecommendationKind.COMPLETE)
    }

    private fun courseIndex(courses: List<RecommendationCourse>, language: ProgrammingLanguage) =
        courses.indexOfFirst { it.language == language }.let { if (it < 0) Int.MAX_VALUE else it }

    private data class Problem(
        val language: ProgrammingLanguage,
        val lesson: LessonContent,
        val errors: Int,
        val createdAt: Long
    )
}

package ru.codonaut.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.codonaut.app.data.local.CodonautDatabase
import ru.codonaut.app.data.local.entity.UserProfileEntity
import ru.codonaut.app.data.local.entity.LessonProgressEntity
import ru.codonaut.app.data.repository.LocalLearningRepository
import ru.codonaut.app.data.repository.AssetCourseContentRepository
import ru.codonaut.app.domain.model.content.*
import ru.codonaut.app.domain.usecase.LearningProgressRules
import ru.codonaut.app.domain.usecase.LessonAccessRules
import ru.codonaut.app.domain.usecase.TaskAnswerChecker

@RunWith(AndroidJUnit4::class)
class PythonCourseContentTest {
    private lateinit var database: CodonautDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, CodonautDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun bundledPythonCourseHasSixCompleteLessonsAndValidAnswers() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val lessons = AssetCourseContentRepository(context).getLessons("python")

        assertEquals((1..6).toList(), lessons.map { it.order })
        assertEquals("python.lesson_01", lessons.first().id)
        assertEquals("Первые команды", lessons.first().title)

        val allIds = mutableListOf<String>()
        lessons.forEachIndexed { index, lesson ->
            val lessonNumber = index + 1
            assertEquals("python.lesson_%02d".format(lessonNumber), lesson.id)
            assertEquals(3, lesson.theoryBlocks.size)
            assertEquals((1..3).toList(), lesson.theoryBlocks.map { it.order })
            assertEquals(4, lesson.tasks.count { it.role == TaskRole.REQUIRED })
            assertEquals(1, lesson.tasks.count { it.role == TaskRole.REINFORCEMENT })
            assertEquals(2, lesson.tasks.count { it.role == TaskRole.ADAPTIVE_VARIANT })
            assertEquals(
                setOf(AdaptiveDifficulty.EASY, AdaptiveDifficulty.HARD),
                lesson.tasks.filter { it.role == TaskRole.ADAPTIVE_VARIANT }.mapNotNull { it.adaptiveDifficulty }.toSet()
            )
            assertEquals(7, lesson.tasks.size)
            assertEquals(
                setOf(TaskType.SINGLE_CHOICE, TaskType.OUTPUT_PREDICTION,
                    TaskType.CODE_COMPLETION, TaskType.ORDER_STEPS),
                lesson.tasks.filter { it.role == TaskRole.REQUIRED }.map { it.type }.toSet()
            )

            allIds += lesson.id
            allIds += lesson.theoryBlocks.map { it.id }
            allIds += lesson.tasks.map { it.id }
            lesson.tasks.forEach { task ->
                val correctAnswer = when (task) {
                    is SingleChoiceTaskContent -> task.correctOptionId.also {
                        assertTrue(task.options.any { option -> option.id == it })
                    }
                    is OutputPredictionTaskContent -> task.correctOptionId.also {
                        assertTrue(task.options.any { option -> option.id == it })
                    }
                    is CodeCompletionTaskContent -> task.acceptedAnswers.first().also {
                        assertTrue(task.acceptedAnswers.all(String::isNotBlank))
                        task.acceptedAnswers.forEach { answer ->
                            assertTrue("${task.id}: $answer", TaskAnswerChecker.check(task, answer))
                        }
                    }
                    is OrderStepsTaskContent -> task.correctOrder.joinToString(",").also {
                        assertEquals(task.steps.map { step -> step.id }.toSet(), task.correctOrder.toSet())
                    }
                }
                assertTrue("${task.id} has an invalid answer", TaskAnswerChecker.check(task, correctAnswer))
                assertNotNull(task.correctExplanation.takeIf(String::isNotBlank))
                assertNotNull(task.incorrectExplanation.takeIf(String::isNotBlank))
            }
        }
        assertEquals(allIds.size, allIds.toSet().size)
    }

    @Test
    fun bundledJavaAndJavaScriptCoursesHaveSixCompleteLessonsAndValidAnswers() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = AssetCourseContentRepository(context)
        listOf("javascript", "java").forEach { languageId ->
            val lessons = repository.getLessons(languageId)
            assertEquals("$languageId lessons", (1..6).toList(), lessons.map { it.order })
            val allIds = mutableListOf<String>()
            lessons.forEachIndexed { index, lesson ->
                assertEquals("$languageId.lesson_%02d".format(index + 1), lesson.id)
                assertEquals(3, lesson.theoryBlocks.size)
                assertEquals((1..3).toList(), lesson.theoryBlocks.map { it.order })
                assertEquals(4, lesson.tasks.count { it.role == TaskRole.REQUIRED })
                assertEquals(1, lesson.tasks.count { it.role == TaskRole.REINFORCEMENT })
                assertEquals(2, lesson.tasks.count { it.role == TaskRole.ADAPTIVE_VARIANT })
                assertEquals(
                    setOf(AdaptiveDifficulty.EASY, AdaptiveDifficulty.HARD),
                    lesson.tasks.filter { it.role == TaskRole.ADAPTIVE_VARIANT }.mapNotNull { it.adaptiveDifficulty }.toSet()
                )
                assertEquals(7, lesson.tasks.size)
                assertEquals(
                    setOf(TaskType.SINGLE_CHOICE, TaskType.OUTPUT_PREDICTION,
                        TaskType.CODE_COMPLETION, TaskType.ORDER_STEPS),
                    lesson.tasks.filter { it.role == TaskRole.REQUIRED }.map { it.type }.toSet()
                )
                allIds += lesson.id
                allIds += lesson.theoryBlocks.map { it.id }
                allIds += lesson.tasks.map { it.id }
                lesson.tasks.forEach { task ->
                    val answer = when (task) {
                        is SingleChoiceTaskContent -> task.correctOptionId
                        is OutputPredictionTaskContent -> task.correctOptionId
                        is CodeCompletionTaskContent -> task.acceptedAnswers.first().also {
                            task.acceptedAnswers.forEach { value ->
                                assertTrue("${task.id}: $value", TaskAnswerChecker.check(task, value))
                            }
                        }
                        is OrderStepsTaskContent -> task.correctOrder.joinToString(",")
                    }
                    assertTrue("${task.id} answer", TaskAnswerChecker.check(task, answer))
                    assertTrue(task.correctExplanation.isNotBlank())
                    assertTrue(task.incorrectExplanation.isNotBlank())
                }
            }
            assertEquals(allIds.size, allIds.toSet().size)
        }
    }

    @Test
    fun sixLessonsUnlockSequentiallyAndCanAwardThreeHundredXp() {
        val lessons = AssetCourseContentRepository(
            InstrumentationRegistry.getInstrumentation().targetContext
        ).getLessons("python")
        assertEquals(6, lessons.size)

        val completed = mutableSetOf<String>()
        assertEquals(lessons.first().id, LessonAccessRules.firstAvailable(lessons, completed)?.id)
        lessons.forEachIndexed { index, lesson ->
            assertTrue(LessonAccessRules.isAccessible(lesson, lessons, completed))
            lessons.drop(index + 1).forEach { laterLesson ->
                assertFalse(LessonAccessRules.isAccessible(laterLesson, lessons, completed))
            }
            completed += lesson.id
            assertEquals(
                lessons.getOrNull(index + 1)?.id,
                LessonAccessRules.firstAvailable(lessons, completed)?.id
            )
        }
        assertNull(LessonAccessRules.firstAvailable(lessons, completed))
        assertEquals(300, (1..lessons.size).sumOf { LearningProgressRules.completionReward(true) })
        assertEquals(0, LearningProgressRules.completionReward(false))
        assertEquals(3L, LearningProgressRules.level(300).level)
    }

    @Test
    fun progressIsSeparateByLanguageAndProfile() = runBlocking {
        val profiles = database.userProfileDao()
        profiles.insert(UserProfileEntity("profile-a", createdAt = 1L))
        profiles.insert(UserProfileEntity("profile-b", createdAt = 2L))
        val progress = database.lessonProgressDao()
        progress.insertIfAbsent(LessonProgressEntity("profile-a", "javascript.lesson_01"))
        progress.completeIfNotCompleted("profile-a", "javascript.lesson_01", 10L, 50)

        assertNotNull(progress.getByLessonId("profile-a", "javascript.lesson_01")?.completedAt)
        assertNull(progress.getByLessonId("profile-a", "java.lesson_01")?.completedAt)
        assertNull(progress.getByLessonId("profile-b", "javascript.lesson_01")?.completedAt)
        assertEquals(50L, progress.observeTotalXp("profile-a").first())
        assertEquals(0L, progress.observeTotalXp("profile-b").first())
    }

    @Test
    fun fullCourseProgressAndXpPersistAndReplayAwardsNothing() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val lessons = AssetCourseContentRepository(context).getLessons("python")
        val profileId = "python-course-test"
        database.userProfileDao().insert(UserProfileEntity(profileId, createdAt = 1L))
        val learning = LocalLearningRepository(database)
        var awardedXp = 0

        lessons.forEach { lesson ->
            var run = learning.startOrResume(profileId, lesson.id)
            lesson.theoryBlocks.indices.forEach { index ->
                run = if (index == lesson.theoryBlocks.lastIndex) learning.finishTheory(run)
                else learning.saveTheory(run, index + 1)
            }

            val requiredTasks = lesson.tasks.filter { it.role == TaskRole.REQUIRED }.sortedBy { it.order }
            if (lesson.order == 1) {
                repeat(2) {
                    val failed = learning.submitAnswer(run, requiredTasks.first().id, false, false, requiredTasks.size)
                    assertEquals(0, failed.xpAwarded)
                    run = failed.run
                }
                assertTrue(run.reinforcementPending)
                run = learning.continueAfterFeedback(run)
                assertEquals("REINFORCEMENT", run.phase)
                val reinforcement = lesson.tasks.single { it.role == TaskRole.REINFORCEMENT }
                val reinforced = learning.submitAnswer(
                    run, reinforcement.id, true, true, requiredTasks.size
                )
                assertEquals(0, reinforced.xpAwarded)
                run = reinforced.run
            }

            requiredTasks.forEach { task ->
                val saved = learning.submitAnswer(
                    run, task.id, true, false, requiredTasks.size
                )
                assertTrue("${task.id} answer", TaskAnswerChecker.check(task, answerFor(task)))
                awardedXp += saved.xpAwarded
                run = saved.run
            }
            assertEquals("TASK", run.phase)
            assertNull(database.lessonProgressDao().getByLessonId(profileId, lesson.id)?.completedAt)
            if (lesson.order == 1) {
                val resumed = learning.startOrResume(profileId, lesson.id)
                assertEquals(requiredTasks.lastIndex, resumed.taskOrder)
                assertEquals("TASK", resumed.phase)
                run = learning.submitAnswer(
                    resumed, requiredTasks.last().id, true, false, requiredTasks.size
                ).run
            }
            val completion = learning.completeLesson(run, requiredTasks.size)
            awardedXp += completion.xpAwarded
            run = completion.run
            assertEquals("${lesson.id} completion", "COMPLETE", run.phase)
            assertNotNull(database.lessonProgressDao().getByLessonId(profileId, lesson.id)?.completedAt)
        }

        assertEquals(300, awardedXp)
        assertEquals(300L, database.lessonProgressDao().observeTotalXp(profileId).first())

        var replay = learning.startOrResume(profileId, lessons.first().id)
        lessons.first().theoryBlocks.indices.forEach { index ->
            replay = if (index == lessons.first().theoryBlocks.lastIndex) learning.finishTheory(replay)
            else learning.saveTheory(replay, index + 1)
        }
        lessons.first().tasks.filter { it.role == TaskRole.REQUIRED }.sortedBy { it.order }.forEach { task ->
            val result = learning.submitAnswer(
                replay, task.id, true, false, 4
            )
            assertEquals(0, result.xpAwarded)
            replay = result.run
        }
        val replayCompletion = learning.completeLesson(replay, 4)
        assertEquals(0, replayCompletion.xpAwarded)
        replay = replayCompletion.run
        assertEquals(300L, database.lessonProgressDao().observeTotalXp(profileId).first())
    }

    private fun answerFor(task: TaskContent): String = when (task) {
        is SingleChoiceTaskContent -> task.correctOptionId
        is OutputPredictionTaskContent -> task.correctOptionId
        is CodeCompletionTaskContent -> task.acceptedAnswers.first()
        is OrderStepsTaskContent -> task.correctOrder.joinToString(",")
    }
}

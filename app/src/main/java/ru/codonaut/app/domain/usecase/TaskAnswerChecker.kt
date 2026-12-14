package ru.codonaut.app.domain.usecase

import ru.codonaut.app.domain.model.content.*

// TaskAnswerChecker сверяет вариант ответа, порядок шагов или введённый фрагмент с данными задания
object TaskAnswerChecker {
    fun check(task: TaskContent, answer: String): Boolean = when (task) {
        is SingleChoiceTaskContent -> answer == task.correctOptionId
        is OutputPredictionTaskContent -> answer == task.correctOptionId
        is CodeCompletionTaskContent -> task.acceptedAnswers.any { it == answer.trim() }
        is OrderStepsTaskContent -> answer.split(',') == task.correctOrder
    }
}

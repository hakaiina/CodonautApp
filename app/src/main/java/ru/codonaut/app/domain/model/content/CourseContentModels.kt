package ru.codonaut.app.domain.model.content

// CourseContentModels описывает структуру курса, урока, теории и заданий, включая роли и уровни сложности

// CourseContent описывает весь курс
data class CourseContent(
    val schemaVersion: Int,
    val languageId: String,
    val title: String,
    val lessons: List<LessonContent>
)

// LessonContent описывает один урок
data class LessonContent(
    val id: String,
    val order: Int,
    val title: String,
    val objective: String,
    val theoryBlocks: List<TheoryBlockContent>,
    val tasks: List<TaskContent>
)

// TheoryBlockContent описывает страницу теории
data class TheoryBlockContent(
    val id: String,
    val order: Int,
    val title: String,
    val text: String,
    val codeExample: String?,
    val expectedOutput: String?,
    val rememberNote: String? = null,
    val infoCard: TheoryInfoCardContent? = null,
    val exampleExplanation: String? = null
)

// TheoryInfoCardContent описывает дополнительную карточку на странице теории
data class TheoryInfoCardContent(
    val title: String,
    val text: String,
    val detail: String? = null
)

// TaskType задаёт формат задания
enum class TaskType {
    SINGLE_CHOICE,
    OUTPUT_PREDICTION,
    CODE_COMPLETION,
    ORDER_STEPS
}

// TaskRole определяет роль задания в уроке
enum class TaskRole {
    REQUIRED,
    REINFORCEMENT,
    ADAPTIVE_VARIANT
}

// AdaptiveDifficulty задаёт уровень сложности задания
enum class AdaptiveDifficulty { EASY, MEDIUM, HARD }

// CodeComparisonMode задаёт способ сравнения введённого кода с допустимым ответом
enum class CodeComparisonMode {
    TRIM_OUTER_WHITESPACE
}

// AnswerOptionContent хранит идентификатор и текст варианта ответа
data class AnswerOptionContent(
    val id: String,
    val text: String
)

// StepContent хранит идентификатор и текст шага, который нужно поставить в нужном порядке
data class StepContent(
    val id: String,
    val text: String
)

// TaskContent описывает общие поля всех заданий
sealed interface TaskContent {
    val id: String
    val order: Int
    val role: TaskRole
    val question: String
    val correctExplanation: String
    val incorrectExplanation: String
    val type: TaskType
    val adaptiveDifficulty: AdaptiveDifficulty?
        get() = null
}

// SingleChoiceTaskContent описывает задание с выбором одного правильного ответа
data class SingleChoiceTaskContent(
    override val id: String,
    override val order: Int,
    override val role: TaskRole,
    override val question: String,
    override val correctExplanation: String,
    override val incorrectExplanation: String,
    val options: List<AnswerOptionContent>,
    val correctOptionId: String,
    override val adaptiveDifficulty: AdaptiveDifficulty? = null
) : TaskContent {
    override val type: TaskType = TaskType.SINGLE_CHOICE
}

// OutputPredictionTaskContent описывает задание на предсказание вывода программы
data class OutputPredictionTaskContent(
    override val id: String,
    override val order: Int,
    override val role: TaskRole,
    override val question: String,
    override val correctExplanation: String,
    override val incorrectExplanation: String,
    val codeSnippet: String,
    val options: List<AnswerOptionContent>,
    val correctOptionId: String,
    override val adaptiveDifficulty: AdaptiveDifficulty? = null
) : TaskContent {
    override val type: TaskType = TaskType.OUTPUT_PREDICTION
}

// CodeCompletionTaskContent хранит шаблон кода с пропуском и допустимые ответы
data class CodeCompletionTaskContent(
    override val id: String,
    override val order: Int,
    override val role: TaskRole,
    override val question: String,
    override val correctExplanation: String,
    override val incorrectExplanation: String,
    val codeTemplate: String,
    val placeholder: String?,
    val acceptedAnswers: List<String>,
    val comparisonMode: CodeComparisonMode,
    override val adaptiveDifficulty: AdaptiveDifficulty? = null
) : TaskContent {
    override val type: TaskType = TaskType.CODE_COMPLETION
}

// OrderStepsTaskContent хранит шаги задания и их правильный порядок
data class OrderStepsTaskContent(
    override val id: String,
    override val order: Int,
    override val role: TaskRole,
    override val question: String,
    override val correctExplanation: String,
    override val incorrectExplanation: String,
    val steps: List<StepContent>,
    val correctOrder: List<String>,
    override val adaptiveDifficulty: AdaptiveDifficulty? = null
) : TaskContent {
    override val type: TaskType = TaskType.ORDER_STEPS
}

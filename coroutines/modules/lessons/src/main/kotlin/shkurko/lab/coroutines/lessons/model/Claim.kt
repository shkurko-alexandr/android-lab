package shkurko.lab.coroutines.lessons.model

/**
 * Утверждение — одна проверяемая фраза, которую ученик уносит с урока: «`delay` ждёт, не занимая поток». Урок
 * отвечает на 2–3 утверждения ([Lesson.claims]), шаги говорят, каким служат ([LessonStep.serves]); одно утверждение
 * может встретиться в двух уроках — объяснено в одном, показано в другом. Правила — docs/product/content/METHOD.md,
 * проверяет `LessonClaimsTest`, таблицы собирает `LessonClaimsDoc`.
 */
class Claim(val text: String) {
    override fun toString(): String = text
}

/** Роль шага для утверждения: ситуация задаёт вопрос урока, карточка объясняет, опыт показывает, «проверь себя» переносит. */
enum class StepRole { Question, Explanation, Show, Transfer }

/** Роль следует из вида шага: у шага она одна. */
val LessonStep.role: StepRole
    get() = when (this) {
        is LessonStep.Experiment -> StepRole.Show

        is LessonStep.TheoryRef -> StepRole.Explanation

        is LessonStep.Own -> when {
            card.question != null -> StepRole.Transfer
            card.subtitle == SITUATION -> StepRole.Question
            else -> StepRole.Explanation
        }
    }

/** Подзаголовок карточки-ситуации, с которой начинается урок. */
private const val SITUATION = "ситуация"

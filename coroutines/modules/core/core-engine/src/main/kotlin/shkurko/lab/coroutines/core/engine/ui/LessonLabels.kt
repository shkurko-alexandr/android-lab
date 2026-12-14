package shkurko.lab.coroutines.core.engine.ui

/**
 * Подписи экранов урока и списков уроков. [LETTER] — буква перед номером шага («Т.7.4»), у «На практике» — «П»;
 * [HINT] — подсказка над списком модулей.
 */
object LessonLabels {
    const val TITLE = "Уроки"
    const val TOPIC_WORD = "Урок"
    const val LETTER = "Т"
    const val TO_LIST = "К урокам"
    const val STEP = "шаг"
    const val STEPS_2_TO_4 = "шага"
    const val STEPS_MANY = "шагов"
    const val HINT = "Теория и опыты одной лентой — прочитал карточку, тут же проверил на таймлайне."
    const val RESET = "Сбросить прогресс урока"
    const val RESET_TITLE = "Сбросить прогресс урока?"
    const val RESET_MODULE = "Сбросить прогресс модуля"
    const val RESET_MODULE_TITLE = "Сбросить прогресс модуля?"
    const val RESET_ALL_TITLE = "Сбросить прогресс уроков?"
    const val RESET_ALL_TEXT = "Все уроки снова станут непройденными, а прошлые оценки их карточек и опытов — забытыми."

    /** Текст подтверждения сброса урока: пройденное и прошлые оценки. */
    fun resetText(title: String): String =
        "Карточки и опыты урока \"$title\" снова станут непройденными, а прошлые оценки — забытыми."

    fun resetModuleText(title: String): String =
        "Все уроки модуля \"$title\" снова станут непройденными, а прошлые оценки — забытыми."
}

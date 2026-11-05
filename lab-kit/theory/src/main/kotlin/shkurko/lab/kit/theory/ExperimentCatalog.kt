package shkurko.lab.kit.theory

/**
 * Уроки курса — для ссылок «Где посмотреть вживую» на карточках. Реализует курс:
 * модуль теории не зависит от модуля уроков.
 */
interface ExperimentCatalog {
    /** Название урока по номеру; нет такого — null. */
    fun title(number: Int): String?

    /** Урок готов: на него можно перейти. Неготовый показан с пометкой «скоро». */
    fun isAvailable(number: Int): Boolean

    /** Подпись ссылки перед номером: «Опыты 4» — тема опытов, «Урок 12» — урок. */
    val linkLabel: String get() = "Опыты"

    /** У курса нет уроков. */
    object None : ExperimentCatalog {
        override fun title(number: Int): String? = null

        override fun isAvailable(number: Int) = false
    }
}

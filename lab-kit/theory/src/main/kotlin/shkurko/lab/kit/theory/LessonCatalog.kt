package shkurko.lab.kit.theory

/**
 * Уроки курса — для ссылок «Где посмотреть вживую» на карточках. Реализует курс:
 * модуль теории не зависит от модуля уроков.
 */
interface LessonCatalog {
    /** Название урока по номеру; нет такого — null. */
    fun title(number: Int): String?

    /** Урок готов: на него можно перейти. Неготовый показан с пометкой «скоро». */
    fun isAvailable(number: Int): Boolean

    /** У курса нет уроков. */
    object None : LessonCatalog {
        override fun title(number: Int): String? = null

        override fun isAvailable(number: Int) = false
    }
}

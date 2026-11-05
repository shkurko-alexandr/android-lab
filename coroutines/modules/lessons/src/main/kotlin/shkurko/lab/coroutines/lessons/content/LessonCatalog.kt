package shkurko.lab.coroutines.lessons.content

import shkurko.lab.kit.theory.ExperimentCatalog

/** Уроки — для ссылок «Урок 26 — на что смотреть» с карточек «На практике» и «О приложении». */
object LessonCatalog : ExperimentCatalog {
    override val linkLabel: String = "Урок"

    override fun title(number: Int): String? = lessons.firstOrNull { it.number == number }?.title

    override fun isAvailable(number: Int): Boolean = lessons.any { it.number == number }
}

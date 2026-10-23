package shkurko.lab.kit.shell

/**
 * Экран приложения. В стеке навигации хранится строкой [path] (её умеет сохранять rememberSaveable),
 * строки собираются и разбираются только здесь.
 * Индексы разделов и тем — места в [shkurko.lab.kit.theory.Theory.parts] и [shkurko.lab.kit.theory.Theory.topics].
 */
sealed interface Route {
    val path: String

    data object Home : Route {
        override val path = "home"
    }

    data object Theory : Route {
        override val path = "theory"
    }

    data object Search : Route {
        override val path = "theory/search"
    }

    data class Part(val index: Int) : Route {
        override val path = "theory/part/$index"
    }

    /** Тема со стартового экрана или, из поиска, сразу на карточке [card]. */
    data class Topic(val index: Int, val card: Int? = null) : Route {
        override val path = "theory/topic/$index" + card?.let { "/$it" }.orEmpty()
    }

    /** Урок курса: его экран рисует курс. */
    data class Lesson(val number: Int) : Route {
        override val path = "lesson/$number"
    }

    companion object {
        /** Строка из стека → экран; незнакомая строка (например, из старой версии) — null. */
        fun parse(path: String): Route? {
            val segments = path.split("/")
            val numbers = segments.mapNotNull { it.toIntOrNull() }
            val words = segments.filter { it.toIntOrNull() == null }
            return when (words) {
                listOf("home") if numbers.isEmpty() -> Home
                listOf("theory") if numbers.isEmpty() -> Theory
                listOf("theory", "search") if numbers.isEmpty() -> Search
                listOf("theory", "part") if numbers.size == 1 -> Part(numbers[0])
                listOf("theory", "topic") if numbers.size in 1..2 -> Topic(numbers[0], numbers.getOrNull(1))
                listOf("lesson") if numbers.size == 1 -> Lesson(numbers[0])
                else -> null
            }?.takeIf { it.path == path } // порядок частей — как в path: «theory/0/part» не экран
        }
    }
}

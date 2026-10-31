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

    data class TheoryPart(val index: Int) : Route {
        override val path = "theory/part/$index"
    }

    /** Тема со стартового экрана или, из поиска, сразу на карточке [card]. */
    data class TheoryTopic(val index: Int, val card: Int? = null) : Route {
        override val path = "theory/topic/$index" + card?.let { "/$it" }.orEmpty()
    }

    /** Опыты курса — список тем; экраны опытов рисует курс. */
    data object ExperimentTopics : Route {
        override val path = "experiments"
    }

    /**
     * Тема опытов [number]: со стартового экрана или сразу на опыте [experiment] (с нуля) — переход по ссылке
     * с карточки. Опыты темы — страницы одного экрана: у них общие корутины («ждём звонка» → «позвонить»).
     */
    data class ExperimentTopic(val number: Int, val experiment: Int? = null) : Route {
        override val path = "experiments/$number" + experiment?.let { "/$it" }.orEmpty()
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
                listOf("theory", "part") if numbers.size == 1 -> TheoryPart(numbers[0])
                listOf("theory", "topic") if numbers.size in 1..2 -> TheoryTopic(numbers[0], numbers.getOrNull(1))
                listOf("experiments") if numbers.isEmpty() -> ExperimentTopics
                listOf("experiments") if numbers.size in 1..2 -> ExperimentTopic(numbers[0], numbers.getOrNull(1))
                else -> null
            }?.takeIf { it.path == path } // порядок частей — как в path: «theory/0/part» не экран
        }
    }
}

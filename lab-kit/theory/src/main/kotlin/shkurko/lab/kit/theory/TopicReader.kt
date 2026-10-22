package shkurko.lab.kit.theory

/**
 * Чтение одной темы — правила без Compose, чтобы их проверяли unit-тесты (TopicReaderTest).
 * Экран [CardsScreen] только рисует и передаёт сюда события.
 *
 * Страницы: 0 — стартовый экран темы, карточка `i` — страница `i + 1`.
 * Прочитана — карточка, которую открыли; вопрос из «Каверзных» — только по «Показать ответ».
 * Где остановился (последняя открытая карточка), хранится отдельно — туда ведёт «Продолжить».
 */
class TopicReader(val topic: TheoryTopic) {

    /** Последняя страница — последняя карточка. */
    val lastPage: Int get() = topic.cards.size

    /** Карточка на странице; на стартовом экране — null. */
    fun card(page: Int): TheoryCard? = topic.cards.getOrNull(page - 1)

    /** Тема открывается со стартового экрана, из поиска — сразу на карточке [initialCard]. */
    fun initialPage(initialCard: Int?): Int = initialCard?.plus(1) ?: 0

    /** Действие стартового экрана: на кнопке и в подсказке «Нажми, чтобы …». */
    fun startAction(read: Set<String>): StartAction = when {
        topic.isDone(read) -> StartAction.Repeat
        topic.readCount(read) > 0 -> StartAction.Continue
        else -> StartAction.Start
    }

    /**
     * Куда ведёт «Продолжить»: тема пройдена — на первую карточку; иначе — где остановился [lastCardId],
     * а если это не запомнено (тему начали на старой версии) — на первую непрочитанную.
     */
    fun startPage(read: Set<String>, lastCardId: String?): Int {
        val last = topic.cards.indexOfFirst { it.id == lastCardId }
        val card = when {
            topic.isDone(read) -> 0
            last >= 0 -> last
            else -> topic.cards.indexOfFirst { it.id !in read }.coerceAtLeast(0)
        }
        return card + 1
    }

    /**
     * Где остановился после открытия страницы [page], если раньше было [stored]: дальняя из двух карточек.
     * Листание назад (перечитать, вернуться к старту) место не сдвигает — «Продолжить» ведёт туда, докуда дошёл.
     */
    fun placeAfter(stored: String?, page: Int): String {
        val storedPage = topic.cards.indexOfFirst { it.id == stored } + 1
        return topic.cards[maxOf(storedPage, page) - 1].id
    }

    /**
     * Что засчитать прочитанным при переходе со страницы [previous] на [page]: открытую карточку и те,
     * что пролистали «Далее» по пути (быстрые нажатия snapshotFlow может склеить в один переход).
     * Прыжок со стартового экрана промежуточных не засчитывает. Вопросы — только по ответу, поэтому их здесь нет.
     */
    fun cardsToMark(previous: Int, page: Int): List<TheoryCard> {
        if (page < 1) return emptyList()
        val from = if (page > previous && previous >= 1) previous else page
        return topic.cards.subList(from - 1, page).filter { it.question == null }
    }

    /**
     * Тап по странице, [x] — доля ширины (0 — левый край, 1 — правый). Листание как в читалке и сторис:
     * левая треть — назад, остальное — вперёд (на последней карточке — конец темы). Мёртвой середины нет:
     * тап по центру, который ничего не делал, выглядел как зависание.
     * На стартовом экране левая треть ничего не делает, остальное — [TapAction.Start].
     */
    fun tapAction(x: Float, page: Int): TapAction = when {
        x < BACK_ZONE -> if (page > 0) TapAction.Back else TapAction.None
        page == 0 -> TapAction.Start
        page == lastPage -> TapAction.Finish
        else -> TapAction.Next
    }

    /** Сколько темы прочитано, % — одно число для заголовка, галочек и списка тем. */
    fun percent(read: Set<String>): Int = topic.readCount(read) * 100 / topic.cards.size

    private companion object {
        /** Зона «назад» у левого края — доля ширины страницы; правее — «вперёд». */
        const val BACK_ZONE = 1f / 3
    }
}

/** «1 карточка», «3 карточки», «5 карточек» — по правилам русского языка. */
fun cardsCount(n: Int): String {
    val word = when {
        n % 100 in 11..14 -> "карточек"
        n % 10 == 1 -> "карточка"
        n % 10 in 2..4 -> "карточки"
        else -> "карточек"
    }
    return "$n $word"
}

enum class StartAction(val label: String) {
    Start("Начать"),
    Continue("Продолжить"),
    Repeat("Повторить"),
}

enum class TapAction { Back, Start, Next, Finish, None }

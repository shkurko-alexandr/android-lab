package shkurko.lab.kit.designsystem.paging

/** Куда ведёт жест по странице листалки (тап или свайп): на шаг, без оглядки на прогресс — кнопки решают иначе. */
enum class PageMove { PreviousPage, NextPage, PreviousTopic, NextTopic }

/** Зона «назад» у левого края — доля ширины страницы; правее — «вперёд». */
private const val BACK_ZONE = 1f / 3

/**
 * Тап по странице, [x] — доля ширины (0 — левый край, 1 — правый): вперёд ли. Как в читалке и сторис:
 * левая треть — назад, остальное — вперёд, без мёртвой зоны.
 */
fun isForwardTap(x: Float): Boolean = x >= BACK_ZONE

/**
 * Жест на странице [page] из `0..`[lastPage]: страница 0 — стартовый экран темы. Листает на соседнюю страницу,
 * а с краёв — в соседнюю тему: назад со стартового экрана — в прошлую, вперёд с последней страницы — в следующую.
 */
fun pageMove(forward: Boolean, page: Int, lastPage: Int): PageMove = when {
    !forward && page == 0 -> PageMove.PreviousTopic
    !forward -> PageMove.PreviousPage
    page == lastPage -> PageMove.NextTopic
    else -> PageMove.NextPage
}

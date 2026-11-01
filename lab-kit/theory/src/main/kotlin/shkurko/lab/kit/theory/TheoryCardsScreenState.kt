package shkurko.lab.kit.theory

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.FINISH_FLASH_MS
import shkurko.lab.kit.designsystem.component.PageMove

/**
 * Листание темы теории. Жесты (тап, свайп) листают на соседнюю страницу, с краёв — в соседнюю тему ([gesture]);
 * кнопки учитывают прогресс: «Продолжить» — к месту чтения ([primary]). Правила — в [TheoryTopicReader];
 * здесь — переходы pager. Тема закончена — полоса вверху на миг зеленеет ([finishing]), потом [toNextTopic].
 */
@Stable
internal class TheoryCardsScreenState(
    val pager: PagerState,
    private val reader: TheoryTopicReader,
    private val scope: CoroutineScope,
    private val toPreviousTopic: () -> Unit,
    private val toNextTopic: (byGesture: Boolean) -> Unit,
) {
    var finishing by mutableStateOf(false)
        private set

    val page: Int get() = pager.currentPage
    val isIntro: Boolean get() = page == 0
    val isLast: Boolean get() = page == reader.lastPage

    /** Тап или свайп: вперёд или назад на страницу, без оглядки на прогресс. */
    fun gesture(forward: Boolean) = when (reader.move(forward, page)) {
        PageMove.PreviousPage -> toPage(page - 1)
        PageMove.NextPage -> toPage(page + 1)
        PageMove.PreviousTopic -> toPreviousTopic()
        PageMove.NextTopic -> finish(byGesture = true)
    }

    /** Кнопка «Назад» на карточке. */
    fun back() = toPage(page - 1)

    /** Главная кнопка: со стартового экрана — к месту чтения, на последней карточке — дальше из темы. */
    fun primary(read: Set<String>, lastCardId: String?) {
        when {
            isIntro -> scope.launch { pager.scrollToPage(reader.startPage(read, lastCardId)) }
            isLast -> finish(byGesture = false)
            else -> toPage(page + 1)
        }
    }

    private fun toPage(target: Int) {
        if (target in 0..reader.lastPage) scope.launch { pager.animateScrollToPage(target) }
    }

    private fun finish(byGesture: Boolean) {
        if (finishing) return
        finishing = true
        scope.launch {
            delay(FINISH_FLASH_MS)
            toNextTopic(byGesture)
            // за последней темой экран остаётся (финал курса) — полоса снова показывает прогресс
            finishing = false
        }
    }

    /** Сброс прогресса темы — снова со стартового экрана. */
    fun restart() {
        scope.launch { pager.scrollToPage(0) }
    }
}

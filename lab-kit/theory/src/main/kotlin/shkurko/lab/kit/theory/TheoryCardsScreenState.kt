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
import shkurko.lab.kit.designsystem.component.PageTap

/**
 * Листание темы теории: по карточкам, со стартового экрана к месту чтения, после последней — к следующей теме.
 * Правила (куда что ведёт) — в [TheoryTopicReader]; здесь — переходы pager. Тема закончена — полоса вверху на миг
 * зеленеет ([finishing]), потом [leave].
 */
@Stable
internal class TheoryCardsScreenState(
    val pager: PagerState,
    private val reader: TheoryTopicReader,
    private val scope: CoroutineScope,
    private val leave: () -> Unit,
) {
    var finishing by mutableStateOf(false)
        private set

    val page: Int get() = pager.currentPage
    val isIntro: Boolean get() = page == 0
    val isLast: Boolean get() = page == reader.lastPage

    fun toPage(target: Int) {
        if (target in 0..reader.lastPage) scope.launch { pager.animateScrollToPage(target) }
    }

    /** Со стартового экрана — сразу на место чтения, без прокрутки через промежуточные карточки. */
    fun start(read: Set<String>, lastCardId: String?) {
        scope.launch { pager.scrollToPage(reader.startPage(read, lastCardId)) }
    }

    fun finish() {
        if (finishing) return
        finishing = true
        scope.launch {
            delay(FINISH_FLASH_MS)
            leave()
        }
    }

    /** Тап по странице или главная кнопка: [action] — что из этого следует ([TheoryTopicReader.tapAction]). */
    fun act(action: PageTap, read: Set<String>, lastCardId: String?) = when (action) {
        PageTap.Back -> toPage(page - 1)
        PageTap.Start -> start(read, lastCardId)
        PageTap.Next -> toPage(page + 1)
        PageTap.Finish -> finish()
        PageTap.None -> Unit
    }

    /** Сброс прогресса темы — снова со стартового экрана. */
    fun restart() {
        scope.launch { pager.scrollToPage(0) }
    }
}

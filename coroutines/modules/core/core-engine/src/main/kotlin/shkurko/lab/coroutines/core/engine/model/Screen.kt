package shkurko.lab.coroutines.core.engine.model

import androidx.lifecycle.Lifecycle
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Экран, на котором идёт опыт, — для опытов про жизненный цикл (урок 17). Блок [onScreen] запускается сейчас и
 * заново на каждом новом экране (поворот пересоздаёт его) — в scope, который умирает вместе с экраном, как
 * `lifecycleScope`; [Lifecycle] — для `repeatOnLifecycle`. Опыт и таймлайн при этом живут дальше, как во ViewModel.
 */
class Screen(private val onNewScreen: () -> Unit = {}) {
    private val blocks = mutableListOf<Pair<Duration, suspend CoroutineScope.(Lifecycle) -> Unit>>()
    private var current: Pair<CoroutineScope, Lifecycle>? = null

    /**
     * Работа экрана: сбор состояния, загрузка в lifecycleScope — то, что перезапускается с новым экраном.
     * [within] — сколько экран смотрят: настоящий экран живёт, пока открыт, а опыт должен кончиться сам.
     */
    fun onScreen(within: Duration, block: suspend CoroutineScope.(Lifecycle) -> Unit) {
        blocks += within to block
        current?.let { (scope, lifecycle) -> scope.start(within, lifecycle, block) }
    }

    /** Экран появился (открыли тему или повернули телефон) — запускаем его работу; посреди опыта — [onNewScreen]. */
    fun attach(scope: CoroutineScope, lifecycle: Lifecycle) {
        current = scope to lifecycle
        if (blocks.isNotEmpty()) onNewScreen()
        blocks.forEach { (within, block) -> scope.start(within, lifecycle, block) }
    }

    private fun CoroutineScope.start(
        within: Duration,
        lifecycle: Lifecycle,
        block: suspend CoroutineScope.(Lifecycle) -> Unit,
    ) = launch { withTimeoutOrNull(within) { block(lifecycle) } }

    /** Экран исчез: его scope уже отменён вместе с ним. */
    fun detach() {
        current = null
    }

    /** Новый запуск опыта или уход с него — работа прошлого запуска на новом экране не нужна. */
    fun clear(): Unit = blocks.clear()
}

package shkurko.lab.coroutines.core.engine.model

import androidx.lifecycle.Lifecycle
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Экран, на котором идёт опыт, — для опытов про жизненный цикл (тема lifecycle). Блок [onScreen] запускается сейчас и
 * заново на каждом новом экране (поворот пересоздаёт его); внутри — [ScreenContext], как в Activity. Опыт и таймлайн
 * при этом живут дальше, как во ViewModel.
 */
class Screen(private val onNewScreen: () -> Unit = {}) {
    private val works = mutableListOf<ScreenWork>()
    private var current: Pair<CoroutineScope, Lifecycle>? = null

    /**
     * Работа экрана: сбор состояния, загрузка в lifecycleScope — то, что перезапускается с новым экраном.
     * [within] — сколько экран смотрят: настоящий экран живёт, пока открыт, а опыт должен кончиться сам.
     */
    fun onScreen(within: Duration, block: suspend ScreenContext.() -> Unit) {
        val work = ScreenWork(within, block)
        works += work
        current?.let { (scope, lifecycle) -> scope.start(work, lifecycle) }
    }

    /** Экран появился (открыли тему или повернули телефон) — запускаем его работу; посреди опыта — [onNewScreen]. */
    fun attach(scope: CoroutineScope, lifecycle: Lifecycle) {
        current = scope to lifecycle
        if (works.isNotEmpty()) onNewScreen()
        // копия: работа, которая кончилась сразу, убирает себя из списка
        works.toList().forEach { scope.start(it, lifecycle) }
    }

    /** Работа, которая кончилась сама (или вышло её время), на новом экране не нужна: опыта уже нет. */
    private fun CoroutineScope.start(work: ScreenWork, lifecycle: Lifecycle) = launch {
        withTimeoutOrNull(work.within) { ScreenContext(this, lifecycle).(work.block)() }
        works -= work
    }

    /** Экран исчез: его scope уже отменён вместе с ним. */
    fun detach() {
        current = null
    }

    /** Новый запуск опыта или уход с него — работа прошлого запуска на новом экране не нужна. */
    fun clear(): Unit = works.clear()
}

/**
 * Что видно внутри [Screen.onScreen] — как в Activity: [lifecycleScope] умирает вместе с экраном,
 * [lifecycle] — для `repeatOnLifecycle`.
 */
class ScreenContext(val lifecycleScope: CoroutineScope, val lifecycle: Lifecycle)

private class ScreenWork(val within: Duration, val block: suspend ScreenContext.() -> Unit)

package shkurko.lab.kit.updater

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Порядок обновления: проверить → скачать → готово к установке. Диалог рисует [state].
 * Проверки и загрузка идут в разных корутинах, поэтому каждый переход смотрит, какое состояние он меняет.
 *
 * @param latest что лежит в папке обновлений ([UpdateSource.latest]).
 * @param fetch скачать сборку ([UpdateSource.download]).
 */
internal class UpdateController(
    private val latest: suspend () -> UpdateState,
    private val fetch: suspend (UpdateState.Available, onProgress: (Int) -> Unit) -> UpdateState,
    private val lastCheck: LastCheck,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val state: StateFlow<UpdateState>
        field = MutableStateFlow<UpdateState>(UpdateState.Idle)

    /** Закрыть диалог: вернуться в покой. */
    fun dismiss() {
        state.value = UpdateState.Idle
    }

    /**
     * Проверить папку. На старте ([manual] = false) — не чаще раза в час после удачной проверки
     * ([UpdatePolicy.countsAsCheck]) и молча, если обновлений нет; вручную (тап по версии) — всегда
     * и с ответом «Последняя версия» или ошибкой. Сборка уже скачивается или скачана — проверять нечего.
     */
    suspend fun check(manual: Boolean) {
        val startedMs = now()
        if (state.value.hasBuild || !UpdatePolicy.shouldCheck(startedMs, lastCheck.ms, manual)) return
        if (manual) showUnlessHasBuild(UpdateState.Checking)
        try {
            val result = latest()
            if (UpdatePolicy.countsAsCheck(result)) lastCheck.ms = startedMs
            if (manual || result is UpdateState.Available) showUnlessHasBuild(result)
        } finally {
            // проверку отменили — без этого «Проверяю обновления» осталось бы на экране
            if (manual) state.compareAndSet(UpdateState.Checking, UpdateState.Idle)
        }
    }

    /** Скачать предложенную сборку. Предложения на экране уже нет (второй тап по «Скачать») — ничего не делаем. */
    suspend fun download(available: UpdateState.Available) {
        if (!state.compareAndSet(available, UpdateState.Downloading(0))) return
        state.value = fetch(available) { state.value = UpdateState.Downloading(it) }
    }

    private fun showUnlessHasBuild(next: UpdateState) {
        state.update { current -> if (current.hasBuild) current else next }
    }

    /** Сборка скачивается или уже скачана: проверка не должна закрыть этот диалог. */
    private val UpdateState.hasBuild get() = this is UpdateState.Downloading || this is UpdateState.Ready
}

/** Время последней удачной проверки, мс; хранится между запусками. */
internal interface LastCheck {
    var ms: Long
}

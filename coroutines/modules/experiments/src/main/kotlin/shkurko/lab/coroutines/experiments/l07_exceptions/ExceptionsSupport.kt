package shkurko.lab.coroutines.experiments.l07_exceptions

import java.io.IOException
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 7: подставки для опытов. Смотреть не обязательно.

/**
 * Сервер редактора фото, у которого упал список фильтров: `api.filters()` через 0.5s бросает IOException.
 * На вкладке «Код» виден только вызов — так же, как в карточках урока.
 */
class EditorApi(private val tracer: Tracer) {
    suspend fun filters(): String {
        tracer.pause(FILTERS_MS, "api.filters")
        throw IOException("сервер фильтров")
    }

    private companion object {
        const val FILTERS_MS = 500L
    }
}

/** `api` в коде опытов: и в теле опыта, и в функциях, которые он вызывает. */
val Tracer.api: EditorApi get() = EditorApi(this)

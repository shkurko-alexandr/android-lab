package shkurko.coroutinelab.testutil

import kotlinx.coroutines.CoroutineDispatcher
import shkurko.coroutinelab.core.DispatcherProvider

/** В тестах все «диспетчеры» — один TestDispatcher, чтобы работало виртуальное время. */
class TestDispatchers(dispatcher: CoroutineDispatcher) : DispatcherProvider {
    override val main = dispatcher
    override val default = dispatcher
    override val io = dispatcher
}

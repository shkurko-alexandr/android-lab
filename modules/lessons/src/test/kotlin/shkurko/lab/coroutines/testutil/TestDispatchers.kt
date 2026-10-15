package shkurko.lab.coroutines.testutil

import kotlinx.coroutines.CoroutineDispatcher
import shkurko.lab.coroutines.core.DispatcherProvider

/** В тестах все «диспетчеры» — один TestDispatcher, чтобы работало виртуальное время. */
class TestDispatchers(dispatcher: CoroutineDispatcher) : DispatcherProvider {
    override val main = dispatcher
    override val default = dispatcher
    override val io = dispatcher
}

package shkurko.lab.coroutines.lessons.testutil

import kotlinx.coroutines.CoroutineDispatcher
import shkurko.lab.coroutines.lessons.l04_dispatchers.DispatcherProvider

/** В тестах все «диспетчеры» — один TestDispatcher, чтобы работало виртуальное время. */
class TestDispatchers(dispatcher: CoroutineDispatcher) : DispatcherProvider {
    override val main = dispatcher
    override val default = dispatcher
    override val io = dispatcher
}

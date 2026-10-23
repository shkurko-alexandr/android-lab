package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabNavigatorTest {

    /** Запоминает, состояние каких экранов забыли. */
    private class FakeStateHolder : SaveableStateHolder {
        val removed = mutableListOf<Any>()

        @Composable
        override fun SaveableStateProvider(key: Any, content: @Composable () -> Unit) = content()

        override fun removeState(key: Any) {
            removed += key
        }
    }

    private val states = FakeStateHolder()
    private val stack = mutableStateListOf("home", "theory")
    private val nav = LabNavigator(stack, states)

    @Test
    fun `назад снимает экран и забывает его состояние`() {
        nav.open(Route.Part(0))
        nav.back()
        assertEquals(listOf("home", "theory"), stack)
        assertEquals(listOf<Any>("theory/part/0"), states.removed)
    }

    @Test
    fun `назад до экрана снимает всё над ним`() {
        nav.open(Route.Part(0))
        nav.open(Route.Topic(3))
        nav.backTo(Route.Theory)
        assertEquals(listOf("home", "theory"), stack)
    }

    @Test
    fun `назад до экрана, которого нет в стеке, ничего не ломает`() {
        nav.open(Route.Part(0))
        nav.backTo(Route.Part(5))
        assertEquals(listOf("home", "theory", "theory/part/0"), stack)
    }

    @Test
    fun `следующая тема в том же разделе — стек не растёт`() {
        nav.open(Route.Part(0))
        nav.open(Route.Topic(0))
        nav.showNextTopic(Route.Part(0), Route.Topic(1))
        nav.showNextTopic(Route.Part(0), Route.Topic(2))
        assertEquals(listOf("home", "theory", "theory/part/0", "theory/topic/2"), stack)
    }

    @Test
    fun `следующая тема в другом разделе — под ней её раздел`() {
        nav.open(Route.Part(0))
        nav.open(Route.Topic(2))
        nav.showNextTopic(Route.Part(1), Route.Topic(3))
        assertEquals(listOf("home", "theory", "theory/part/1", "theory/topic/3"), stack)
    }

    @Test
    fun `следующая тема после поиска — раздел подкладывается под тему`() {
        nav.open(Route.Search)
        nav.open(Route.Topic(4, 1))
        nav.showNextTopic(Route.Part(1), Route.Topic(5))
        assertEquals(listOf("home", "theory", "theory/part/1", "theory/topic/5"), stack)
    }
}

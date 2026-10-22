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
        nav.open("theory/part/0")
        nav.back()
        assertEquals(listOf("home", "theory"), stack)
        assertEquals(listOf<Any>("theory/part/0"), states.removed)
    }

    @Test
    fun `назад до экрана снимает всё над ним`() {
        nav.open("theory/part/0")
        nav.open("theory/topic/3")
        nav.backTo("theory")
        assertEquals(listOf("home", "theory"), stack)
    }

    @Test
    fun `назад до экрана, которого нет в стеке, ничего не ломает`() {
        nav.open("theory/part/0")
        nav.backTo("theory/part/5")
        assertEquals(listOf("home", "theory", "theory/part/0"), stack)
    }

    @Test
    fun `следующая тема в том же разделе — стек не растёт`() {
        nav.open("theory/part/0")
        nav.open("theory/topic/0")
        nav.showNextTopic("theory/part/0", "theory/topic/1")
        nav.showNextTopic("theory/part/0", "theory/topic/2")
        assertEquals(listOf("home", "theory", "theory/part/0", "theory/topic/2"), stack)
    }

    @Test
    fun `следующая тема в другом разделе — под ней её раздел`() {
        nav.open("theory/part/0")
        nav.open("theory/topic/2")
        nav.showNextTopic("theory/part/1", "theory/topic/3")
        assertEquals(listOf("home", "theory", "theory/part/1", "theory/topic/3"), stack)
    }

    @Test
    fun `следующая тема после поиска — раздел подкладывается под тему`() {
        nav.open("theory/search")
        nav.open("theory/topic/4/1")
        nav.showNextTopic("theory/part/1", "theory/topic/5")
        assertEquals(listOf("home", "theory", "theory/part/1", "theory/topic/5"), stack)
    }
}

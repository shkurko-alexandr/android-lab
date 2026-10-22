package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList

/**
 * Навигация намеренно простая: стек строк-маршрутов. «Назад» снимает верхний маршрут.
 * Маршруты теории: «theory» → «theory/part/1» → «theory/topic/5»; поиск — «theory/search» → «theory/topic/5/2».
 */
class LabNavigator internal constructor(
    private val backStack: SnapshotStateList<String>,
    /** Сохраняет состояние экранов в стеке (например, открытую карточку темы), пока поверх открыт другой. */
    internal val stateHolder: SaveableStateHolder,
) {
    val route: String get() = backStack.last()
    val canGoBack: Boolean get() = backStack.size > 1

    operator fun contains(route: String): Boolean = route in backStack

    fun open(route: String) {
        backStack.add(route)
    }

    fun back() {
        val closed = backStack.removeAt(backStack.lastIndex)
        // Экран закрыт насовсем — забываем его состояние, иначе тема при следующем открытии
        // вернётся на старую карточку, а не на первую непрочитанную.
        if (closed !in backStack) stateHolder.removeState(closed)
    }

    /** Назад до [route]; если его нет в стеке — ничего не делаем (иначе сняли бы всё до пустого стека). */
    fun backTo(route: String) {
        if (route !in backStack) return
        while (backStack.last() != route) back()
    }

    /** Открыть раздел так, чтобы под ним был список разделов «theory», без лишних экранов в стеке. */
    fun showPart(partRoute: String) {
        backTo(THEORY)
        open(partRoute)
    }

    /**
     * Переход «Следующая тема»: под темой всегда лежит список тем её раздела, поэтому «назад» из следующей
     * темы ведёт к её разделу, а стек не растёт от темы к теме.
     */
    fun showNextTopic(partRoute: String, topicRoute: String) {
        if (partRoute in backStack) backTo(partRoute) else showPart(partRoute)
        open(topicRoute)
    }

    internal companion object {
        const val THEORY = "theory"
    }
}

@Composable
fun rememberLabNavigator(start: String = "home"): LabNavigator {
    val backStack = rememberSaveable(saver = backStackSaver) { mutableStateListOf(start) }
    val stateHolder = rememberSaveableStateHolder()
    return remember(backStack, stateHolder) { LabNavigator(backStack, stateHolder) }
}

private val backStackSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

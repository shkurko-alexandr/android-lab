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
 * Навигация намеренно простая: стек экранов [Route] (хранится строками [Route.path]). «Назад» снимает верхний.
 * Теория: Theory → Part → Topic; поиск — Search → Topic с карточкой.
 */
class LabNavigator internal constructor(
    private val backStack: SnapshotStateList<String>,
    /** Сохраняет состояние экранов в стеке (например, открытую карточку темы), пока поверх открыт другой. */
    internal val stateHolder: SaveableStateHolder,
) {
    /** Верхний экран; незнакомая строка (сохранена старой версией) — главный. */
    val route: Route get() = Route.parse(backStack.last()) ?: Route.Home
    val canGoBack: Boolean get() = backStack.size > 1

    operator fun contains(route: Route): Boolean = route.path in backStack

    fun open(route: Route) {
        backStack.add(route.path)
    }

    fun back() {
        val closed = backStack.removeAt(backStack.lastIndex)
        // Экран закрыт насовсем — забываем его состояние, иначе тема при следующем открытии
        // вернётся на старую карточку, а не на первую непрочитанную.
        if (closed !in backStack) stateHolder.removeState(closed)
    }

    /** Назад до [route]; если его нет в стеке — ничего не делаем (иначе сняли бы всё до пустого стека). */
    fun backTo(route: Route) {
        if (route !in this) return
        while (backStack.last() != route.path) back()
    }

    /** Открыть раздел так, чтобы под ним был список разделов «theory», без лишних экранов в стеке. */
    fun showPart(part: Route.TheoryPart) {
        backTo(Route.Theory)
        open(part)
    }

    /**
     * Переход «Следующая тема»: под темой всегда лежит список тем её раздела, поэтому «назад» из следующей
     * темы ведёт к её разделу, а стек не растёт от темы к теме.
     */
    fun showNextTopic(part: Route.TheoryPart, topic: Route.TheoryTopic) {
        if (part in this) backTo(part) else showPart(part)
        open(topic)
    }
}

@Composable
fun rememberLabNavigator(start: Route = Route.Home): LabNavigator {
    val backStack = rememberSaveable(saver = backStackSaver) { mutableStateListOf(start.path) }
    val stateHolder = rememberSaveableStateHolder()
    return remember(backStack, stateHolder) { LabNavigator(backStack, stateHolder) }
}

private val backStackSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

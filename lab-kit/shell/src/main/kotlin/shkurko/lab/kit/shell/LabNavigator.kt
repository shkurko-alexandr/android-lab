package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.serializer

/**
 * Навигация намеренно простая: стек экранов [Route] — список Navigation 3, «назад» снимает верхний. Его рисует
 * `NavDisplay` в [LabShell]; состояние закрытого экрана Navigation 3 забывает сам — тема при следующем открытии
 * начнётся с первой непрочитанной карточки, а не со старой. Теория: Theory → Part → Topic; поиск — Search → Topic.
 */
class LabNavigator internal constructor(internal val backStack: MutableList<NavKey>) {
    val route: Route get() = backStack.last() as Route
    val canGoBack: Boolean get() = backStack.size > 1

    operator fun contains(route: Route): Boolean = route in backStack

    fun open(route: Route) {
        backStack += route
    }

    fun back() {
        if (canGoBack) backStack.removeAt(backStack.lastIndex)
    }

    /** Назад до [route]; если его нет в стеке — ничего не делаем (иначе сняли бы всё до пустого стека). */
    fun backTo(route: Route) {
        if (route !in this) return
        while (backStack.last() != route) back()
    }

    /** Открыть раздел так, чтобы под ним был список разделов «theory», без лишних экранов в стеке. */
    fun showPart(part: Route.TheoryPart) {
        backTo(Route.Theory)
        open(part)
    }

    /**
     * Переход в соседнюю тему («Следующая тема», жест через край темы): под темой всегда лежит список тем её
     * раздела, поэтому «назад» из неё ведёт к её разделу, а стек не растёт от темы к теме.
     */
    fun showTopic(part: Route.TheoryPart, topic: Route.TheoryTopic) {
        if (part in this) backTo(part) else showPart(part)
        open(topic)
    }

    /** Раздел курса поверх главного — из финала теории («К опытам»). */
    fun showOverHome(route: Route) {
        backTo(Route.Home)
        open(route)
    }
}

@Composable
fun rememberLabNavigator(start: Route = Route.Home): LabNavigator {
    val backStack = rememberSaveable(saver = backStackSaver(start)) { mutableStateListOf<NavKey>(start) }
    return remember(backStack) { LabNavigator(backStack) }
}

/**
 * Стек сохраняется ключами Navigation 3 (`@Serializable`). Не `rememberNavBackStack`: экран, которого новая версия
 * не знает (стек сохранила старая), он не прочитал бы и уронил приложение — здесь такой ключ пропускается.
 */
private fun backStackSaver(start: Route) = listSaver<SnapshotStateList<NavKey>, SavedState>(
    save = { stack -> stack.map { encodeToSavedState(serializer<Route>(), it as Route) } },
    restore = { saved ->
        saved.mapNotNull { runCatching { decodeFromSavedState(serializer<Route>(), it) }.getOrNull() }
            .ifEmpty { listOf(start) }
            .toMutableStateList<NavKey>()
    },
)

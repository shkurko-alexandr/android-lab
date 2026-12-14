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

    /** Назад к списку [list]; его нет в стеке (сюда пришли из поиска) — открываем поверх. */
    fun showList(list: Route) {
        if (list in this) backTo(list) else open(list)
    }

    /** [screen] вместо текущего: «назад» ведёт туда же, куда вёл из прежнего, и стек не растёт. */
    fun replace(screen: Route) {
        back()
        open(screen)
    }

    /**
     * Соседний урок или тема («Далее», жест через край) вместо текущей; [list] — список, в котором лежит [screen].
     * Пришли из такого списка — он меняется на [list]: «назад» ведёт к списку соседа, даже через границу раздела.
     * Пришли из поиска, справочника, по ссылке — под соседом остаётся тот экран.
     */
    fun showNeighbour(screen: Route, list: Route) {
        back()
        if (route::class == list::class) replace(list)
        open(screen)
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

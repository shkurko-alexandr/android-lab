package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import shkurko.lab.kit.designsystem.component.LabIcons

/**
 * Домик «на главный» в верхней панели экранов теории: нужен часто, поэтому на виду, а не в меню.
 */
@Composable
internal fun HomeAction(onHome: () -> Unit) {
    IconButton(onClick = onHome) {
        Icon(LabIcons.Home, contentDescription = "На главный")
    }
}

/**
 * Меню «⋮» в верхней панели — редкие действия экрана (сброс прогресса, ночная тема).
 * [items] получает `close`: пункт сам закрывает меню. Состояние внутри [items] (`remember`) живёт,
 * пока меню открыто, — при следующем открытии оно начнётся заново.
 */
@Composable
internal fun OverflowMenu(items: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(LabIcons.MoreVert, contentDescription = "Ещё")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items { open = false }
        }
    }
}

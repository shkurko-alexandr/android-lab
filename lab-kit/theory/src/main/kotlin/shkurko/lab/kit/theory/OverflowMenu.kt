package shkurko.lab.kit.theory

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.NightPaletteItems
import shkurko.lab.kit.designsystem.theme.NightPalette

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
 * Меню «⋮» в верхней панели экранов теории — редкие действия, одинаковые на всех экранах:
 * ночная тема (только в тёмной теме: у светлой палитр нет) и сброс прогресса.
 * Пункт «Ночная тема» открывает выбор палитры в том же меню.
 *
 * @param nightPalette текущая ночная тема; null — пункта нет.
 * @param resetLabel пункт сброса: «Сбросить прогресс темы» / «… раздела».
 */
@Composable
internal fun OverflowMenu(
    nightPalette: NightPalette?,
    onNightPalette: (NightPalette) -> Unit,
    resetLabel: String,
    onReset: () -> Unit,
    resetEnabled: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    // вместо пунктов меню — выбор палитры; при закрытии меню сбрасывается
    var palettes by remember { mutableStateOf(false) }
    val close = {
        open = false
        palettes = false
    }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(LabIcons.MoreVert, contentDescription = "Ещё")
        }
        DropdownMenu(expanded = open, onDismissRequest = close) {
            if (palettes && nightPalette != null) {
                NightPaletteItems(nightPalette) { palette ->
                    onNightPalette(palette)
                    close()
                }
                return@DropdownMenu
            }
            if (nightPalette != null && isSystemInDarkTheme()) {
                DropdownMenuItem(
                    text = { Text("Ночная тема") },
                    onClick = { palettes = true },
                    leadingIcon = { Icon(LabIcons.DarkMode, contentDescription = null) },
                    trailingIcon = { Text(nightPalette.title, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                )
            }
            DropdownMenuItem(
                text = { Text(resetLabel) },
                onClick = {
                    close()
                    onReset()
                },
                leadingIcon = { Icon(LabIcons.Restart, contentDescription = null) },
                enabled = resetEnabled,
            )
        }
    }
}

/** Подтверждение сброса из меню «⋮»: [what] — «темы» / «раздела», [title] — её название. Сброс закрывает диалог. */
@Composable
internal fun ResetProgressDialog(what: String, title: String, onReset: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сбросить прогресс $what?") },
        text = { Text("Карточки $what \"$title\" снова станут непрочитанными.") },
        confirmButton = {
            TextButton(onClick = {
                onReset()
                onDismiss()
            }) { Text("Сбросить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

package shkurko.lab.kit.designsystem.menu

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Меню «⋮» в верхней панели экранов теории и опытов — редкие действия, одинаковые на всех экранах:
 * ночная тема (только в тёмной теме: у светлой палитр нет) и сброс прогресса.
 * Пункт «Ночная тема» открывает выбор палитры в том же меню.
 *
 * @param nightPalette текущая ночная тема.
 * @param resetLabel пункт сброса: «Сбросить прогресс темы» / «… раздела»; null — пункта нет.
 * @param resetEnabled false — сбрасывать нечего, пункт неактивен.
 * Пунктов нет (светлая тема, без сброса) — нет и самого меню.
 */
@Composable
fun OverflowMenu(
    nightPalette: NightPalette,
    onNightPalette: (NightPalette) -> Unit,
    modifier: Modifier = Modifier,
    resetLabel: String? = null,
    onReset: () -> Unit = {},
    resetEnabled: Boolean = true,
) {
    val darkTheme = isSystemInDarkTheme()
    if (!hasOverflowMenu(darkTheme, resetLabel)) return
    var open by remember { mutableStateOf(false) }
    // вместо пунктов меню — выбор палитры; при закрытии меню сбрасывается
    var palettes by remember { mutableStateOf(false) }
    val close = {
        open = false
        palettes = false
    }
    Box(modifier) {
        IconButton(onClick = { open = true }) {
            Icon(LabIcons.MoreVert, contentDescription = "Ещё")
        }
        DropdownMenu(expanded = open, onDismissRequest = close) {
            if (palettes) {
                NightPaletteItems(nightPalette) { palette ->
                    onNightPalette(palette)
                    close()
                }
                return@DropdownMenu
            }
            if (darkTheme) {
                DropdownMenuItem(
                    text = { Text("Ночная тема") },
                    onClick = { palettes = true },
                    leadingIcon = { Icon(LabIcons.DarkMode, contentDescription = null) },
                    trailingIcon = { Text(nightPalette.title, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                )
            }
            if (resetLabel != null) {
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
}

/** Есть ли в «⋮» хоть один пункт: ночная тема — только в тёмной теме, сброс — когда у экрана есть [resetLabel]. */
internal fun hasOverflowMenu(darkTheme: Boolean, resetLabel: String?): Boolean = darkTheme || resetLabel != null

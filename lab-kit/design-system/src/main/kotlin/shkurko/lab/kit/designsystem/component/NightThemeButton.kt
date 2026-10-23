package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Выбор ночной темы на главном экране: плитка «луна + название темы» справа от названия приложения,
 * по высоте блока «название + версия» (высоту задаёт [modifier], например `fillMaxHeight()`).
 * [compact] — только значок луны, как остальные значки панели (сжатая шапка при прокрутке).
 * Выбор — в выпадающем меню рядом с кнопкой, применяется сразу. Показывать только в тёмной теме: у светлой палитр нет.
 */
@Composable
fun NightThemeButton(
    current: NightPalette,
    onSelect: (NightPalette) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        if (compact) {
            IconButton(onClick = { open = true }) {
                Icon(LabIcons.DarkMode, contentDescription = "Ночная тема: " + current.title)
            }
        } else {
            NightThemeTile(current) { open = true }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            NightPaletteItems(current) { palette ->
                onSelect(palette)
                open = false
            }
        }
    }
}

/** Плитка «луна + название темы»; высоту задаёт блок рядом. */
@Composable
private fun NightThemeTile(current: NightPalette, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxHeight().widthIn(min = 64.dp),
    ) {
        Column(
            Modifier.padding(LabTheme.spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(LabIcons.DarkMode, contentDescription = "Ночная тема", tint = MaterialTheme.colorScheme.primary)
            Text(
                current.title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Пункты выбора ночной темы — для любого выпадающего меню (плитка на главном, «⋮» на экране темы).
 * Кружок акцента — видно, какая тема, ещё до выбора; у текущей — галочка.
 */
@Composable
fun NightPaletteItems(current: NightPalette, onSelect: (NightPalette) -> Unit) {
    NightPalette.entries.forEach { palette ->
        DropdownMenuItem(
            text = { Text(palette.title) },
            onClick = { onSelect(palette) },
            leadingIcon = {
                Box(Modifier.size(14.dp).clip(CircleShape).background(palette.scheme.primary))
            },
            trailingIcon = if (palette == current) {
                { Icon(LabIcons.CheckCircle, contentDescription = "Выбрана", modifier = Modifier.size(18.dp)) }
            } else {
                null
            },
        )
    }
}

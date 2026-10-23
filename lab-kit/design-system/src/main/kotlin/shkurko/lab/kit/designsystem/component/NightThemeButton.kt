package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Выбор ночной темы: кнопка с луной и выпадающее меню рядом с ней (не диалог на весь экран).
 * [showTitle] — рядом с луной название темы мелким шрифтом (главный экран); на карточке — только значок.
 * Выбор применяется сразу; виден, когда на телефоне тёмная тема — об этом подсказка в меню.
 */
@Composable
fun NightThemeButton(
    current: NightPalette,
    onSelect: (NightPalette) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false,
    /** Цвет луны без названия — приглушённый, под фон карточки. */
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        if (showTitle) {
            TextButton(onClick = { open = true }) {
                Icon(LabIcons.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    current.title,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = LabTheme.spacing.xs),
                )
            }
        } else {
            // мелкий и приглушённый, чтобы не спорить с текстом карточки
            IconButton(onClick = { open = true }, modifier = Modifier.size(32.dp)) {
                Icon(
                    LabIcons.DarkMode,
                    contentDescription = "Ночная тема: " + current.title,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            NightPalette.entries.forEach { palette ->
                DropdownMenuItem(
                    text = { Text(palette.title) },
                    onClick = {
                        onSelect(palette)
                        open = false
                    },
                    // кружок акцента — видно, какая тема, ещё до выбора; у текущей — галочка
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
            HorizontalDivider()
            Row(Modifier.padding(horizontal = LabTheme.spacing.l, vertical = LabTheme.spacing.s)) {
                Text(
                    "Видно в тёмной теме телефона",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

package shkurko.lab.kit.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Строка «Ночная тема · Янтарь ›» внизу главного экрана: мелким текстом, по нажатию — список палитр.
 * Выбор применяется сразу (LabShell передаёт его в LabAppTheme), но виден, только когда на телефоне тёмная тема.
 */
@Composable
internal fun NightThemePicker(current: NightPalette, onSelect: (NightPalette) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = true }) {
        Text(
            "Ночная тема · " + current.title + " ›",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Ночная тема") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
                    Column(Modifier.selectableGroup()) {
                        NightPalette.entries.forEach { palette ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .selectable(
                                        selected = palette == current,
                                        role = Role.RadioButton,
                                        onClick = { onSelect(palette) },
                                    )
                                    .padding(vertical = LabTheme.spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = palette == current, onClick = null)
                                // кружок акцента палитры — видно, какая она, ещё до выбора
                                Column(
                                    Modifier
                                        .padding(start = LabTheme.spacing.s)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(palette.scheme.primary),
                                ) {}
                                Text(palette.title, modifier = Modifier.padding(start = LabTheme.spacing.s))
                            }
                        }
                    }
                    Text(
                        "Видно, когда на телефоне включена тёмная тема.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Готово") } },
        )
    }
}

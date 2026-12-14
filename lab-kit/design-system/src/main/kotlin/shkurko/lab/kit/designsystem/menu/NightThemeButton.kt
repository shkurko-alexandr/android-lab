package shkurko.lab.kit.designsystem.menu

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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlin.math.roundToInt
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Выбор ночной темы на главном экране: плитка «луна + название темы» справа от названия приложения,
 * по высоте блока «название + версия» (высоту задаёт [modifier], например `fillMaxHeight()`).
 * [collapse] — насколько свёрнута шапка (0..1): плитка плавно становится обычным значком панели —
 * фон и подпись исчезают, луна из акцентной становится цвета значков.
 * Выбор — в выпадающем меню рядом с кнопкой, применяется сразу. Показывать только в тёмной теме: у светлой палитр нет.
 */
@Composable
fun NightThemeButton(
    current: NightPalette,
    onSelect: (NightPalette) -> Unit,
    modifier: Modifier = Modifier,
    collapse: Float = 0f,
) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(modifier) {
        Surface(
            onClick = { open = true },
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainerHigh.copy(alpha = 1 - collapse),
            modifier = Modifier.fillMaxHeight().widthIn(min = lerp(TILE_WIDTH, ICON_BUTTON_SIZE, collapse)),
        ) {
            Column(
                Modifier.padding(horizontal = LabTheme.spacing.s),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    LabIcons.DarkMode,
                    contentDescription = "Ночная тема: " + current.title,
                    tint = lerp(colors.primary, colors.onSurfaceVariant, collapse),
                )
                // подпись складывается и бледнеет быстрее, чем сворачивается шапка
                Text(
                    current.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val left = 1 - collapse
                            layout((placeable.width * left).roundToInt(), (placeable.height * left).roundToInt()) {
                                placeable.place(0, 0)
                            }
                        }
                        .graphicsLayer { alpha = (1 - 2 * collapse).coerceIn(0f, 1f) },
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            NightPaletteItems(current) { palette ->
                onSelect(palette)
                open = false
            }
        }
    }
}

/** Ширина плитки в развёрнутой шапке и размер обычной кнопки-значка — в свёрнутой. */
private val TILE_WIDTH = 64.dp
private val ICON_BUTTON_SIZE = 48.dp

/**
 * Пункты выбора ночной темы — для любого выпадающего меню (плитка на главном, «⋮» на экране темы).
 * Кружок акцента — видно, какая тема, ещё до выбора; у текущей — галочка.
 */
@Suppress("ModifierMissing") // пункты чужого меню: своего корня, куда отдать modifier, нет
@Composable
internal fun NightPaletteItems(current: NightPalette, onSelect: (NightPalette) -> Unit) {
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

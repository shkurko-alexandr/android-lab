package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Звено «хлебных крошек». [onClick] = null — звено не кликается (обычно последнее, текущее). */
class Crumb(val label: String, val onClick: (() -> Unit)? = null)

/**
 * Путь для глубоких экранов — надстрочка над названием (LabScaffold с overline): «Теория › Основы»,
 * звенья кликабельны. Три уровня крошек в одну строку с названием на телефоне не помещаются.
 * [extra] — что показать после крошек (например, прогресс по темам раздела точками).
 * Крошки — акцентным цветом: так путь отличается от названия.
 */
@Composable
fun PathLine(path: List<Crumb>, modifier: Modifier = Modifier, extra: @Composable () -> Unit = {}) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        path.forEachIndexed { index, crumb ->
            if (index > 0) {
                Icon(
                    LabIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = crumb.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .then(if (crumb.onClick != null) Modifier.clickable(onClick = crumb.onClick) else Modifier)
                    .padding(horizontal = 2.dp),
            )
        }
        extra()
    }
}

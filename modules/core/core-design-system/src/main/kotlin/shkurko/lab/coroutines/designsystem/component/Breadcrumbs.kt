package shkurko.lab.coroutines.designsystem.component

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
 * Лёгкие «хлебные крошки»: Теория › Корутины.
 * Предыдущие звенья приглушены и кликабельны, текущее — обычным цветом.
 * Рассчитаны на слот заголовка в верхней панели (LabScaffold с titleContent).
 */
@Composable
fun Breadcrumbs(crumbs: List<Crumb>, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        crumbs.forEachIndexed { index, crumb ->
            val current = index == crumbs.lastIndex
            if (index > 0) {
                Icon(
                    LabIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = crumb.label,
                color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = current)
                    .clip(MaterialTheme.shapes.small)
                    .then(if (crumb.onClick != null) Modifier.clickable(onClick = crumb.onClick) else Modifier)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

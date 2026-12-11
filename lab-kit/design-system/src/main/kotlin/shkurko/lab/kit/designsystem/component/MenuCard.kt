package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Пункт меню: карточка с ListItem внутри (M3: «list item» = иконка + заголовок + подпись + шеврон).
 * [progress] — строка прогресса и полоска с процентом под подписью; всё пройдено — зелёным.
 */
@Composable
fun MenuCard(
    title: String,
    subtitle: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: MenuProgress? = null,
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
            supportingContent = {
                Column {
                    Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (progress != null) MenuProgressLines(progress)
                }
            },
            leadingContent = leading,
            trailingContent = { Icon(LabIcons.ChevronRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun MenuProgressLines(progress: MenuProgress) {
    Column {
        val done = LabTheme.colors.running
        Text(
            progress.text,
            color = if (progress.complete) done else Color.Unspecified,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.padding(top = LabTheme.spacing.s), verticalAlignment = Alignment.CenterVertically) {
            val color = if (progress.complete) done else MaterialTheme.colorScheme.primary
            LinearProgressIndicator(
                progress = { progress.percent / 100f },
                color = color,
                trackColor = color.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
                modifier = Modifier.weight(1f),
            )
            CounterText(
                "${progress.percent} %",
                widest = "100 %",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
    }
}

package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Карточка раздела в списке разделов — теории или модулей уроков: номер, название, о чём, состав
 * («5 тем · 63 карточки»), прогресс в процентах; пройдено всё — галочка с подписью [doneDescription].
 * Акцент — tertiary: не путать со списком тем или уроков внутри раздела (primary).
 */
@Composable
fun SectionCard(
    number: Int,
    title: String,
    subtitle: String,
    contents: String,
    done: Int,
    total: Int,
    doneDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val complete = done == total
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(
                number,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    contents,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = LabTheme.spacing.xs),
                )
                ProgressLine(
                    done,
                    total,
                    Modifier.padding(top = LabTheme.spacing.s),
                    percent = true,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Icon(
                if (complete) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (complete) doneDescription else null,
                tint = if (complete) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

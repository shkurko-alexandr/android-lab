package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Пункт меню: значок, заголовок с подписью, шеврон. Ряд свой, а не ListItem из M3: тот ставит значок и шеврон
 * высокой плитки по верху, а в списках разделов и уроков они по центру.
 * [progress] — строка прогресса и полоска с процентом под подписью; всё пройдено — зелёным.
 * [resume] — плашка «Продолжить» внизу карточки со своим нажатием; null — продолжать нечего.
 */
@Composable
fun MenuCard(
    title: String,
    subtitle: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: MenuProgress? = null,
    resume: MenuResume? = null,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = LabTheme.spacing.l, vertical = LabTheme.spacing.m),
            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (progress != null) MenuProgressLines(progress)
            }
            Icon(
                LabIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (resume != null) ResumeRow(resume)
    }
}

/** «Продолжить» в карточке раздела: [place] — где остановился («Урок 18 · Ошибка идёт вверх»). */
class MenuResume(val place: String, val onClick: () -> Unit)

/** Слева ▶ в колонке значков, шеврона нет: «›» — открыть раздел, «▶» — сразу продолжить. */
@Composable
private fun ResumeRow(resume: MenuResume) {
    Surface(
        onClick = resume.onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = LabTheme.spacing.l, vertical = LabTheme.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LabIcons.Play, contentDescription = null)
            Column {
                Text("Продолжить", style = MaterialTheme.typography.labelLarge)
                Text(
                    resume.place,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MenuProgressLines(progress: MenuProgress) {
    Column {
        val done = LabTheme.colors.running
        Text(
            progress.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (progress.complete) done else MaterialTheme.colorScheme.onSurfaceVariant,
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

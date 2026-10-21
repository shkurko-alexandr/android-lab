package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.ProgressTitle
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Корень теории: список разделов (Основы, Корутины, …) с объёмом и прогрессом.
 * Акцент экрана разделов — tertiary, чтобы не путать его с экраном тем (там primary).
 */
@Composable
fun PartsScreen(
    theory: Theory,
    progress: ReadProgress,
    onBack: () -> Unit,
    onOpenPart: (index: Int) -> Unit,
    onSearch: () -> Unit,
    feedbackPending: Int = 0,
    onExportFeedback: (() -> Unit)? = null,
) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }

    val read = theory.parts.sumOf { it.readCount(readIds) }
    // освоено = прочитаны все карточки
    val partsDone = theory.parts.count { it.readCount(readIds) == it.cardCount }
    val topicsDone = theory.topics.count { it.readCount(readIds) == it.cards.size }
    val partColor = MaterialTheme.colorScheme.tertiary

    LabScaffold(
        titleContent = { ProgressTitle("Теория", read * 100 / theory.cardCount.coerceAtLeast(1)) },
        onBack = onBack,
        actions = {
            IconButton(onClick = onSearch) {
                Icon(LabIcons.Search, contentDescription = "Поиск по карточкам")
            }
            IconButton(onClick = { confirmReset = true }, enabled = read > 0) {
                Icon(LabIcons.Restart, contentDescription = "Сбросить прогресс")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(
                start = LabTheme.spacing.screen,
                end = LabTheme.spacing.screen,
                bottom = LabTheme.spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            item {
                Column(Modifier.padding(bottom = LabTheme.spacing.s)) {
                    Text(
                        "Разделы идут от простого к сложному. Внутри — темы, в темах — карточки по одной. " +
                            "Карточка считается прочитанной, когда ты перешёл к следующей, вопрос — когда открыл ответ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        Modifier.padding(top = LabTheme.spacing.l),
                        horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.l),
                    ) {
                        Stat("Разделы", partsDone, theory.parts.size, partColor, Modifier.weight(1f))
                        Stat("Темы", topicsDone, theory.topics.size, partColor, Modifier.weight(1f))
                    }
                    Stat(
                        "Карточки",
                        read,
                        theory.parts.sumOf { it.cardCount },
                        partColor,
                        Modifier.padding(top = LabTheme.spacing.m),
                    )
                }
            }
            itemsIndexed(theory.parts, key = { _, part -> part.id }) { index, part ->
                PartCard(index + 1, part, part.readCount(readIds)) { onOpenPart(index) }
            }
            // Запасной канал отзывов: если до Google-таблицы не достучаться — отправить файлом
            if (onExportFeedback != null) {
                item {
                    OutlinedButton(
                        onClick = onExportFeedback,
                        modifier = Modifier.fillMaxWidth().padding(top = LabTheme.spacing.m),
                    ) {
                        Text(
                            if (feedbackPending > 0) {
                                "Отзывы файлом · не отправлено: $feedbackPending"
                            } else {
                                "Отправить отзывы файлом"
                            },
                        )
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Сбросить прогресс?") },
            text = { Text("Все карточки снова станут непрочитанными.") },
            confirmButton = {
                TextButton(onClick = {
                    progress.resetAll()
                    confirmReset = false
                }) { Text("Сбросить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Отмена") }
            },
        )
    }
}

/** Раздел: название, о чём он, «5 тем · 63 карточки», прогресс в процентах. */
@Composable
private fun PartCard(number: Int, part: TheoryPart, read: Int, onClick: () -> Unit) {
    val done = read == part.cardCount
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(
                number,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(part.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (part.optional) "${part.subtitle} · необязательно" else part.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${plural(part.topics.size, "тема", "темы", "тем")} · " +
                        plural(part.cardCount, "карточка", "карточки", "карточек"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = LabTheme.spacing.xs),
                )
                ProgressLine(
                    read,
                    part.cardCount,
                    Modifier.padding(top = LabTheme.spacing.s),
                    percent = true,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Icon(
                if (done) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (done) "Прочитано" else null,
                tint = if (done) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Счётчик над списком: подпись «Разделы» и полоска «1 / 5». Освоенным считается всё, что прочитано целиком. */
@Composable
private fun Stat(label: String, done: Int, total: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
        ProgressLine(done, total, Modifier.padding(top = LabTheme.spacing.xs), color = color)
    }
}

/** «1 тема», «3 темы», «5 тем» — русское склонение по числу. */
internal fun plural(n: Int, one: String, few: String, many: String): String {
    val word = when {
        n % 100 in 11..14 -> many
        n % 10 == 1 -> one
        n % 10 in 2..4 -> few
        else -> many
    }
    return "$n $word"
}

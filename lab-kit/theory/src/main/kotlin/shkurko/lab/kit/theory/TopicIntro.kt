package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Стартовый экран темы: зачем она и какие в ней карточки. У первой темы раздела сверху — ещё и о разделе,
 * чтобы при входе в новый раздел было видно, куда попал. Любой тап по экрану (кроме левого края) — [startAction].
 */
@Composable
internal fun TopicIntro(theory: Theory, topic: TheoryTopic, readIds: Set<String>) {
    val part = theory.partOf(topic)
    // свой фон — чтобы стартовый экран сразу отличался от карточек
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val muted = content.copy(alpha = 0.72f)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = content,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        // что нажать, говорит кнопка внизу — подсказка на карточке её только повторяла
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(LabTheme.spacing.l + LabTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
            // раздел подписан на каждой теме — чтобы закрепился в голове; описание — только у первой
            Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
                Text(
                    "Раздел " + (theory.parts.indexOf(part) + 1) + " · " + part.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (part.topics.first() == topic) {
                    Text(
                        (part.about ?: part.subtitle).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted,
                    )
                }
            }
            HorizontalDivider(color = content.copy(alpha = 0.2f))
            Column {
                Text(
                    "Тема " + (part.topics.indexOf(topic) + 1) + " из " + part.topics.size,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(topic.title, style = MaterialTheme.typography.headlineSmall)
            }
            ParagraphText((topic.about ?: topic.subtitle).replaceFirstChar { it.uppercase() })
            Column {
                Text(
                    cardsCount(topic.cards.size).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                )
                topic.cards.forEach { card ->
                    val read = card.id in readIds
                    Row(
                        Modifier.padding(vertical = LabTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (read) LabIcons.CheckCircle else LabIcons.ChevronRight,
                            contentDescription = if (read) "Прочитано" else null,
                            tint = if (read) LabTheme.colors.running else muted,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            card.title,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = LabTheme.spacing.s),
                        )
                    }
                }
            }
        }
    }
}

package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Стартовый экран темы — как у теории: номер темы, о чём она и список опытов с ✓ у пройденных. */
@Composable
internal fun ExperimentTopicIntro(
    topic: ExperimentTopic,
    topicCount: Int,
    experiments: List<Experiment>,
    isRan: (Int) -> Boolean,
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val muted = content.copy(alpha = 0.72f)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = content,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(LabTheme.spacing.l + LabTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
            Column {
                Text(
                    "Тема ${topic.number} из $topicCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(topic.title, style = MaterialTheme.typography.headlineSmall)
            }
            Text(topic.summary, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider(color = content.copy(alpha = 0.2f))
            Column {
                Text(
                    experimentsCount(experiments.size).replaceFirstChar { it.uppercase() } +
                        " · пройдено ${experiments.indices.count(isRan)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                )
                experiments.forEachIndexed { i, experiment ->
                    Row(
                        Modifier.padding(vertical = LabTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // номер и галочка — в одной ячейке по центру: названия опытов стоят ровно, «10» влезает
                        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            if (isRan(i)) {
                                Icon(
                                    LabIcons.CheckCircle,
                                    contentDescription = "Пройден",
                                    tint = LabTheme.colors.running,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = muted)
                            }
                        }
                        Text(
                            experiment.title,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = LabTheme.spacing.s),
                        )
                    }
                }
            }
        }
    }
}

private fun experimentsCount(n: Int): String {
    val word = when {
        n % 100 in 11..14 -> "опытов"
        n % 10 == 1 -> "опыт"
        n % 10 in 2..4 -> "опыта"
        else -> "опытов"
    }
    return "$n $word"
}

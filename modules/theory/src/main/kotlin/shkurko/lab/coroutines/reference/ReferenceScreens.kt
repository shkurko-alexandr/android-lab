package shkurko.lab.coroutines.reference

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import shkurko.lab.coroutines.designsystem.component.CodeBlock
import shkurko.lab.coroutines.designsystem.component.CodeTone
import shkurko.lab.coroutines.designsystem.component.LabScaffold
import shkurko.lab.coroutines.designsystem.component.SectionHeader
import shkurko.lab.coroutines.designsystem.theme.LabTheme

@Composable
fun BestPracticesScreen(onBack: () -> Unit) {
    LabScaffold(title = "Best practices", onBack = onBack) { padding ->
        ReferenceList(Modifier.padding(padding)) {
            bestPractices.forEach { section ->
                item { SectionHeader(section.title) }
                items(section.practices, key = { section.title + it.title }) { PracticeCard(it) }
            }
        }
    }
}

@Composable
private fun PracticeCard(practice: Practice) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(LabTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            Text(practice.title, style = MaterialTheme.typography.titleMedium)
            Text(practice.why, style = MaterialTheme.typography.bodyMedium)
            practice.bad?.let { CodeBlock(it, label = "✗ Плохо", tone = CodeTone.Bad) }
            practice.good?.let { CodeBlock(it, label = "✓ Хорошо", tone = CodeTone.Good) }
            practice.lesson?.let { LessonRef(it) }
        }
    }
}

/** Общий список справочных экранов: отступы от краёв и между карточками. */
@Composable
private fun ReferenceList(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = LabTheme.spacing.screen,
            end = LabTheme.spacing.screen,
            bottom = LabTheme.spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        content = content,
    )
}

@Composable
private fun LessonRef(lesson: String) {
    Text(
        "Урок: $lesson",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = LabTheme.spacing.xs),
    )
}

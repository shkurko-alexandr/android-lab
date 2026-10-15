package shkurko.coroutinelab.reference

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontStyle
import shkurko.coroutinelab.designsystem.component.CodeBlock
import shkurko.coroutinelab.designsystem.component.CodeTone
import shkurko.coroutinelab.designsystem.component.LabIcons
import shkurko.coroutinelab.designsystem.component.LabScaffold
import shkurko.coroutinelab.designsystem.component.SectionHeader
import shkurko.coroutinelab.designsystem.theme.LabTheme

@Composable
fun GlossaryScreen(onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sections = glossary.mapNotNull { section ->
        val terms = section.terms.filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true) || it.definition.contains(query, ignoreCase = true)
        }
        if (terms.isEmpty()) null else section.copy(terms = terms)
    }

    LabScaffold(title = "Ликбез", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по терминам") },
                leadingIcon = { Icon(LabIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(LabIcons.Close, contentDescription = "Очистить") }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen),
            )
            ReferenceList {
                item {
                    Text(
                        "Нажми на термин, чтобы увидеть аналогию и номер урока.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = LabTheme.spacing.s),
                    )
                }
                if (sections.isEmpty()) {
                    item {
                        Text(
                            "Ничего не найдено",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = LabTheme.spacing.xl),
                        )
                    }
                }
                sections.forEach { section ->
                    item { SectionHeader(section.title) }
                    items(section.terms, key = { section.title + it.name }) { TermCard(it) }
                }
            }
        }
    }
}

@Composable
private fun TermCard(term: Term) {
    var expanded by remember { mutableStateOf(false) }
    val expandable = term.analogy != null || term.lesson != null
    Card(
        onClick = { expanded = !expanded },
        enabled = expandable,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.animateContentSize().padding(LabTheme.spacing.l)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(term.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (expandable) {
                    Icon(
                        LabIcons.ExpandMore,
                        contentDescription = if (expanded) "Свернуть" else "Подробнее",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
            }
            Text(
                term.definition,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = LabTheme.spacing.xs),
            )
            if (expanded) {
                term.analogy?.let {
                    Text(
                        "Аналогия: $it",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = LabTheme.spacing.s),
                    )
                }
                term.lesson?.let { LessonRef(it) }
            }
        }
    }
}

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

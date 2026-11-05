package shkurko.lab.coroutines.lessons.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.conceptIndex
import shkurko.lab.coroutines.lessons.model.experimentEntries
import shkurko.lab.coroutines.lessons.model.matching
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.SectionHeader
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/**
 * Понятия по алфавиту с фильтром: тап открывает урок сразу на карточке, где понятие объяснено. Запрос переживает
 * переход в урок и обратно (rememberSaveable).
 */
@Composable
fun LabShellScope.ConceptsScreen(modifier: Modifier = Modifier) {
    val index = remember { conceptIndex(lessons) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) { index.matching(query) }
    LabScaffold(title = "Понятия", modifier = modifier, onBack = nav::back) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = listPadding()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Понятие или урок") },
                    singleLine = true,
                    leadingIcon = { Icon(LabIcons.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                            }) { Icon(LabIcons.Close, contentDescription = "Очистить") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = LabTheme.spacing.s),
                )
            }
            if (shown.isEmpty()) item { Hint("Ничего не найдено") }
            items(shown, key = { it.concept.title }) { entry ->
                ReferenceRow(
                    title = entry.title,
                    supporting = listOfNotNull(entry.hint, "урок ${entry.lesson.number} «${entry.lesson.title}»")
                        .joinToString(" · "),
                ) { nav.open(Route.Lesson(entry.lesson.number, entry.step)) }
            }
        }
    }
}

/** Все опыты курса — по урокам, в порядке ленты: тап открывает урок на шаге опыта. */
@Composable
fun LabShellScope.ReferenceExperimentsScreen(modifier: Modifier = Modifier) {
    LabScaffold(title = "Опыты", modifier = modifier, onBack = nav::back) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = listPadding()) {
            item { Hint("Опыты живут в уроках: здесь — все сразу, чтобы быстро найти и повторить.") }
            lessons.forEach { lesson ->
                item(key = "lesson:${lesson.number}") { SectionHeader("Урок ${lesson.number} · ${lesson.title}") }
                items(lesson.experimentEntries(), key = { "${lesson.number}:${it.step}" }) { entry ->
                    ReferenceRow(title = entry.title, supporting = null) {
                        nav.open(Route.Lesson(lesson.number, entry.step))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceRow(title: String, supporting: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting?.let { { Text(it) } },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = LabTheme.spacing.s),
    )
}

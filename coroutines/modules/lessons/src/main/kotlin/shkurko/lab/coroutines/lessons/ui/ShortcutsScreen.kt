package shkurko.lab.coroutines.lessons.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import shkurko.lab.coroutines.lessons.content.shortcuts
import shkurko.lab.coroutines.lessons.model.Shortcut
import shkurko.lab.kit.designsystem.component.CodeBlock
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.SectionHeader
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabShellScope

/** Сокращения курса: общие и по урокам; тап раскрывает, как то же пишут в настоящем коде. Открыто одно. */
@Composable
fun LabShellScope.ShortcutsScreen(modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val toggle = { shortcut: Shortcut -> open = shortcut.code.takeIf { it != open } }
    val (common, byLesson) = shortcuts.partition { it.lesson == null }
    LabScaffold(title = "Сокращения курса", modifier = modifier, onBack = nav::back) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = listPadding()) {
            item {
                Text(
                    "Свой код курса, чтобы примеры были короче. В настоящем проекте его нет. Нажми строку — " +
                        "покажет, как без него.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            group("Во всех уроках", common, open, toggle)
            group("В отдельных уроках", byLesson, open, toggle)
        }
    }
}

private fun LazyListScope.group(title: String, list: List<Shortcut>, open: String?, toggle: (Shortcut) -> Unit) {
    item(key = title) { SectionHeader(title) }
    items(list, key = { it.code }) { shortcut ->
        ShortcutRow(shortcut, isOpen = shortcut.code == open) { toggle(shortcut) }
    }
}

@Composable
private fun ShortcutRow(shortcut: Shortcut, isOpen: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        ListItem(
            headlineContent = { Text(shortcut.code, style = LabTheme.codeTypography.code) },
            supportingContent = { Text(shortcut.what) },
            trailingContent = shortcut.lesson?.let {
                { Text("урок $it", style = MaterialTheme.typography.labelSmall) }
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        )
        if (isOpen) {
            CodeBlock(
                shortcut.real,
                label = "в настоящем коде",
                modifier = Modifier.padding(horizontal = LabTheme.spacing.m).padding(bottom = LabTheme.spacing.s),
            )
        }
        HorizontalDivider()
    }
}

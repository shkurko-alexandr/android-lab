package shkurko.lab.kit.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import kotlinx.coroutines.flow.filter
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Поиск по карточкам всего курса — полноэкранный SearchBar из Material 3. Выдача — по разделам курса.
 * Запрос хранится в rememberSaveable — вернувшись с карточки, видишь ту же выдачу.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchScreen(
    sections: List<SearchSection>,
    onBack: () -> Unit,
    onOpen: (Route) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(sections, query) { sections.search(query) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // клавиатура открыта сразу — как в стандартном поиске Android; вернулся с карточки — нужна выдача, а не ввод
    LaunchedEffect(Unit) { if (query.isEmpty()) focus.requestFocus() }

    SearchBar(
        modifier = modifier,
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = { query = it },
                onSearch = { keyboard?.hide() },
                expanded = true,
                onExpandedChange = { if (!it) onBack() },
                placeholder = { Text("Понятие, ошибка, оператор…") },
                leadingIcon = {
                    IconButton(onClick = onBack) { Icon(LabIcons.ArrowBack, contentDescription = "Назад") }
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(LabIcons.Close, contentDescription = "Очистить") }
                    }
                },
                modifier = Modifier.focusRequester(focus),
            )
        },
        expanded = true,
        onExpandedChange = { if (!it) onBack() },
    ) {
        when {
            query.normalized().length < MIN_QUERY_LENGTH -> Hint("Ищи по названию понятия или по тексту карточки")

            found.isEmpty() -> Hint("Ничего не найдено")

            // новый запрос — выдача снова с начала и свёрнута
            else -> key(query) { Results(found, query, onOpen) }
        }
    }
}

@Composable
private fun Results(found: List<SearchSection>, query: String, onOpen: (Route) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val list = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    // потянул выдачу — читает её, клавиатура только закрывает находки
    LaunchedEffect(list, keyboard) {
        snapshotFlow { list.isScrollInProgress }.filter { it }.collect { keyboard?.hide() }
    }
    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        state = list,
        contentPadding = PaddingValues(bottom = LabTheme.spacing.xl),
    ) {
        found.forEach { section ->
            val count = section.entries.size
            // раздел свёрнут, чтобы длинная выдача уроков не прятала следующий; ради одной строки не сворачиваем
            val collapsed = count > SHORT_LIST + 1 && section.title !in expanded
            item(key = "section:${section.title}") {
                Text(
                    "${section.title} · $count",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(
                        start = LabTheme.spacing.l,
                        top = LabTheme.spacing.l,
                        bottom = LabTheme.spacing.xs,
                    ),
                )
            }
            items(
                if (collapsed) section.entries.take(SHORT_LIST) else section.entries,
                key = { "${it.route}" },
            ) { entry ->
                ListItem(
                    overlineContent = { Text(entry.place) },
                    headlineContent = { Text(highlight(entry.card.title, query)) },
                    supportingContent = entry.card.subtitle?.let { { Text(it) } },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.clickable { onOpen(entry.route) },
                )
            }
            if (collapsed) {
                item(key = "more:${section.title}") {
                    TextButton(
                        onClick = { expanded = expanded + section.title },
                        contentPadding = PaddingValues(horizontal = LabTheme.spacing.l),
                    ) { Text("Показать все $count") }
                }
            }
        }
    }
}

/** Сколько находок раздела видно сразу. */
private const val SHORT_LIST = 5

@Composable
private fun Hint(text: String) {
    Box(Modifier.fillMaxWidth().padding(LabTheme.spacing.xl), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Совпадение в заголовке — жирным. */
private fun highlight(text: String, query: String): AnnotatedString {
    val start = text.normalized().indexOf(query.normalized())
    if (start < 0) return AnnotatedString(text)
    val end = start + query.normalized().length
    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(start, end)) }
        append(text.substring(end))
    }
}

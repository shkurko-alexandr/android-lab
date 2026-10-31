package shkurko.lab.kit.theory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Поиск по карточкам — полноэкранный SearchBar из Material 3.
 * Выдача сгруппирована по разделам: один термин часто есть и в «Корутинах», и в «Устранении проблем».
 * Запрос хранится в rememberSaveable — вернувшись с карточки, видишь ту же выдачу.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    theory: Theory,
    onBack: () -> Unit,
    onOpenCard: (topic: TheoryTopic, cardIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val hits = remember(query) { searchTheory(query, theory) }
    val focus = remember { FocusRequester() }
    // клавиатура открыта сразу — как в стандартном поиске Android
    LaunchedEffect(Unit) { focus.requestFocus() }

    SearchBar(
        modifier = modifier,
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = { query = it },
                onSearch = {},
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
            hits.isEmpty() -> Hint("Ничего не найдено")
            else -> Results(hits, query, onOpenCard)
        }
    }
}

@Composable
private fun Results(hits: List<SearchHit>, query: String, onOpenCard: (TheoryTopic, Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = LabTheme.spacing.xl)) {
        hits.groupBy { it.part }.forEach { (part, partHits) ->
            item(key = "part:" + part.id) {
                Text(
                    part.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(
                        start = LabTheme.spacing.l,
                        top = LabTheme.spacing.l,
                        bottom = LabTheme.spacing.xs,
                    ),
                )
            }
            items(partHits, key = { it.card.id }) { hit ->
                ListItem(
                    overlineContent = { Text(hit.topic.title) },
                    headlineContent = { Text(highlight(hit.card.title, query)) },
                    supportingContent = hit.card.subtitle?.let { { Text(it) } },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.clickable { onOpenCard(hit.topic, hit.cardIndex) },
                )
            }
        }
    }
}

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

package shkurko.coroutinelab.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GlossaryScreen(onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sections = glossary.mapNotNull { section ->
        val terms = section.terms.filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true) || it.definition.contains(query, ignoreCase = true)
        }
        if (terms.isEmpty()) null else section.copy(terms = terms)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Header("📖 Ликбез", onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Поиск") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Нажми на термин, чтобы увидеть аналогию и номер урока.", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
        LazyColumn {
            sections.forEach { section ->
                item { Text(section.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                items(section.terms, key = { section.title + it.name }) { TermCard(it) }
            }
        }
    }
}

@Composable
private fun TermCard(term: Term) {
    var expanded by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { expanded = !expanded }) {
        Column(Modifier.padding(10.dp)) {
            Text(term.name, style = MaterialTheme.typography.titleSmall)
            Text(term.definition, fontSize = 13.sp, lineHeight = 17.sp)
            if (expanded) {
                term.analogy?.let { Text("Аналогия: $it", fontSize = 12.sp, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 4.dp)) }
                term.lesson?.let { Text("Урок: $it", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}

@Composable
fun BestPracticesScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Header("✅ Best practices", onBack)
        LazyColumn {
            bestPractices.forEach { section ->
                item { Text(section.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                items(section.practices, key = { section.title + it.title }) { PracticeCard(it) }
            }
        }
    }
}

@Composable
private fun PracticeCard(practice: Practice) {
    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text(practice.title, style = MaterialTheme.typography.titleSmall)
            Text(practice.why, fontSize = 13.sp, lineHeight = 17.sp)
            practice.bad?.let { Code("✗ плохо", it, Color(0x22E53935)) }
            practice.good?.let { Code("✓ хорошо", it, Color(0x2243A047)) }
            practice.lesson?.let { Text("Урок: $it", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun Code(label: String, code: String, background: Color) {
    Column(Modifier.padding(top = 6.dp).fillMaxWidth().background(background).padding(6.dp)) {
        Text(label, fontSize = 11.sp)
        Text(
            code,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        )
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("←") }
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

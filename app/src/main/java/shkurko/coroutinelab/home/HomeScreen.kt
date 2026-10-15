package shkurko.coroutinelab.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shkurko.coroutinelab.lessons.allLessons
import shkurko.coroutinelab.lessons.plannedLessons

@Composable
fun HomeScreen(onOpen: (route: String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        item { Text("Coroutine Lab", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 12.dp)) }

        item { SectionTitle("Справочник") }
        item { MenuCard("📖 Ликбез", "Ключевые понятия: потоки, конкурентность, корутины, Flow — простыми словами") { onOpen("glossary") } }
        item { MenuCard("✅ Best practices", "Идиомы, лайфхаки и антипаттерны с примерами «плохо / хорошо»") { onOpen("practices") } }

        item { SectionTitle("Часть I. Основы корутин") }
        items(allLessons) { lesson ->
            MenuCard("${lesson.number}. ${lesson.title}", lesson.summary) { onOpen("lesson/${lesson.number}") }
        }

        item { SectionTitle("Скоро") }
        items(plannedLessons) { title ->
            Text(title, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 4.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
}

@Composable
private fun MenuCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, fontSize = 12.sp, lineHeight = 15.sp)
        }
    }
}

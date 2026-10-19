package shkurko.lab.coroutines.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import shkurko.lab.coroutines.designsystem.theme.LabTheme

/** Оценки от 1 до 5 с подписями — чтобы цифра значила одно и то же у всех. */
private val ratings = listOf(1 to "непонятно", 2 to "сложно", 3 to "нормально", 4 to "хорошо", 5 to "отлично")

/**
 * Нижняя панель отзыва о карточке: оценка (обязательно) и комментарий (по желанию).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(cardTitle: String, onSubmit: (rating: Int, comment: String) -> Unit, onDismiss: () -> Unit) {
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = LabTheme.spacing.screen)
                .padding(bottom = LabTheme.spacing.l)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
            Text("Как вам карточка?", style = MaterialTheme.typography.titleLarge)
            Text(cardTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
                ratings.forEach { (value, _) ->
                    FilterChip(
                        selected = rating == value,
                        onClick = { rating = value },
                        label = { Text(value.toString()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                ratings.firstOrNull { it.first == rating }?.second ?: "1 — непонятно … 5 — отлично",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Комментарий (необязательно)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSubmit(rating, comment.trim()) },
                enabled = rating > 0,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Отправить") }
        }
    }
}

/** Имя для отзывов — при первом запуске и по пункту на главном экране. */
@Composable
fun UserNameDialog(initial: String, onSave: (String) -> Unit, onSkip: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Как вас зовут?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                Text("Имя видно только автору — чтобы понимать, чьи отзывы о карточках.")
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onSkip) { Text("Пропустить") } },
    )
}

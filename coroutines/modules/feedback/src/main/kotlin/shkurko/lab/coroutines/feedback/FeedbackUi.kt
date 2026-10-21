package shkurko.lab.coroutines.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import shkurko.lab.coroutines.designsystem.component.NumberBadge
import shkurko.lab.coroutines.designsystem.theme.LabTheme

/** Оценки от 1 до 5 с подписями — чтобы цифра значила одно и то же у всех. */
private val ratings = listOf(1 to "непонятно", 2 to "сложно", 3 to "нормально", 4 to "хорошо", 5 to "отлично")

/**
 * Нижняя панель отзыва о карточке: оценка (обязательно) и комментарий (по желанию).
 * [previous] — прошлый отзыв на эту карточку: панель открывается с ним, чтобы его можно было поправить.
 * Исправленный отзыв уходит новой строкой — в таблице видна вся история.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(
    cardTitle: String,
    previous: Feedback?,
    onSubmit: (rating: Int, comment: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var rating by rememberSaveable { mutableIntStateOf(previous?.rating ?: 0) }
    var comment by rememberSaveable { mutableStateOf(previous?.comment.orEmpty()) }

    // Шторка сразу раскрыта целиком, а её содержимое прокручивается и поднимается над клавиатурой —
    // иначе длинный комментарий уезжал под клавиатуру
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LabTheme.spacing.screen)
                .padding(bottom = LabTheme.spacing.l)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
            Text("Как вам карточка?", style = MaterialTheme.typography.titleLarge)
            Text(cardTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            // Оценки — кружки с цифрой, как номера разделов; выбранный залит акцентным цветом
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ratings.forEach { (value, label) ->
                    val selected = rating == value
                    NumberBadge(
                        number = value,
                        container = with(MaterialTheme.colorScheme) { if (selected) primary else primaryContainer },
                        content = with(MaterialTheme.colorScheme) { if (selected) onPrimary else onPrimaryContainer },
                        modifier = Modifier
                            .clip(CircleShape)
                            .selectable(selected = selected, role = Role.RadioButton) { rating = value }
                            .semantics { contentDescription = "Оценка " + value + ", " + label },
                    )
                }
            }
            Text(
                ratings.firstOrNull { it.first == rating }?.second ?: "1 — непонятно … 5 — отлично",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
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

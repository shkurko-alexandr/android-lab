package shkurko.lab.kit.feedback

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Оценки от 1 до 5 с подписями — чтобы цифра значила одно и то же у всех. */
private val ratings = listOf(1 to "непонятно", 2 to "сложно", 3 to "нормально", 4 to "хорошо", 5 to "отлично")

/**
 * Нижняя панель отзыва о карточке: оценки текста, аналогии и кода и комментарий — всё по желанию.
 * [hasCode] и [hasAnalogy] — есть ли у карточки код и аналогия: нет — нет и строки для их оценки;
 * [hasTrace] — оценка таймлайна и лога (у опыта CRL).
 * [textLabel] — как назвать оценку текста (у опыта текст — его описание).
 * [initial] — с чем открыть: черновик или прошлые оценки (комментарий прошлого отзыва не повторяем).
 * «Сохранить», смахивание и «назад» одинаково отдают набранное в [onClose] — ничего не теряется.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(
    cardTitle: String,
    hasCode: Boolean,
    initial: FeedbackDraft,
    onClose: (FeedbackDraft) -> Unit,
    hasAnalogy: Boolean = true,
    question: String = "Как вам карточка?",
    textLabel: String = "Текст",
    hasTrace: Boolean = false,
) {
    // 0 — часть не оценена
    var textRating by rememberSaveable { mutableIntStateOf(initial.parts.text ?: 0) }
    var analogyRating by rememberSaveable { mutableIntStateOf(initial.parts.analogy ?: 0) }
    var codeRating by rememberSaveable { mutableIntStateOf(initial.parts.code ?: 0) }
    var traceRating by rememberSaveable { mutableIntStateOf(initial.parts.trace ?: 0) }
    var comment by rememberSaveable { mutableStateOf(initial.comment) }
    val draft = FeedbackDraft(
        PartRatings(
            text = textRating.takeIf { it > 0 },
            analogy = analogyRating.takeIf { it > 0 && hasAnalogy },
            code = codeRating.takeIf { it > 0 && hasCode },
            trace = traceRating.takeIf { it > 0 && hasTrace },
        ),
        comment,
    )
    // ModalBottomSheet запоминает обработчик смахивания один раз (remember(sheetState) в Material 3):
    // без rememberUpdatedState он отдал бы черновик, с которым шторку открыли
    val currentDraft by rememberUpdatedState(draft)

    // Шторка сразу раскрыта целиком, а её содержимое прокручивается и поднимается над клавиатурой —
    // иначе длинный комментарий уезжал под клавиатуру
    ModalBottomSheet(
        onDismissRequest = { onClose(currentDraft) },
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
            Text(question, style = MaterialTheme.typography.titleLarge)
            Text(cardTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            // Подпись шкалы — одна на все строки: цифра значит одно и то же у всех.
            // Две ровные строки: 1–3 и 4–5, а не перенос посреди «5 — отлично».
            Text(
                ratings.chunked(3).joinToString("\n") { row ->
                    row.joinToString(" · ") { (value, label) -> "$value — $label" }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Каждая часть — по желанию: повторный тап снимает оценку
            PartRatingRow(textLabel, textRating) { textRating = it }
            if (hasAnalogy) PartRatingRow("Аналогия", analogyRating) { analogyRating = it }
            if (hasCode) PartRatingRow("Код", codeRating) { codeRating = it }
            if (hasTrace) PartRatingRow("Таймлайн и лог", traceRating) { traceRating = it }
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Комментарий (необязательно)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { onClose(draft) }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить") }
            Text(
                "Отзыв уйдёт, когда перелистнёшь дальше.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Строка оценки части карточки: подпись слева, маленькие кружки 1–5 справа. 0 — не оценено. */
@Composable
private fun PartRatingRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
            ratings.forEach { (number, text) ->
                val selected = value == number
                NumberBadge(
                    number = number,
                    size = LabTheme.spacing.xl + LabTheme.spacing.s, // 32 dp: строк три, кружки поменьше
                    container = with(MaterialTheme.colorScheme) { if (selected) primary else surfaceContainerHigh },
                    content = with(MaterialTheme.colorScheme) { if (selected) onPrimary else onSurfaceVariant },
                    modifier = Modifier
                        .clip(CircleShape)
                        .selectable(selected = selected, role = Role.RadioButton) {
                            onChange(if (selected) 0 else number)
                        }
                        .semantics { contentDescription = label + ": " + number + ", " + text },
                )
            }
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

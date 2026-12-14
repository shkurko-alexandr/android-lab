package shkurko.lab.kit.feedback

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import kotlin.math.roundToInt
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Оценки 1–5 эмодзи: значок объясняет цифру сам, подписи к шкале не нужны. */
private val ratingEmojis = listOf("💩", "🤔", "👌", "👍", "🤩")

private const val RATING_MAX = 5

/** Эмодзи оценки; 0 — часть не оценена. */
private fun ratingEmoji(value: Int): String = ratingEmojis.getOrNull(value - 1) ?: "—"

/**
 * Нижняя панель отзыва: оценки текста, аналогии и кода и комментарий — всё по желанию.
 * [title] — одна строка «Оцените карточку П.4.3»: название и так видно в шапке экрана.
 * [subject] — о чём отзыв в предложном падеже («этой карточке», «этом опыте») — для подсказки в комментарии.
 * [hasCode] и [hasAnalogy] — есть ли у карточки код и аналогия: нет — нет и строки для их оценки;
 * [hasTrace] — оценка таймлайна и лога (у опыта CRL).
 * [textLabel] — как назвать оценку текста (у опыта текст — его описание).
 * [initial] — с чем открыть: черновик или прошлые оценки (комментарий прошлого отзыва не повторяем).
 * «Сохранить», смахивание и «назад» одинаково отдают набранное в [onClose] — ничего не теряется.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(
    title: String,
    hasCode: Boolean,
    initial: FeedbackDraft,
    onClose: (FeedbackDraft) -> Unit,
    subject: String = "этой карточке",
    hasAnalogy: Boolean = true,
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
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            RatingSlider(textLabel, textRating) { textRating = it }
            if (hasAnalogy) RatingSlider("Аналогия", analogyRating) { analogyRating = it }
            if (hasCode) RatingSlider("Код", codeRating) { codeRating = it }
            if (hasTrace) RatingSlider("Таймлайн и лог", traceRating) { traceRating = it }
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                placeholder = {
                    Text(
                        "Что понравилось, а что можно улучшить?\nВ $subject или в приложении в целом.",
                        style = MaterialTheme.typography.bodyMedium,
                        // бледнее стандартной подсказки: иначе читается как уже написанный текст
                        color = MaterialTheme.colorScheme.outline,
                    )
                },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().padding(top = LabTheme.spacing.s),
            )
            Button(onClick = { onClose(draft) }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить") }
        }
    }
}

/**
 * Оценка части: подпись над шкалой (сбоку она отнимала у шкалы ширину), под ней слайдер 0–5 и эмодзи оценки.
 * 0 — не оценено, вместо эмодзи «—». Тап по эмодзи снимает оценку.
 */
@OptIn(ExperimentalMaterial3Api::class) // слоты thumb и track у Slider — чтобы сделать его меньше
@Composable
private fun RatingSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    val rated = value > 0
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            val interaction = remember { MutableInteractionSource() }
            // Стандартный слайдер M3, только меньше: 0 слева — «не оценено», поэтому оценка 1 уже закрашивает
            // пятую часть дорожки (при диапазоне 1–5 единица выглядела пустой дорожкой)
            Slider(
                value = value.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = 0f..RATING_MAX.toFloat(),
                steps = RATING_MAX - 1,
                interactionSource = interaction,
                thumb = {
                    SliderDefaults.Thumb(
                        interaction,
                        thumbSize = DpSize(LabTheme.spacing.xs, LabTheme.spacing.xl),
                    )
                },
                track = { SliderDefaults.Track(it, Modifier.height(LabTheme.spacing.s)) },
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = if (rated) "$label: $value из $RATING_MAX" else "$label: не оценено"
                    },
            )
            Box(
                Modifier
                    .width(LabTheme.spacing.xl * 2) // постоянная ширина: шкала не дёргается при смене эмодзи
                    .height(LabTheme.spacing.xl + LabTheme.spacing.s) // по высоте шкалы — строка не выше неё
                    .clip(CircleShape)
                    .clickable(enabled = rated, onClickLabel = "снять оценку") { onChange(0) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ratingEmoji(value),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

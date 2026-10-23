package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.util.Locale
import shkurko.lab.kit.designsystem.component.LabIcons

/**
 * Кнопка отзыва под карточкой. [draft] — средняя оценка черновика, ещё не отправленного (звезда контуром),
 * [sent] — последнего отправленного отзыва; 0 — отзыв без оценок, только комментарий.
 */
@Composable
internal fun FeedbackButton(draft: Double?, sent: Double?, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = ButtonDefaults.TextButtonWithIconContentPadding) {
        Icon(
            if (draft != null) LabIcons.StarOutline else LabIcons.Star,
            contentDescription = if (draft != null) "Сохранено, ещё не отправлено" else null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(feedbackLabel(draft, sent), maxLines = 1)
    }
}

/** Подпись кнопки отзыва: черновик с оценкой показан как оценка — «Оценка 4,5», без оценки — «Сохранено». */
internal fun feedbackLabel(draft: Double?, sent: Double?, locale: Locale = Locale.getDefault()): String {
    val rating = draft ?: sent
    return when {
        draft == 0.0 -> "Сохранено"
        rating == null -> "Оценить"
        rating == 0.0 -> "Оценено"
        else -> "Оценка " + String.format(locale, "%.1f", rating).removeSuffix(",0").removeSuffix(".0")
    }
}

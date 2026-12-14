package shkurko.lab.kit.theory

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Текст подтверждения сброса: [cards] — чьи карточки сбросятся («Карточки темы "Flow"»). */
internal fun resetText(cards: String): String = "$cards снова станут непрочитанными, а прошлые оценки — забытыми."

/**
 * Финал теории: жест «вперёд» на последней карточке последней темы. Дойти до конца — не значит прочитать всё,
 * поэтому заголовок честный: поздравление — только при 100 %.
 */
@Composable
internal fun TheoryEndDialog(
    percent: Int,
    onOpenTopics: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (percent == 100) "Вся теория пройдена" else "Это конец теории") },
        text = {
            Text(
                if (percent < 100) {
                    "Прочитано $percent %. Непрочитанное отмечено в списке тем."
                } else {
                    "Поздравляю!"
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenTopics) { Text("К темам") }
        },
    )
}

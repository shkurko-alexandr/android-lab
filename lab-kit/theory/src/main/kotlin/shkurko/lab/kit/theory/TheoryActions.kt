package shkurko.lab.kit.theory

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import shkurko.lab.kit.designsystem.component.LabIcons

/**
 * Домик «на главный» в верхней панели экранов теории: нужен часто, поэтому на виду, а не в меню.
 */
@Composable
internal fun HomeAction(onHome: () -> Unit) {
    IconButton(onClick = onHome) {
        Icon(LabIcons.Home, contentDescription = "На главный")
    }
}

/** Подтверждение сброса: [title] — вопрос, [cards] — чьи карточки сбросятся («Карточки темы "Flow"»). Сброс закрывает диалог. */
@Composable
internal fun ResetProgressDialog(title: String, cards: String, onReset: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text("$cards снова станут непрочитанными, а прошлые оценки — забытыми.") },
        confirmButton = {
            TextButton(onClick = {
                onReset()
                onDismiss()
            }) { Text("Сбросить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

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

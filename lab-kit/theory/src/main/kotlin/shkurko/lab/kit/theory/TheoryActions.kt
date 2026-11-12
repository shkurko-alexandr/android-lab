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

/** Подтверждение сброса из меню «⋮»: [what] — «раздела», [title] — его название. Сброс закрывает диалог. */
@Composable
internal fun ResetProgressDialog(what: String, title: String, onReset: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сбросить прогресс $what?") },
        text = { Text("Карточки $what \"$title\" снова станут непрочитанными, а прошлые оценки — забытыми.") },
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
 * поэтому заголовок честный: поздравление — только при 100 %. [onOpenExperiments] null — у курса нет опытов.
 */
@Composable
internal fun TheoryEndDialog(
    percent: Int,
    onOpenExperiments: (() -> Unit)?,
    onOpenTopics: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (percent == 100) "Вся теория пройдена" else "Это конец теории") },
        text = {
            Text(
                when {
                    percent < 100 -> "Прочитано $percent %. Непрочитанное отмечено в списке тем."
                    onOpenExperiments != null -> "Поздравляю! Самое время закрепить на опытах."
                    else -> "Поздравляю!"
                },
            )
        },
        confirmButton = {
            if (onOpenExperiments != null) {
                TextButton(onClick = onOpenExperiments) { Text("К опытам") }
            } else {
                TextButton(onClick = onOpenTopics) { Text("К темам") }
            }
        },
        dismissButton = {
            if (onOpenExperiments != null) TextButton(onClick = onOpenTopics) { Text("К темам") }
        },
    )
}

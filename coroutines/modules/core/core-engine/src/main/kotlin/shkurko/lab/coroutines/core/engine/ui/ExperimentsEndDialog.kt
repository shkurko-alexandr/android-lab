package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * Финал опытов: жест «вперёд» на последнем опыте последней темы. Дойти до конца — не значит запустить всё,
 * поэтому поздравление — только при 100 %. [onOpenTheory] null — кнопки «Повторить теорию» нет.
 */
@Composable
internal fun ExperimentsEndDialog(
    percent: Int,
    onOpenTheory: (() -> Unit)?,
    onOpenTopics: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (percent == 100) "Все опыты пройдены" else "Это последний опыт") },
        text = {
            Text(
                when {
                    percent < 100 -> "Пройдено $percent %. Непройденные отмечены в списке тем."
                    onOpenTheory != null -> "Поздравляю! Можно повторить теорию — теперь она читается иначе."
                    else -> "Поздравляю!"
                },
            )
        },
        confirmButton = {
            if (onOpenTheory != null) {
                TextButton(onClick = onOpenTheory) { Text("Повторить теорию") }
            } else {
                TextButton(onClick = onOpenTopics) { Text("К темам") }
            }
        },
        dismissButton = {
            if (onOpenTheory != null) TextButton(onClick = onOpenTopics) { Text("К темам") }
        },
    )
}

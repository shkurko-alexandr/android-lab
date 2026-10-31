package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Подтверждение сброса: [title] — вопрос, [text] — что станет незапущенным. Сброс закрывает диалог. */
@Composable
internal fun ResetExperimentsDialog(title: String, text: String, onReset: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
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

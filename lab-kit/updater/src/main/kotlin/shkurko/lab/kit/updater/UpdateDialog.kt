package shkurko.lab.kit.updater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Диалог обновления по состоянию [Updater]: проверка → «доступна версия» → загрузка → установка.
 * В покое ничего не показывает. Кнопки — колбэки, корутины запускает тот, кто вызывает (LabShell).
 */
@Composable
fun UpdateDialog(
    state: Updater.State,
    onDownload: (Updater.State.Available) -> Unit,
    onInstall: (Updater.State.Ready) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ok = @Composable { TextButton(onClick = onDismiss) { Text("ОК") } }
    when (state) {
        Updater.State.Idle -> Unit

        Updater.State.Checking -> AlertDialog(
            modifier = modifier,
            onDismissRequest = onDismiss,
            title = { Text("Проверяю обновления") },
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
            confirmButton = {},
        )

        Updater.State.UpToDate -> AlertDialog(
            modifier = modifier,
            onDismissRequest = onDismiss,
            title = { Text("Последняя версия") },
            text = { Text("Новых сборок нет.") },
            confirmButton = ok,
        )

        is Updater.State.Available -> AlertDialog(
            modifier = modifier,
            onDismissRequest = onDismiss,
            title = { Text("Доступна версия " + state.meta.version) },
            text = {
                val meta = state.meta
                val build = (if (meta.buildNumber > 0) "Сборка " + meta.buildNumber + " от " else "Сборка от ") +
                    buildDate(meta.buildTime)
                // что нового — раздел CHANGELOG версии; длинный список прокручивается
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
                ) {
                    Text("$build. Скачать и установить?")
                    if (meta.notes.isNotBlank()) {
                        Text(
                            notesText(meta.notes),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onDownload(state) }) { Text("Скачать") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Позже") } },
        )

        is Updater.State.Downloading -> AlertDialog(
            modifier = modifier,
            onDismissRequest = {},
            title = { Text("Скачиваю…") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                    LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
                    Text(state.percent.toString() + " %")
                }
            },
            confirmButton = {},
        )

        is Updater.State.Ready -> AlertDialog(
            modifier = modifier,
            onDismissRequest = onDismiss,
            title = { Text("Скачано") },
            text = {
                Text(
                    "Сейчас откроется установка. Если Android спросит разрешение " +
                        "«Установка из этого источника» — разреши и вернись сюда.",
                )
            },
            confirmButton = { TextButton(onClick = { onInstall(state) }) { Text("Установить") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Позже") } },
        )

        is Updater.State.Failed -> AlertDialog(
            modifier = modifier,
            onDismissRequest = onDismiss,
            title = { Text("Обновление") },
            text = { Text(state.message) },
            confirmButton = ok,
        )
    }
}

/** «22.10, 15:40» — время сборки в часовом поясе телефона. */
fun buildDate(epochSeconds: Long): String = DateTimeFormatter.ofPattern(
    "dd.MM, HH:mm",
).withZone(ZoneId.systemDefault()).format(Instant.ofEpochSecond(epochSeconds))

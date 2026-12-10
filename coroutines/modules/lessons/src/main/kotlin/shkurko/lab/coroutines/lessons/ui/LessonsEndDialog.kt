package shkurko.lab.coroutines.lessons.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * Финал уроков: «Далее» на последнем шаге последнего урока. Курс уроков кончился — подсказать, куда дальше:
 * «На практике». Поздравление — только при 100 %, как в финале опытов.
 */
@Composable
internal fun LessonsEndDialog(
    percent: Int,
    onOpenPractice: () -> Unit,
    onOpenLessons: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (percent == 100) "Все уроки пройдены" else "Это последний урок") },
        text = { Text(lessonsEndText(percent)) },
        confirmButton = { TextButton(onClick = onOpenPractice) { Text("На практике") } },
        dismissButton = { TextButton(onClick = onOpenLessons) { Text("К урокам") } },
    )
}

/** Текст финала: сколько пройдено и что дальше. */
internal fun lessonsEndText(percent: Int): String {
    val done = if (percent == 100) {
        "Поздравляю!"
    } else {
        "Пройдено $percent %. Непройденные шаги отмечены в списке уроков."
    }
    return "$done\nДальше — «На практике»: как применять корутины в проекте, чинить ошибки и переводить старый код."
}

package shkurko.lab.kit.shell

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.feedback.SendStatus

/**
 * Строка очереди отзывов внизу главного: сколько не ушло и «Отправить» — чтобы застрявшие отзывы было видно
 * и их можно было дослать руками. Очередь пуста или адрес таблицы не задан — строки нет.
 */
@Composable
internal fun LabShellScope.FeedbackQueueLine() {
    val pending by services.feedback.outbox.collectAsStateWithLifecycle()
    val status by services.feedback.status.collectAsStateWithLifecycle()
    if (!services.feedback.canSend) return
    val label = feedbackQueueLabel(pending.size, status) ?: return
    TextButton(
        onClick = services::sendFeedbackNow,
        enabled = status != SendStatus.Sending,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

/** Подпись строки очереди; `null` — всё отправлено, строку не показываем. */
internal fun feedbackQueueLabel(pending: Int, status: SendStatus): String? = when {
    pending == 0 -> null
    status == SendStatus.Sending -> "Отправляю отзывы: $pending…"
    status == SendStatus.Failed -> "Нет связи с таблицей, ждут отзывов: $pending · Повторить"
    else -> "Не отправлено отзывов: $pending · Отправить"
}

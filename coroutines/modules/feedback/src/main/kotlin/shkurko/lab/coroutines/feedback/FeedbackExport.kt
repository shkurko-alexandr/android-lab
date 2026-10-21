package shkurko.lab.coroutines.feedback

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Запасной канал: все отзывы одним CSV через системное «Поделиться» —
 * в любой мессенджер или почту, если Google-таблица недоступна.
 */
fun shareFeedbackCsv(context: Context, items: List<Feedback>) {
    val file = File(context.cacheDir, "feedback/coroutines-lab-feedback.csv").apply {
        parentFile?.mkdirs()
        writeText(FeedbackCsv.document(items))
    }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".feedback", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/csv")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, "Coroutines Lab — отзывы")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Отправить отзывы").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

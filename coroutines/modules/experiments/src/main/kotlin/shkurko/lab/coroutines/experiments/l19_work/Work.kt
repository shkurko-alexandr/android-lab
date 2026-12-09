package shkurko.lab.coroutines.experiments.l19_work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

// Урок 19: что изучаем. Логику проверяют тесты (src/test/.../l19_work), опыты экрана — в WorkExperiments.kt.

/** Выгрузка: [parts] частей по [partMs], после каждой — прогресс в процентах. Без Android: её проверяют тесты. */
suspend fun upload(
    parts: Int = 5,
    partMs: Long = 600,
    progress: suspend (Int) -> Unit,
) {
    repeat(parts) { i ->
        delay(partMs)
        progress((i + 1) * 100 / parts)
    }
}

/**
 * Воркер — тонкая обёртка: WorkManager запустит и доведёт работу, даже если экран закрыли или процесс выгрузили.
 * doWork — suspend: отмена работы отменяет и корутину.
 */
class UploadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        upload { percent ->
            setProgress(
                workDataOf(PERCENT_KEY to percent),
            )
        }
        return Result.success()
    }

    companion object {
        /** Ключ, под которым воркер кладёт процент, а экран его читает. */
        const val PERCENT_KEY = "percent"
    }
}

package shkurko.lab.coroutines.experiments.l19_work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

// Урок 19: что изучаем. Логику проверяют тесты (src/test/.../l19_work), опыты экрана — в WorkExperiments.kt.

/** Ключ прогресса в данных работы. */
const val PERCENT = "progress"

/** Выгрузка: [steps] шагов по [stepMs], после каждого — прогресс в процентах. Без Android: её проверяют тесты. */
suspend fun upload(
    steps: Int,
    stepMs: Long,
    progress: suspend (Int) -> Unit,
) {
    repeat(steps) { i ->
        delay(stepMs)
        progress((i + 1) * 100 / steps)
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
        upload(5, 600) { percent ->
            setProgress(
                workDataOf(PERCENT to percent),
            )
        }
        return Result.success()
    }
}

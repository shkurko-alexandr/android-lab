package shkurko.lab.coroutines.experiments.l19_work

import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkInfo.State.RUNNING
import androidx.work.WorkManager
import java.util.UUID
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 19: опыты для экрана. Что изучаем — в Work.kt.

val workExperiments = ExperimentTopic(
    number = 19,
    title = "WorkManager: CoroutineWorker",
    summary = "Работа, которая переживёт экран и процесс: CoroutineWorker, прогресс через Flow, отмена. И что " +
        "выбрать — viewModelScope, scope приложения или WorkManager.",
    needsDevice = true,
) {
    with(tracer) {
        // WorkManager — только на телефоне: опыты создают и без Context, для списка тем
        val workManager by lazy { WorkManager.getInstance(checkNotNull(appContext)) }
        var lastWork: UUID? = null

        listOf(
            Experiment(
                id = "work-progress",
                title = "Работа с прогрессом",
                description = "Проверим, как экран следит за работой WorkManager. " +
                    "`UploadWorker` отправляет видео 3s и сообщает прогресс. `экран` собирает состояния работы: " +
                    "ENQUEUED — в очереди, RUNNING — идёт, SUCCEEDED — готово, CANCELLED — отменена.\n" +
                    "Предскажи: через какие состояния пройдёт работа от постановки до конца?",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val request =
                    OneTimeWorkRequestBuilder<UploadWorker>()
                        .build()
                workManager.enqueue(request)
                scope.launch(name("экран")) {
                    watch()
                    suspended("collect") {
                        workManager
                            .getWorkInfoByIdFlow(request.id)
                            .filterNotNull()
                            .onEach { workInfo ->
                                log(status(workInfo))
                            }
                            .first { it.state.isFinished }
                    }
                }
            },

            Experiment(
                id = "cancel-work",
                title = "Отмена работы",
                description = "Проверим, что отмена работы останавливает корутину внутри воркера. " +
                    "«Запустить» ставит ту же выгрузку видео, `экран` следит за ней. «Отменить работу» — " +
                    "человек передумал, и экран зовёт cancelWorkById. Нажми её, пока идут проценты.\n" +
                    "Предскажи: какое состояние увидит экран и пойдёт ли прогресс дальше?",
                timeline = Timeline(TimelineMode.CHRONOLOGY),
                steps = listOf(
                    ExperimentStep("Запустить") {
                        val request =
                            OneTimeWorkRequestBuilder<UploadWorker>()
                                .build()
                        lastWork = request.id
                        workManager.enqueue(request)
                        scope.launch(name("экран")) {
                            watch()
                            suspended("collect") {
                                workManager
                                    .getWorkInfoByIdFlow(request.id)
                                    .filterNotNull()
                                    .onEach { workInfo ->
                                        log(status(workInfo))
                                    }
                                    .first { it.state.isFinished }
                            }
                        }
                    },
                    ExperimentStep("Отменить работу", cancels = true) {
                        lastWork?.let { id ->
                            workManager.cancelWorkById(id)
                        }
                    },
                ),
            ),
        )
    }
}

/** Строка лога: состояние работы, у идущей — ещё процент. */
private fun status(info: WorkInfo): String {
    if (info.state != RUNNING) {
        return info.state.name
    }
    val key = UploadWorker.PERCENT_KEY
    val percent = info.progress.getInt(key, 0)
    return "RUNNING: $percent %"
}

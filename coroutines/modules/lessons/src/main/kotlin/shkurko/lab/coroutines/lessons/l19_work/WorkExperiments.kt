package shkurko.lab.coroutines.lessons.l19_work

import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import java.util.UUID
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode

// Урок 19: опыты для экрана. Что изучаем — в Work.kt.

object WorkExperiments : ExperimentTopic(
    number = 19,
    title = "WorkManager: CoroutineWorker",
    summary = "Работа, которая переживёт экран и процесс: CoroutineWorker, прогресс через Flow, отмена. И что " +
        "выбрать — viewModelScope, scope приложения или WorkManager.",
) {
    override val needsDevice = true

    override fun experiments(env: ExperimentEnv): List<Experiment> = with(env.tracer) {
        val scope = env.scope
        // WorkManager — только на телефоне: опыты создают и без Context, для списка тем
        val work by lazy { WorkManager.getInstance(checkNotNull(env.appContext)) }
        var lastWork: UUID? = null

        listOf(
            Experiment(
                id = "work-progress",
                title = "Работа с прогрессом",
                description = "UploadWorker — 5 шагов по 0,6 с, после каждого setProgress. Экран собирает " +
                    "getWorkInfoByIdFlow: ENQUEUED → RUNNING с процентами → SUCCEEDED. Работу ведёт WorkManager, " +
                    "а не экран: уйди с темы и вернись — она уже готова.",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val request =
                    OneTimeWorkRequestBuilder<UploadWorker>()
                        .build()
                work.enqueue(request)
                scope.launch(CoroutineName("экран")) {
                    watch()
                    suspended("collect") {
                        work.getWorkInfoByIdFlow(request.id)
                            .filterNotNull()
                            .transformWhile {
                                emit(it)
                                !it.state.isFinished
                            }
                            .collect { log(it.line) }
                    }
                }
            },

            Experiment(
                id = "cancel-work",
                title = "Отмена работы",
                description = "«Запустить» — та же выгрузка. «Отменить работу» — cancelWorkById: WorkManager " +
                    "отменяет корутину doWork, на экране CANCELLED, прогресс дальше не идёт. Отмена работы — " +
                    "по её id или тегу, а не через scope экрана.",
                timeline = Timeline(TimelineMode.CHRONOLOGY),
                steps = listOf(
                    ExperimentStep("Запустить") {
                        val request =
                            OneTimeWorkRequestBuilder<UploadWorker>()
                                .build()
                        lastWork = request.id
                        work.enqueue(request)
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                work.getWorkInfoByIdFlow(request.id)
                                    .filterNotNull()
                                    .transformWhile {
                                        emit(it)
                                        !it.state.isFinished
                                    }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("Отменить работу", cancels = true) {
                        lastWork?.let { work.cancelWorkById(it) }
                    },
                ),
            ),
        )
    }

    private val WorkInfo.line: String
        get() = if (state == WorkInfo.State.RUNNING) {
            "RUNNING: ${progress.getInt(PERCENT, 0)} %"
        } else {
            state.name
        }
}

package shkurko.lab.coroutines.lessons.l21_no_threads

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 21: опыты для экрана. Что изучаем — в NoThreads.kt.

object NoThreadsExperiments : ExperimentTopic(
    number = 21,
    title = "Корутины без многопоточности",
    summary = "Приостановка нужна не только для потоков: ленивые генераторы, рекурсия без переполнения стека, " +
        "диалог и конечный автомат, которые читаются сверху вниз.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        val dialog = ConfirmDialog()

        listOf(
            Experiment(
                id = "lazy-sequence",
                title = "Ленивая sequence",
                description = "squares() — бесконечная последовательность на sequence { yield }. take(3) берёт " +
                    "три значения: в логе «считаю» и «взял» чередуются — блок встаёт на yield и ждёт, пока " +
                    "попросят следующее. «считаю 16» не будет. Ни корутин, ни потоков — та же приостановка.",
                timeline = null,
            ) {
                squares { logPlain(it) }
                    .take(3)
                    .forEach { logPlain("взял $it") }
            },

            Experiment(
                id = "deep-recursion",
                title = "Глубокая рекурсия",
                description = "Глубина цепочки из 100 000 узлов. «Обычная»: каждый уровень — кадр стека потока, " +
                    "стек кончается — StackOverflowError. «DeepRecursive»: DeepRecursiveFunction приостанавливается " +
                    "на callRecursive и хранит продолжения в куче — досчитывает до конца.",
                timeline = null,
                steps = listOf(
                    ExperimentStep("Обычная") {
                        val name = CoroutineName("depth")
                        scope.launch(Dispatchers.Default + name) {
                            watch()
                            val tree = chain(100_000)
                            try {
                                log("глубина: ${depth(tree)}")
                            } catch (e: StackOverflowError) {
                                log("💥 StackOverflowError")
                            }
                        }
                    },
                    ExperimentStep("DeepRecursive") {
                        val name = CoroutineName("depth")
                        scope.launch(Dispatchers.Default + name) {
                            watch()
                            val tree = chain(100_000)
                            log("глубина: ${deepDepth(tree)}")
                        }
                    },
                ),
            ),

            Experiment(
                id = "confirm-dialog",
                title = "Диалог как suspend",
                description = "«Удалить файлы»: корутина спрашивает и ждёт ответа в ask() — пунктир, main " +
                    "свободен. «Ответить «Да»»: ответ возвращается из ask(), и код продолжается следующей " +
                    "строкой. Сценарий с ожиданием пользователя читается сверху вниз, без колбэков.",
                timeline = Timeline(TimelineMode.CHRONOLOGY, mainPulse = true),
                steps = listOf(
                    ExperimentStep("Удалить файлы") {
                        scope.launch(CoroutineName("delete")) {
                            watch()
                            log("спрашиваю: удалить 3 файла?")
                            val yes = suspended("ask()") {
                                dialog.ask()
                            }
                            log(if (yes) "удаляю" else "отмена")
                        }
                    },
                    ExperimentStep("Ответить «Да»") {
                        if (!dialog.reply(true)) {
                            logPlain("никто не спрашивал")
                        }
                    },
                ),
            ),

            Experiment(
                id = "traffic-light",
                title = "Светофор-корутина",
                description = "Конечный автомат без enum и таймеров: состояние — строка кода, переход — " +
                    "следующая строка, ожидание — delay. Два цикла светофора; между сменами корутина спит, " +
                    "поток свободен.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                scope.launch(CoroutineName("светофор")) {
                    watch()
                    repeat(2) {
                        log("красный")
                        pause(600)
                        log("зелёный")
                        pause(600)
                        log("жёлтый")
                        pause(300)
                    }
                }
            },
        )
    }
}

package shkurko.lab.coroutines.lessons.content

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.run.ExperimentRunner
import shkurko.lab.coroutines.core.engine.trace.LogLine
import shkurko.lab.coroutines.core.engine.ui.logPauses
import shkurko.lab.coroutines.experiments.l00_threads.uiThread

/**
 * Лог опытов, как на вкладке «Лог»: опыт идёт через [ExperimentRunner] в настоящем времени, Main — свой поток «main».
 * Виртуальное время не годится: часть опытов — на настоящих потоках (Default, IO, `Thread.sleep`), и их лог в нём
 * неверный. Шаги — по одному, следующий после конца предыдущего, как нажимает человек.
 */
@Suppress("ForbiddenMethodCall") // опыт на настоящих потоках: ждём его конца по настоящим часам
object ExperimentLog {

    /** Лог опыта [experimentId] темы [topic] строками «время [поток] корутина: текст». */
    fun of(topic: ExperimentTopic, experimentId: String): List<String> = onPhoneMain { main ->
        val runner = ExperimentRunner(topic)
        val experiment = runner.experiments.first { it.id == experimentId }
        main.submit { runner.screen.attach(runner.scope, resumedLifecycle()) }.get()
        val ended = experiment.steps.indices.all { step ->
            // кнопку нажимают на main: опыт, который блокирует его (`Thread.sleep`), блокирует его и здесь
            main.submit {
                runner.prepare(experiment, step)
                runner.run(experiment, step)
            }.get()
            // второй шаг хронологии («Позвонить», «Отменить всё») нажимают, пока первый ещё идёт
            val chronologyFirst = experiment.mode == TimelineMode.CHRONOLOGY && step < experiment.steps.lastIndex
            if (chronologyFirst) Thread.sleep(CHRONOLOGY_PAUSE_MS).let { true } else awaitEnd(runner)
        }
        val lines = runner.tracer.snapshot.value.log
        val pauses = logPauses(lines, experiment.logGap)
        val log = lines.flatMapIndexed { i, it ->
            listOfNotNull("".takeIf { pauses[i] }, line(it, experiment.logThreads))
        }
        runner.close()
        if (ended) log else log + "(опыт не кончился за ${STEP_LIMIT_MS / 1_000}s — лог неполный)"
    }

    private fun awaitEnd(runner: ExperimentRunner): Boolean {
        val deadline = System.currentTimeMillis() + STEP_LIMIT_MS
        while (runner.isBusy()) {
            if (System.currentTimeMillis() > deadline) return false
            Thread.sleep(POLL_MS)
        }
        return true
    }

    /** Как строка на вкладке «Лог»: поток — только у опытов про потоки ([showThread]), ошибка — значком. */
    private fun line(line: LogLine, showThread: Boolean): String {
        val thread = if (showThread) " [${line.thread}]" else ""
        val who = line.coroutine?.let { " $it:" }.orEmpty()
        // строка ошибки на экране красная; со значком 💥 это и так видно, без него — словами
        val error = if (line.isError && "💥" !in line.text) " [красная строка]" else ""
        return "%5d%s%s%s %s".format(Locale.ROOT, line.timeMs, thread, who, error, line.text)
    }

    private fun resumedLifecycle(): Lifecycle {
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        return owner.lifecycle
    }

    /** [block] получает поток «main»: на него смотрят и `Dispatchers.Main`, и `runOnUiThread` опытов урока 3. */
    private fun <T> onPhoneMain(block: (main: ExecutorService) -> T): T {
        val main = Executors.newSingleThreadExecutor { Thread(it, "main").apply { isDaemon = true } }
        val looper = uiThread
        Dispatchers.setMain(PhoneMain(main, isImmediate = false))
        uiThread = main
        try {
            return block(main)
        } finally {
            uiThread = looper
            Dispatchers.resetMain()
            main.shutdownNow()
        }
    }

    /** Main телефона: один поток «main»; `Main.immediate` не переключается, если код уже на нём (опыты урока 11). */
    private class PhoneMain(
        private val executor: ExecutorService,
        private val isImmediate: Boolean,
    ) : MainCoroutineDispatcher() {
        override val immediate: MainCoroutineDispatcher
            get() = if (isImmediate) this else PhoneMain(executor, isImmediate = true)

        override fun isDispatchNeeded(context: CoroutineContext): Boolean =
            !isImmediate || Thread.currentThread().name.substringBefore(" @") != "main"

        override fun dispatch(context: CoroutineContext, block: Runnable) = executor.execute(block)
    }

    /** Самый долгий шаг опыта — ~7s (GlobalScope на настоящем delay); запас на занятую машину. */
    private const val STEP_LIMIT_MS = 20_000L

    /** Сколько человек ждёт перед вторым шагом хронологии. */
    private const val CHRONOLOGY_PAUSE_MS = 1_500L

    private const val POLL_MS = 20L
}

package shkurko.lab.coroutines.core.codeextractor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExperimentCodeTest {

    @Test
    fun extractsBodiesInOrderIgnoringParensAndTemplatesInDescription() {
        val source = """
            listOf(
                Experiment(
                    title = "Первый (1s)",
                    description = "Скобка ) в тексте и шаблон ${'$'}{if (x) "a" else "b"}",
                ) {
                    scope.launch { log("один") }
                },
                Experiment(title = "Второй", clearTrace = false) {
                    log("два")
                },
            )
        """.trimIndent()

        assertEquals(
            listOf(listOf("""scope.launch { log("один") }"""), listOf("""log("два")""")),
            ExperimentCode.extract(source).map { it.bodies },
        )
    }

    @Test
    fun experimentWithSeveralStepsGivesBodyPerStep() {
        val source = """
            Experiment(
                id = "doorbell",
                title = "Звонок",
                description = "…",
                steps = listOf(
                    ExperimentStep("Ждать звонка") {
                        scope.launch { doorbell.awaitGuest() }
                    },
                    ExperimentStep("Позвонить") { doorbell.ring("Курьер") },
                ),
            ),
            Experiment(id = "next", title = "Следующий", description = "…") {
                log("три")
            }
        """.trimIndent()

        assertEquals(
            listOf(
                listOf("scope.launch { doorbell.awaitGuest() }", """doorbell.ring("Курьер")"""),
                listOf("""log("три")"""),
            ),
            ExperimentCode.extract(source).map { it.bodies },
        )
        // тело ищут по id опыта, а заголовки шагов «// ▶ …» — по подписям кнопки
        assertEquals(listOf("doorbell", "next"), ExperimentCode.extract(source).map { it.id })
        assertEquals(listOf("Ждать звонка", "Позвонить"), ExperimentCode.extract(source).first().labels)
    }

    @Test
    fun studiedCodeIsWhatBodyCallsWithoutKdocAndTracer() {
        val studied = """
            /** Звонок. */
            class Doorbell {
                fun ring(guest: String): Boolean {
                    return true
                }
            }

            fun interface Call {
                fun cancel()
            }

            /** Не вызывается. */
            suspend fun unused(): Int = 1
        """.trimIndent()
        val experimentsSource = """
            val demoExperiments = ExperimentTopic(number = 1, title = "Демо", summary = "") {
                with(tracer) {
                    listOf(
                        Experiment(id = "a", title = "A", description = "") { fun local() = 1 },
                    )
                }
            }

            /** Тяжёлая работа. */
            private suspend fun Tracer.heavy() = withContext(Dispatchers.Default) {
                pause(100)
            }
        """.trimIndent()

        assertEquals(
            listOf(
                "class Doorbell {\n    fun ring(guest: String): Boolean {\n        return true\n    }\n}",
                "suspend fun heavy() = withContext(Dispatchers.Default) {\n    delay(100.milliseconds)\n}",
            ),
            ExperimentCode.studied("""doorbell.ring("x"); job.cancel(); heavy()""", listOf(studied, experimentsSource)),
        )
    }

    @Test
    fun studiedFunctionKeepsBodyWrappedAfterEquals() {
        val studied = """
            suspend fun LegacyApi.loadAwait(
                city: String,
            ): String =
                suspendCancellableCoroutine { cont ->
                    cont.resume(city)
                }

            fun short() =
                42
        """.trimIndent()

        assertEquals(
            listOf(
                "suspend fun LegacyApi.loadAwait(\n    city: String,\n): String =\n" +
                    "    suspendCancellableCoroutine { cont ->\n        cont.resume(city)\n    }",
                "fun short() =\n    42",
            ),
            ExperimentCode.studied("api.loadAwait(\"x\"); short()", listOf(studied)),
        )
    }

    @Test
    fun topLevelValThatBodyUsesIsShownLikeFunction() {
        val studied = """
            /** Привязан к потоку. */
            val currentUser = ThreadLocal<String?>()

            val unused = 1

            fun user() =
                currentUser.get()
                    .let {
                        val name = it
                        name
                    }
        """.trimIndent()

        assertEquals(
            listOf("val currentUser = ThreadLocal<String?>()"),
            ExperimentCode.studied("currentUser.get(); name", listOf(studied)),
        )
    }

    @Test
    fun renderLabelsSeveralStepsAndAddsStudiedCode() {
        val code = ExperimentCode.render(
            labels = listOf("Ждать", "Позвонить"),
            bodies = listOf("wait()", "ring()"),
            studied = listOf("fun ring() = Unit"),
        )

        assertEquals(
            """
            // ▶ Ждать
            wait()

            // ▶ Позвонить
            ring()

            fun ring() = Unit
            """.trimIndent(),
            code,
        )
    }

    @Test
    fun hidesWatchAndBodyFinishedAndTurnsPauseIntoDelayInWholeSecondsWhenPossible() {
        val body = """
            scope.launch(CoroutineName("parent")) {
                watch()
                pause(800)
                pause(1000, "думаю…")
                pause(2_000)
                bodyFinished()
            }
        """

        assertEquals(
            """
            scope.launch(CoroutineName("parent")) {
                delay(800.milliseconds)
                delay(1.seconds)
                delay(2.seconds)
            }
            """.trimIndent(),
            ExperimentCode.clean(body),
        )
    }

    @Test
    fun pauseWithVariableBecomesDelayToo() {
        // pause(ms) в функции-источнике виден на вкладке «Код» — в настоящем коде такой функции нет
        assertEquals("delay(ms)\ndelay(stepMs)", ExperimentCode.clean("pause(ms)\npause(stepMs, \"шаг\")"))
    }

    @Test
    fun unwrapsSuspendedAndRenamesBlockThreadAndLogPlain() {
        val body = """
            suspended("a.join()") { a.join() }
            val report = suspended("ждём потоки") {
                withContext(Dispatchers.IO) { spawnThreads(1000) }
            }
            val user = suspended("await") {
                withContext(Dispatchers.IO) {
                    load()
                }
            }
            blockThread(600, "чтение БД")
            logPlain("готово")
        """

        assertEquals(
            """
            a.join()
            val report = withContext(Dispatchers.IO) { spawnThreads(1000) }
            val user = withContext(Dispatchers.IO) {
                load()
            }
            Thread.sleep(600)
            log("готово")
            """.trimIndent(),
            ExperimentCode.clean(body),
        )
    }

    @Test
    fun unwrapsBlockingLikeSuspended() {
        val body = """
            blocking("runInterruptible") { sleepInterruptible(3000) }
            val data = blocking("чтение") {
                readFile()
            }
        """

        assertEquals("sleepInterruptible(3000)\nval data = readFile()", ExperimentCode.clean(body))
    }

    @Test
    fun topLevelValShadowedByLocalValOfBodyIsNotShownTwice() {
        val studied = """
            private val cores =
                Runtime.getRuntime().availableProcessors()
        """.trimIndent()
        val body = "val cores = 4\nlog(\"ядер: ${'$'}cores\")"

        assertEquals(emptyList<String>(), ExperimentCode.studied(body, listOf(studied)))
    }

    @Test
    fun showsThreadWorkOfPlainThreadExperimentsAsPlainCalls() {
        val body = """
            threadSleep(2000)
            threadSleep(1_000, "загрузка")
            thread {
                threadComputes("считает") {
                    compute(1000)
                }
            }
        """

        assertEquals(
            "Thread.sleep(2000)\nThread.sleep(1_000)\nthread {\n    compute(1000)\n}",
            ExperimentCode.clean(body),
        )
    }

    @Test
    fun classWithSameMethodNameIsNotShownWhenCalledClassIsFoundByName() {
        val studied = """
            class UnsafeCounter {
                fun increment() {}
            }
            class MutexCounter {
                suspend fun increment() {}
            }
            class Doorbell {
                fun ring() {}
            }
        """.trimIndent()

        val shown = ExperimentCode.studied("val c = UnsafeCounter()\nc.increment()\nbell.ring()", listOf(studied))

        assertEquals(
            listOf("class UnsafeCounter", "class Doorbell"),
            shown.map {
                it.lines().first().removeSuffix(" {")
            },
        )
    }

    @Test
    fun studiedFunctionKeepsCatchAndChainAfterClosingBraceOrNextLine() {
        val studied = """
            suspend fun <T> catching(
                block: suspend () -> T,
            ): Result<T> = try {
                Result.success(block())
            } catch (e: CancellationException) {
                throw e
            }

            private fun Tracer.numbers(): Flow<Int> = flow {
                emit(1)
            }.flowOn(CoroutineName("source"))

            fun searchQueries(
                typed: Flow<String>,
            ): Flow<String> = typed
                .debounce(300)
                .filter { it.length >= 2 }

            fun next() = 1
        """.trimIndent()

        assertEquals(
            listOf(
                "suspend fun <T> catching(\n    block: suspend () -> T,\n): Result<T> = try {\n" +
                    "    Result.success(block())\n} catch (e: CancellationException) {\n    throw e\n}",
                "fun numbers(): Flow<Int> = flow {\n    emit(1)\n}.flowOn(CoroutineName(\"source\"))",
                "fun searchQueries(\n    typed: Flow<String>,\n): Flow<String> = typed\n" +
                    "    .debounce(300)\n    .filter { it.length >= 2 }",
            ),
            ExperimentCode.studied("catching { }; numbers(); searchQueries(q)", listOf(studied)),
        )
    }

    @Test
    fun functionWithGenericReceiverIsFound() {
        val studied = """
            suspend fun <T, R> List<T>.mapParallel(
                transform: suspend (T) -> R,
            ): List<R> = map { it }
        """.trimIndent()

        assertEquals(
            listOf(studied),
            ExperimentCode.studied("(1..5).toList().mapParallel { it }", listOf(studied)),
        )
    }

    @Test
    fun privateSetterStaysWhilePrivateFunctionLosesModifier() {
        val studied = """
            class Counter {
                var value = 0
                    private set

                private fun bump() {
                    value++
                }
            }
        """.trimIndent()

        assertEquals(
            listOf(studied.replace("private fun", "fun")),
            ExperimentCode.studied("Counter()", listOf(studied)),
        )
    }

    @Test
    fun nameInsideStringIsNotCallButNameInTemplateIs() {
        val studied = """
            fun sender() = 1

            val cores = 4
        """.trimIndent()

        assertEquals(
            listOf("val cores = 4"),
            ExperimentCode.studied("launch(CoroutineName(\"sender\")) { log(\"ядер: ${'$'}cores\") }", listOf(studied)),
        )
    }

    @Test
    fun topLevelValsGoAboveBodyWithoutHeader() {
        val code = ExperimentCode.render(
            labels = listOf(""),
            bodies = listOf("currentUser.get()\nheavy()"),
            studied = listOf("val currentUser = ThreadLocal<String?>()", "fun heavy() = Unit"),
        )

        assertEquals(
            """
            val currentUser = ThreadLocal<String?>()

            currentUser.get()
            heavy()

            fun heavy() = Unit
            """.trimIndent(),
            code,
        )
    }
}

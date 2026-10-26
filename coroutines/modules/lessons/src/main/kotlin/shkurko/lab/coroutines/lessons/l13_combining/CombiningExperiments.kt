package shkurko.lab.coroutines.lessons.l13_combining

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 13: опыты для экрана. Что изучаем — в Combining.kt.

@OptIn(ExperimentalCoroutinesApi::class)
object CombiningLesson : Lesson(
    number = 13,
    title = "Flow: комбинирование",
    summary = "Поток из потоков: flatMapConcat по очереди, flatMapMerge сразу, flatMapLatest — только " +
        "последний. Два потока в один: combine — на каждое изменение, zip — строго парами.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "flat-map-concat",
                title = "flatMapConcat",
                description = "Для каждого из 3 пользователей грузим детали — 2 шага по 0,4 с. " +
                    "flatMapConcat собирает внутренние потоки по очереди, в той же корутине: " +
                    "одна дорожка, 2,4 с, порядок строго 1, 2, 3.",
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    flowOf(1, 2, 3)
                        .flatMapConcat { details(it) }
                        .collect { log(it) }
                }
            },

            Scenario(
                id = "flat-map-merge",
                title = "flatMapMerge",
                description = "То же через flatMapMerge: каждый внутренний поток — в своей корутине, " +
                    "все сразу. Три дорожки, 0,8 с. Значения в логе перемешаны — порядок " +
                    "не гарантирован.",
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    suspended("collect") {
                        flowOf(1, 2, 3)
                            .flatMapMerge { details(it) }
                            .collect { log(it) }
                    }
                }
            },

            Scenario(
                id = "flat-map-latest",
                title = "flatMapLatest",
                description = "Запросы приходят раз в 0,5 с, поиск длится 0,8 с. results " +
                    "(flatMapLatest) отменяет поиск по старому запросу ✕, как только пришёл новый. " +
                    "Ответ — только на последний.",
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    suspended("collect") {
                        results(queries()) { search(it) }
                            .collect { log(it) }
                    }
                }
            },

            Scenario(
                id = "combine",
                title = "combine",
                description = "Пользователь сменился раз, корзина менялась трижды. uiState (combine) " +
                    "выдаёт новую строку на КАЖДОЕ изменение любого источника — с последними " +
                    "значениями обоих. Так собирают UiState экрана.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    suspended("collect") {
                        uiState(user(), cart())
                            .collect { log(it) }
                    }
                }
            },

            Scenario(
                id = "zip",
                title = "zip",
                description = "zip берёт по одному значению из каждого и выдаёт пару. Быстрый ждёт " +
                    "медленного: 1 с a, 2 с b, 3 с c. Лишнее из быстрого пропадает, когда " +
                    "медленный закончился.",
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    val digits = ticks("digits", 300, "1234")
                    val letters = ticks("letters", 700, "abc")
                    suspended("collect") {
                        digits.zip(letters) { d, l -> "$d$l" }
                            .collect { log("пара $it") }
                    }
                }
            },
        )
    }

    /** Детали пользователя [id]: имя и заказы по 0,4 с. */
    private fun Tracer.details(id: Int): Flow<String> = flow {
        watch()
        pause(400)
        emit("$id: имя")
        pause(400)
        emit("$id: заказы")
    }.flowOn(CoroutineName("user $id"))

    /** Запросы «ko», «kot», «kotlin» раз в 0,5 с. */
    private fun Tracer.queries(): Flow<String> = flow {
        for (q in listOf("ko", "kot", "kotlin")) {
            emit(q)
            pause(500)
        }
    }

    /** Поиск по [query] — 0,8 с. */
    private fun Tracer.search(query: String): Flow<String> = flow {
        watch()
        pause(800)
        emit("найдено по \"$query\"")
    }.flowOn(CoroutineName("search $query"))

    /** Пользователь: Аня, через 1,5 с — Боря. */
    private fun Tracer.user(): Flow<String> = flow {
        emit("Аня")
        pause(1500)
        emit("Боря")
    }

    /** Корзина: 1, 2, 3 товара раз в 0,7 с. */
    private fun Tracer.cart(): Flow<Int> = flow {
        for (items in 1..3) {
            pause(700)
            emit(items)
        }
    }

    /** [values] раз в [ms]; своя дорожка [name], если поток идёт в своей корутине. */
    private fun Tracer.ticks(
        name: String,
        ms: Long,
        values: String,
    ): Flow<Char> = flow {
        watch()
        for (v in values) {
            pause(ms)
            emit(v)
        }
    }.flowOn(CoroutineName(name))
}

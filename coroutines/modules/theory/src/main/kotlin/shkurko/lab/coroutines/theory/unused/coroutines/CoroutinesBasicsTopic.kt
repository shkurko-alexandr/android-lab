package shkurko.lab.coroutines.theory.unused.coroutines

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Зачем корутины → что это → как запустить → чем управлять → где выполняется.
 */
val coroutinesBasicsTopic = TheoryTopic(
    id = "coroutines-basics",
    title = "Основы корутин",
    subtitle = "suspend, launch и async, Job, scope, контекст, диспетчеры",
    about = "Главные инструменты, с которых начинается любой код на корутинах.",
    cards = listOf(
        TheoryCard(
            id = "coroutinestart",
            title = "CoroutineStart",
            subtitle = "когда запускать корутину",
            definition = "Параметр `start` у `launch` и `async`:\n" +
                "• LAZY — запустится только по `start()`, `join()` или `await()`: для дорогой работы, которая " +
                "может не понадобиться;\n" +
                "• UNDISPATCHED — сразу в текущем потоке до первой приостановки: подписаться без задержки, не " +
                "пропустив первое событие;\n" +
                "• DEFAULT — обычно: в очередь диспетчера.",
            analogy = "Заказ: \"готовьте сейчас\", \"по звонку\" или \"прямо при мне\".",
            code = """
                val d = async(start = LAZY) { load() }
                if (needed) d.await() // только тут
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "\"async(start = LAZY)\""),
            ),
        ),
    ),
)

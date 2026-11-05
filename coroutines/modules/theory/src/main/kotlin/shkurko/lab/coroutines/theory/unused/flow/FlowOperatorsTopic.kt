package shkurko.lab.coroutines.theory.unused.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Медленный потребитель → частые значения → Flow из каждого значения → несколько источников.
 */
val flowOperatorsTopic = TheoryTopic(
    id = "flow-operators",
    title = "Операторы",
    subtitle = "скорость, вложенные потоки, объединение",
    about = "Операторы для реальных задач: поиск по вводу, вложенные запросы, объединение источников.",
    cards = listOf(
        TheoryCard(
            id = "flatmapconcat-flatmapmerge",
            title = "flatMapConcat / flatMapMerge",
            subtitle = "Flow из каждого значения",
            definition = "Когда на каждое значение нужен свой Flow (запрос, загрузка), есть три стратегии:\n" +
                "• Concat — по очереди, следующий ждёт предыдущий;\n" +
                "• Merge — все параллельно, результаты вперемешку;\n" +
                "• Latest — новый отменяет старый (следующая карточка).",
            analogy = "Очередь к одной кассе, все кассы сразу или \"следующий — без очереди\".",
            code = """
                ids.flatMapConcat { load(it) } // 1 2 3
                ids.flatMapMerge { load(it) }  // 2 1 3
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(13, "flatMapConcat, flatMapMerge и flatMapLatest на одном примере"),
            ),
        ),
    ),
)

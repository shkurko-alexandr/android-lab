package shkurko.lab.coroutines.theory.unused.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Зачем Flow → что это → как запустить и где выполняется → ошибки → мост от колбэков.
 */
val flowBasicsTopic = TheoryTopic(
    id = "flow-basics",
    title = "Основы Flow",
    subtitle = "Flow, холодный поток, операторы, ошибки",
    about = "Flow — поток значений во времени: как его создать, собрать, преобразовать и поймать ошибку.",
    cards = listOf(
        TheoryCard(
            id = "exception-transparency",
            title = "Exception Transparency",
            subtitle = "прозрачность исключений",
            definition = "Правило Flow: ошибки ловят оператором `catch`, а не `try` внутри `flow { }`.\n" +
                "`catch` ловит только то, что выше него по цепочке. Ошибка в `collect` до него не дойдёт.",
            analogy = "Фильтр в водопроводе ловит грязь из труб до себя, а не из твоего стакана.",
            code = """
                repo.items()
                    .map { parse(it) }
                    .catch { emit(emptyList()) } // ↑ да
                    .collect { show(it) } // ↓ нет
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(14, "catch выше и ниже места ошибки"),
            ),
        ),
    ),
)

package shkurko.lab.coroutines.theory.unused

import shkurko.lab.coroutines.theory.unused.basics.introTopic
import shkurko.lab.coroutines.theory.unused.basics.threadProblemsTopic
import shkurko.lab.coroutines.theory.unused.basics.threadsTopic
import shkurko.lab.coroutines.theory.unused.coroutines.cancellationTopic
import shkurko.lab.coroutines.theory.unused.coroutines.coroutinesBasicsTopic
import shkurko.lab.coroutines.theory.unused.coroutines.coroutinesDownsidesTopic
import shkurko.lab.coroutines.theory.unused.coroutines.coroutinesInsideTopic
import shkurko.lab.coroutines.theory.unused.flow.flowBasicsTopic
import shkurko.lab.coroutines.theory.unused.flow.flowInsideTopic
import shkurko.lab.coroutines.theory.unused.flow.flowOperatorsTopic
import shkurko.lab.coroutines.theory.unused.flow.hotFlowTopic
import shkurko.lab.coroutines.theory.unused.testing.testingFlowTopic
import shkurko.lab.coroutines.theory.unused.testing.testingTopic
import shkurko.lab.kit.theory.TheoryPart

/**
 * Не используется: разделы теории, которые повторяли уроки (убраны из приложения в 0.43). Лежат для просмотра —
 * что из них взять в уроки или удалить, решит владелец; список и что не покрыто уроками — docs/reports/.
 * Ссылки `experimentTopic(N, …)` в них — на старые темы опытов, не на уроки.
 */
val unusedTheoryParts: List<TheoryPart> = listOf(
    TheoryPart(
        id = "basics",
        title = "Основы",
        subtitle = "многопоточность: ликбез",
        about = "Как устроено приложение и ликбез по многопоточности: потоки, главный поток и что ломается, " +
            "когда потоков несколько.",
        topics = listOf(introTopic, threadsTopic, threadProblemsTopic),
    ),
    TheoryPart(
        id = "coroutines",
        title = "Корутины",
        subtitle = "suspend, scope, отмена, ошибки",
        about = "Корутины от инструментов до устройства: как запускать, отменять, " +
            "ловить ошибки и чем за это платить.",
        topics = listOf(coroutinesBasicsTopic, cancellationTopic, coroutinesInsideTopic, coroutinesDownsidesTopic),
    ),
    TheoryPart(
        id = "flow",
        title = "Flow",
        subtitle = "потоки значений",
        about = "Потоки значений: холодные и горячие, операторы для реальных задач и как всё устроено внутри.",
        topics = listOf(flowBasicsTopic, flowOperatorsTopic, hotFlowTopic, flowInsideTopic),
    ),
    TheoryPart(
        id = "testing",
        title = "Тестирование",
        subtitle = "проверка кодом",
        about = "Как проверить асинхронный код тестами — быстро и без sleep.",
        topics = listOf(testingTopic, testingFlowTopic),
    ),
)

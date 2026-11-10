package shkurko.lab.coroutines.theory.unused

import shkurko.lab.coroutines.theory.unused.basics.threadProblemsTopic
import shkurko.lab.coroutines.theory.unused.basics.threadsTopic
import shkurko.lab.coroutines.theory.unused.coroutines.coroutinesBasicsTopic
import shkurko.lab.coroutines.theory.unused.coroutines.coroutinesDownsidesTopic
import shkurko.lab.coroutines.theory.unused.coroutines.coroutinesInsideTopic
import shkurko.lab.coroutines.theory.unused.flow.flowBasicsTopic
import shkurko.lab.coroutines.theory.unused.flow.flowInsideTopic
import shkurko.lab.coroutines.theory.unused.flow.flowOperatorsTopic
import shkurko.lab.coroutines.theory.unused.flow.hotFlowTopic
import shkurko.lab.kit.theory.TheoryPart

/**
 * Не используется: карточки убранных разделов теории, которых нет в уроках (полностью или частично) — 17 штук.
 * Покрытые уроками удалены (0.43). Что взять в уроки, что удалить — решит владелец
 * (`docs/backlog/coroutines/coroutines-024-unused-after-three-sections.md`). Ссылки `experimentTopic(N, …)` в них —
 * на старые темы опытов, не на уроки; описания тем (`about`, комментарии) — ещё про полный состав.
 */
val unusedTheoryParts: List<TheoryPart> = listOf(
    TheoryPart(
        id = "basics",
        title = "Основы",
        subtitle = "многопоточность: ликбез",
        topics = listOf(threadsTopic, threadProblemsTopic),
    ),
    TheoryPart(
        id = "coroutines",
        title = "Корутины",
        subtitle = "suspend, scope, отмена, ошибки",
        topics = listOf(coroutinesBasicsTopic, coroutinesInsideTopic, coroutinesDownsidesTopic),
    ),
    TheoryPart(
        id = "flow",
        title = "Flow",
        subtitle = "потоки значений",
        topics = listOf(flowBasicsTopic, flowOperatorsTopic, hotFlowTopic, flowInsideTopic),
    ),
)

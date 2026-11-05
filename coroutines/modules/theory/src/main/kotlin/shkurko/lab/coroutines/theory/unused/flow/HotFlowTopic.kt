package shkurko.lab.coroutines.theory.unused.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Горячий поток → состояние и события → как сделать холодный общим → канал → как их не перепутать.
 */
val hotFlowTopic = TheoryTopic(
    id = "hot-flow",
    title = "Горячие потоки",
    subtitle = "StateFlow, SharedFlow, stateIn, Channel",
    about = "Потоки, которые живут без подписчиков: StateFlow для состояния экрана, SharedFlow для событий.",
    cards = listOf(
        TheoryCard(
            id = "coldness-not-visible",
            title = "Холодность Flow не видна",
            subtitle = "сколько раз выполнится источник?",
            definition = "По типу Flow<T> не понять, холодный он или горячий. Ошибёшься — получишь двойные " +
                "запросы или потерянные события.\n" +
                "Договорись в команде: горячий отдавай как StateFlow или SharedFlow, холодный — из функции (`fun " +
                "news(): Flow`), а не из свойства.",
            analogy = "Кино по запросу или прямой эфир: по афише не различить.",
            experiments = listOf(
                experimentTopic(15, "Холодный и горячий источник с двумя подписчиками"),
            ),
        ),
    ),
)

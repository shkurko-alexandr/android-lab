package shkurko.lab.coroutines.theory.content.curious

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Необязательные подробности про каналы и Flow — для тех, кому интересно глубже.
 */
val flowChannelsInsideTopic = TheoryTopic(
    title = "Flow и каналы изнутри",
    subtitle = "select, типы каналов, буферы",
    cards = listOf(
        TheoryCard(
            title = "select",
            subtitle = "выбор первого события",
            definition = "Ждёт сразу несколько событий и берёт то, что случится первым: ответ одного из серверов " +
                "или сообщение из одного из каналов.",
            analogy = "Вызвал такси в двух приложениях — садишься в ту машину, что приехала первой.",
            code = """
                val fastest = select {
                    mirrorA.onAwait { it }
                    mirrorB.onAwait { it }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(8, "«Первый ответ» из нескольких зеркал, остальные запросы отменяются"),
                lesson(10, "select по нескольким каналам"),
            ),
        ),
    ),
)

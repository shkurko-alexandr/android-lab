package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Зачем асинхронность (отзывчивость, ожидание, вычисления) → в чём сложность.
 */
val introTopic = TheoryTopic(
    id = "intro",
    title = "Введение",
    subtitle = "зачем разработчику асинхронность",
    about = "Зачем Android-разработчику асинхронность и почему с ней трудно.",
    cards = listOf(
        TheoryCard(
            id = "responsive-ui",
            title = "Отзывчивый интерфейс",
            subtitle = "зачем асинхронность в Android",
            definition = "Интерфейс должен отвечать на касания всегда.\n" +
                "Экран перерисовывается 60–120 раз в секунду — на кадр около 16 мс. Любая долгая работа " +
                "на главном потоке превращается в подтормаживание или зависание.",
            analogy = "Кассир ушёл искать товар на склад: вся очередь стоит, пока он не вернётся.",
            code = """
                button.setOnClickListener {
                    val data = api.load() // 2 с сети
                    show(data)        // UI висел 2 с
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "\"Thread.sleep на main\": пульс \"main\" стоит — так выглядит зависший UI"),
            ),
        ),
        TheoryCard(
            id = "io-bound-work",
            title = "I/O-Bound Work",
            subtitle = "задачи, которые в основном ждут",
            definition =
                "Сеть, диск, база данных: большую часть времени приложение ждёт ответа, а процессор свободен.\n" +
                    "Цель — ждать, не занимая поток, и ждать многое одновременно.",
            analogy = "Стирка: машина крутит бельё сама, а ты в это время готовишь ужин.",
            code = """
                // по очереди: 300 + 300 мс
                val user = api.user()
                val news = api.news()
                // поток всё это время просто ждёт
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "\"По очереди и async\": 2 с против 1 с на тех же запросах"),
                experimentTopic(8, "Как запускать много запросов сразу и ограничивать их число"),
            ),
        ),
        TheoryCard(
            id = "cpu-bound-work",
            title = "CPU-Bound Work",
            subtitle = "задачи, которые в основном считают",
            definition = "Разбор большого JSON, сортировка, обработка картинки — процессор действительно занят.\n" +
                "Ускорить можно, только раздав работу нескольким ядрам. И главное — не на главном потоке.",
            analogy = "Почистить мешок картошки: быстрее выйдет, только если позвать ещё людей.",
            code = """
                // на main экран замрёт на полсекунды
                val bitmap = applyFilter(photo)
                // в отдельном потоке — нет
                thread { applyFilter(photo) }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(
                    4,
                    "\"Default: вычисления\": сколько задач идёт одновременно и сколько ядер у устройства",
                ),
            ),
        ),
        TheoryCard(
            id = "multithreading-is-hard",
            title = "Многопоточность сложна",
            subtitle = "что ломается, когда задач несколько",
            definition = "Как только задач несколько, появляются вопросы:\n" +
                "• кто первым изменит общие данные?\n" +
                "• что делать, если одна задача упала?\n" +
                "• как остановить всё, когда пользователь ушёл с экрана?\n" +
                "Корутины не убирают эти вопросы, а дают на них ответы: структуру, отмену, Mutex.",
            analogy = "Кухня на двоих: кто возьмёт последнее яйцо, что делать, если один обжёгся, " +
                "и кто выключит плиту.",
            experiments = listOf(
                experimentTopic(5, "\"Ошибка идёт вверх\" и \"Отмена идёт вниз\" — ответы на вопросы 2 и 3"),
                experimentTopic(9, "гонка за общие данные и её починка — вопрос 1"),
            ),
        ),
    ),
)

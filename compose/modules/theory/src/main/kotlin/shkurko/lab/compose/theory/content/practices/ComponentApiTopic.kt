package shkurko.lab.compose.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: обязательный modifier → слоты → значения по умолчанию.
 */
val componentApiTopic = TheoryTopic(
    id = "component-api",
    title = "API компонентов",
    subtitle = "удобные переиспользуемые компоненты",
    about = "Как сделать свой компонент удобным: параметр modifier, слоты и значения по умолчанию.",
    cards = listOf(
        TheoryCard(
            id = "modifier-parameter",
            title = "Параметр modifier",
            subtitle = "первый необязательный",
            definition = "Компонент, который выпускает UI, принимает `modifier: Modifier = Modifier` " +
                "первым необязательным параметром.\n" +
                "Применяй его к корневому элементу и только один раз. " +
                "Тогда снаружи можно задать отступы, размер и клик, не меняя компонент.",
            analogy = "Стандартная розетка: подключить можно что угодно, не переделывая проводку.",
            code = """
                @Composable
                fun UserCard(
                    user: User,
                    modifier: Modifier = Modifier,
                ) = Card(modifier) { … }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "slot-api",
            title = "Slot API",
            subtitle = "места для чужого UI",
            definition = "Вместо параметров `title: String`, `icon: Int?` и ещё десятка дай компоненту слоты — " +
                "composable-лямбды.\n" +
                "Вызывающий кладёт в слот что угодно: текст, иконку с бейджем, прогресс. " +
                "Так устроены `TopAppBar` и `Scaffold`.",
            analogy = "Органайзер с ячейками: ячейки заданы, а что в них положить — решаешь ты.",
            code = """
                @Composable
                fun InfoRow(
                    start: @Composable () -> Unit,
                    content: @Composable () -> Unit,
                    end: @Composable () -> Unit = {},
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "defaults-object",
            title = "Объект Defaults",
            subtitle = "значения по умолчанию в одном месте",
            definition = "Значения по умолчанию — цвета, отступы, размеры — вынеси в объект `XxxDefaults`, " +
                "как `ButtonDefaults` в Material.\n" +
                "Тогда снаружи можно взять дефолт и поправить одно поле, а не копировать всё.",
            analogy = "Заводские настройки: всегда есть, к чему вернуться, и видно, что можно подкрутить.",
            code = """
                object ChipDefaults {
                    val Padding = PaddingValues(8.dp)
                    @Composable
                    fun colors() = ChipColors(
                        colorScheme.secondaryContainer,
                    )
                }
            """.trimIndent(),
        ),
    ),
)

package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: ленивый список → как элемент узнаёт себя → разные типы строк → позиция прокрутки.
 */
val listsTopic = TheoryTopic(
    id = "lists",
    title = "Списки",
    subtitle = "ленивые списки и прокрутка",
    about = "Длинные списки без RecyclerView: что рисуется, как элементы узнают себя и как управлять прокруткой.",
    cards = listOf(
        TheoryCard(
            id = "lazy-column",
            title = "LazyColumn",
            subtitle = "рисует только видимое",
            definition = "`LazyColumn` создаёт только видимые элементы и переиспользует их при прокрутке — " +
                "как `RecyclerView`, но без адаптера.\n" +
                "Обычный `Column` с `verticalScroll` создаёт сразу все элементы: " +
                "для длинного списка это медленно.\n" +
                "Так же устроены сетка `LazyVerticalGrid` и страницы `HorizontalPager`.",
            analogy = "Длинный поезд: перед тобой несколько вагонов, а остальные подъедут, когда понадобятся.",
            code = """
                LazyColumn {
                    item { Header() }
                    items(mails) { mail ->
                        MailRow(mail)
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "item-key",
            title = "key",
            subtitle = "чтобы элемент узнавал себя",
            definition = "Без ключа элемент списка опознаётся по позиции. " +
                "Вставил письмо сверху — позиции сдвинулись, и состояние элементов " +
                "(`remember`, раскрытость, анимации) переехало к соседям.\n" +
                "`key` с постоянным id привязывает состояние к самим данным.",
            analogy = "Гардероб: пальто находят по номерку, а не по счёту \"пятая вешалка слева\".",
            code = """
                LazyColumn {
                    items(mails, key = { it.id }) {
                        MailRow(it)
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "content-type",
            title = "contentType",
            subtitle = "разные строки в одном списке",
            definition = "Если в `LazyColumn` строки разного вида (заголовок, письмо, реклама), укажи `contentType`. " +
                "Тогда Compose переиспользует элемент только для строки того же вида.\n" +
                "Меньше работы при прокрутке — меньше подтормаживаний.",
            analogy = "Посуда в столовой: чашки идут под чай, тарелки — под суп.",
            code = """
                items(
                    feed,
                    key = { it.id },
                    contentType = { it::class },
                ) { FeedItem(it) }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "lazy-list-state",
            title = "LazyListState",
            subtitle = "позиция прокрутки",
            definition = "`rememberLazyListState()` хранит позицию списка и переживает поворот экрана.\n" +
                "• `firstVisibleItemIndex` — какой элемент сейчас сверху.\n" +
                "• `scrollToItem(0)` и `animateScrollToItem(0)` — прокрутить наверх, " +
                "вызываются из корутины.",
            analogy = "Закладка в книге: помнит страницу и умеет открыть нужную.",
            code = """
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                LazyColumn(state = listState) { … }
                // по кнопке "Наверх":
                scope.launch {
                    listState.scrollToItem(0)
                }
            """.trimIndent(),
        ),
    ),
)

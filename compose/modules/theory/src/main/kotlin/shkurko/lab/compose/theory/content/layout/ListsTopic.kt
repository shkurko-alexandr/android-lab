package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: ленивый список → как элемент узнаёт себя → разные типы строк → сетка →
 * позиция прокрутки → страницы.
 */
val listsTopic = TheoryTopic(
    id = "lists",
    title = "Списки",
    subtitle = "ленивые списки, сетки и страницы",
    cards = listOf(
        TheoryCard(
            id = "lazy-column",
            title = "LazyColumn",
            subtitle = "рисует только видимое",
            definition = "`LazyColumn` создаёт только видимые элементы и переиспользует их при прокрутке — " +
                "как `RecyclerView`, но без адаптера.\n" +
                "Обычный `Column` с `verticalScroll` создаёт сразу все элементы: " +
                "для длинного списка это медленно.",
            analogy = "Окно поезда: видишь кусок пейзажа, а остальной ещё впереди.",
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
            definition = "Если в списке строки разного вида (заголовок, письмо, реклама), укажи `contentType`. " +
                "Тогда Compose переиспользует элемент только для строки того же вида.\n" +
                "Меньше работы при прокрутке — меньше подтормаживаний.",
            analogy = "Посуда в столовой: чистые чашки идут под чай, тарелки — под суп.",
            code = """
                items(
                    feed,
                    key = { it.id },
                    contentType = { it::class },
                ) { FeedItem(it) }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "lazy-grid",
            title = "LazyVerticalGrid",
            subtitle = "ленивая сетка",
            definition = "`GridCells.Adaptive(120.dp)` сам считает число колонок по ширине экрана — " +
                "одна сетка подходит и телефону, и планшету.\n" +
                "• Плитки разной высоты — `LazyVerticalStaggeredGrid`.\n" +
                "• Элемент на всю ширину, например заголовок, — параметр `span`.",
            analogy = "Плитка в ванной: сколько штук влезет в ряд, зависит от ширины стены.",
            code = """
                val cells = GridCells.Adaptive(120.dp)
                LazyVerticalGrid(cells) {
                    items(photos, key = { it.id }) {
                        PhotoTile(it)
                    }
                }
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
                val list = rememberLazyListState()
                val scope = rememberCoroutineScope()
                LazyColumn(state = list) { … }
                // по кнопке "Наверх":
                scope.launch { list.scrollToItem(0) }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "pager",
            title = "HorizontalPager",
            subtitle = "листание страниц",
            definition = "`HorizontalPager` — ленивые страницы со свайпом: онбординг, галерея, вкладки.\n" +
                "`rememberPagerState` знает текущую страницу и умеет листать из кода — " +
                "например, по нажатию на вкладку.",
            analogy = "Журнал: страница всегда встаёт ровно, а не застревает посередине.",
            code = """
                val pager = rememberPagerState {
                    photos.size
                }
                HorizontalPager(pager) { page ->
                    Photo(photos[page])
                }
            """.trimIndent(),
        ),
    ),
)

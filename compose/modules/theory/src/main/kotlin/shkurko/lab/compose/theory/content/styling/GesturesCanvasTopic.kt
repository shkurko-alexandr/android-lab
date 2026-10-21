package shkurko.lab.compose.theory.content.styling

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: свои жесты → перетаскивание → рисование в отдельной области → рисование на обычном элементе.
 */
val gesturesCanvasTopic = TheoryTopic(
    id = "gestures-canvas",
    title = "Жесты и Canvas",
    subtitle = "свои жесты и рисование",
    about = "Когда готовых компонентов мало: свои жесты и рисование на Canvas.",
    cards = listOf(
        TheoryCard(
            id = "pointer-input",
            title = "pointerInput",
            subtitle = "свои жесты",
            definition = "`Modifier.pointerInput(key) { … }` — вход в низкоуровневые жесты. " +
                "Внутри готовые детекторы: `detectTapGestures` (тап, двойной, долгий), " +
                "`detectDragGestures`, `detectTransformGestures` (масштаб и поворот).\n" +
                "Для простого клика хватит `clickable` — у него ещё и доступность.",
            analogy = "Свой датчик вместо готовой кнопки: гибче, но и забот больше.",
            code = """
                Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { like() },
                        onLongPress = { showMenu() },
                    )
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "draggable",
            title = "draggable",
            subtitle = "перетаскивание по оси",
            definition =
                "`Modifier.draggable` сообщает сдвиг пальца по одной оси, а куда двигать элемент — решаешь ты. " +
                    "Для двух осей — `detectDragGestures`.\n" +
                    "Сначала проверь готовое: смахнуть элемент — `SwipeToDismissBox`, прокрутка — `verticalScroll`.",
            analogy = "Ползунок громкости: палец двигает, а значение выставляешь ты.",
            code = """
                val drag = rememberDraggableState {
                    x += it // сдвиг в пикселях
                }
                Modifier
                    .offset { IntOffset(x.toInt(), 0) }
                    .draggable(drag, Horizontal)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "canvas",
            title = "Canvas",
            subtitle = "рисовать самому",
            definition = "`Canvas(modifier) { … }` даёт область для рисования: `drawCircle`, `drawLine`, " +
                "`drawArc`, `drawPath`. Внутри известен `size` — размер области в пикселях.\n" +
                "Подходит для графиков и своих индикаторов. Цвета бери из темы до входа в `Canvas`.",
            analogy = "Холст и кисть вместо готовых наклеек.",
            code = """
                val accent = colorScheme.primary
                Canvas(Modifier.size(48.dp)) {
                    drawArc(
                        accent, -90f, progress * 360f,
                        useCenter = false,
                    )
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "draw-behind",
            title = "drawBehind",
            subtitle = "рисовать на обычном элементе",
            definition = "Рисовать можно и без `Canvas`:\n" +
                "• `drawBehind` — под содержимым;\n" +
                "• `drawWithContent` — до или после него;\n" +
                "• `drawWithCache` — кеширует тяжёлое, например `Path` и `Brush`.\n" +
                "State, прочитанный внутри, перезапускает только фазу Drawing, без recomposition.",
            analogy = "Подложка под фото: само фото не трогаем, рисуем под ним.",
            code = """
                Text(
                    "Важно",
                    Modifier.drawBehind {
                        drawRoundRect(highlight)
                    },
                )
            """.trimIndent(),
        ),
    ),
)

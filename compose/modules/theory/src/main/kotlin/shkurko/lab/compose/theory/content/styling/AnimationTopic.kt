package shkurko.lab.compose.theory.content.styling

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: от простого к ручному — одно значение → появление → смена контента →
 * несколько значений вместе → анимация по событию → характер движения.
 */
val animationTopic = TheoryTopic(
    id = "animation",
    title = "Анимации",
    subtitle = "плавные переходы между состояниями",
    about = "Плавные переходы: от одной строки для значения до управляемых анимаций по событию.",
    cards = listOf(
        TheoryCard(
            id = "animate-as-state",
            title = "animate*AsState",
            subtitle = "плавно к новому значению",
            definition = "`animateDpAsState`, `animateColorAsState` и родня плавно ведут значение к новой цели. " +
                "Цель сменилась на полпути — анимация продолжится от текущей точки.\n" +
                "Самый простой способ: описываешь конечное состояние, промежуточные кадры Compose рисует сам.",
            analogy = "Кондиционер: задал 22 градуса — комната остывает постепенно, а не скачком.",
            code = """
                val size by animateDpAsState(
                    if (expanded) 120.dp else 48.dp,
                )
                Image(photo, null, Modifier.size(size))
            """.trimIndent(),
        ),
        TheoryCard(
            id = "animated-visibility",
            title = "AnimatedVisibility",
            subtitle = "появление и исчезновение",
            definition = "`AnimatedVisibility(visible) { … }` показывает и прячет контент с анимацией. " +
                "По умолчанию — fade и изменение размера, свои — через `enter` и `exit`.\n" +
                "Когда анимация исчезновения закончилась, контент выходит из Composition.",
            analogy = "Занавес в театре: сцену не выключают мгновенно, её плавно закрывают.",
            code = """
                AnimatedVisibility(
                    visible = hasError,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) { ErrorBanner() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "animated-content",
            title = "AnimatedContent",
            subtitle = "смена одного UI другим",
            definition = "`AnimatedContent(target) { … }` анимирует переход между вариантами UI: " +
                "загрузка → данные → ошибка, старое число → новое.\n" +
                "Простой перекрёстный fade — `Crossfade`. Сам переход настраивается через `transitionSpec`.",
            analogy = "Смена слайдов: один уходит, другой появляется.",
            code = """
                AnimatedContent(ui) { state ->
                    when (state) {
                        Loading -> Spinner()
                        is Data -> Items(state.items)
                        is Error -> Retry()
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "update-transition",
            title = "updateTransition",
            subtitle = "несколько анимаций вместе",
            definition = "От одного состояния бывают зависимы сразу размер, цвет и угол. " +
                "`updateTransition(state)` ведёт их вместе: все стартуют и заканчиваются согласованно.\n" +
                "Бонус — Animation Preview в Android Studio показывает такой переход покадрово.",
            analogy = "Дирижёр: все инструменты вступают и замолкают по одному взмаху.",
            code = """
                val t = updateTransition(expanded)
                val size by t.animateDp {
                    if (it) 120.dp else 48.dp
                }
                val angle by t.animateFloat {
                    if (it) 180f else 0f
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "animatable",
            title = "Animatable",
            subtitle = "анимация по событию",
            definition =
                "`Animatable` — значение, которое анимируют вручную из корутины: `animateTo`, `snapTo`, `stop`.\n" +
                    "Нужен, когда анимация идёт по событию, а не по состоянию: тряска поля при ошибке, " +
                    "элемент догоняет палец. Новый `animateTo` прерывает текущий.",
            analogy = "Ручное управление вместо автопилота.",
            code = """
                val shift = remember { Animatable(0f) }
                LaunchedEffect(errorCount) {
                    shift.animateTo(16f)
                    shift.animateTo(0f)
                }
                Field(Modifier.offset(shift.value.dp))
            """.trimIndent(),
        ),
        TheoryCard(
            id = "animation-spec",
            title = "spring и tween",
            subtitle = "как именно двигаться",
            definition = "`animationSpec` задаёт характер движения:\n" +
                "• `spring()` — пружина, по умолчанию: без длительности, плавно прерывается на полпути;\n" +
                "• `tween(300)` — точная длительность и кривая;\n" +
                "• `keyframes` — значения в заданные моменты.\n" +
                "Для интерфейса обычно лучше `spring`: он естественнее при прерываниях.",
            analogy = "Мячик на резинке и поезд по расписанию.",
            code = """
                animateDpAsState(
                    target,
                    spring(dampingRatio = 0.6f),
                )
                animateFloatAsState(1f, tween(300))
            """.trimIndent(),
        ),
    ),
)

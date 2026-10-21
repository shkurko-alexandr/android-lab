package shkurko.lab.compose.theory.content.migration

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: Compose внутри View → когда уничтожать его Composition → View внутри Compose → общее состояние.
 */
val interopTopic = TheoryTopic(
    id = "interop",
    title = "Interop",
    subtitle = "View и Compose в одном экране",
    about = "Как View и Compose живут в одном экране и делят состояние.",
    cards = listOf(
        TheoryCard(
            id = "compose-view",
            title = "ComposeView",
            subtitle = "Compose внутри View",
            definition = "`ComposeView` — обычный View, внутри которого работает Compose. " +
                "Кладёшь его в XML или создаёшь в коде и вызываешь `setContent { }`.\n" +
                "Activity без XML ещё проще: `setContent { }` прямо в `ComponentActivity`.",
            analogy = "Новый телевизор в старом шкафу: мебель прежняя, а техника современная.",
            code = """
                val view = ComposeView(context).apply {
                    setContent {
                        AppTheme { Banner(promo) }
                    }
                }
                container.addView(view)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "view-composition-strategy",
            title = "ViewCompositionStrategy",
            subtitle = "когда уничтожать Composition",
            definition = "По умолчанию Composition внутри `ComposeView` уничтожается, " +
                "когда View отсоединяется от окна.\n" +
                "Во Fragment правильнее привязать её к жизни View фрагмента: " +
                "`DisposeOnViewTreeLifecycleDestroyed`.",
            analogy = "Договориться, кто выключает свет: последний ушедший или охранник при закрытии здания.",
            code = """
                composeView.setViewCompositionStrategy(
                    DisposeOnViewTreeLifecycleDestroyed,
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "android-view",
            title = "AndroidView",
            subtitle = "View внутри Compose",
            definition = "`AndroidView` встраивает обычный View в Compose: карту, WebView, старый свой View.\n" +
                "• `factory` создаёт View один раз.\n" +
                "• `update` вызывается при recomposition — сюда передавай новое состояние.",
            analogy = "Любимая старая картина в новом интерьере: рамку подобрали, а холст тот же.",
            code = """
                AndroidView(
                    factory = { ctx -> MapView(ctx) },
                    update = { map ->
                        map.moveTo(location)
                    },
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "interop-state",
            title = "Состояние на стыке",
            subtitle = "у данных один владелец",
            definition = "View и Compose не видят состояние друг друга. " +
                "Держи данные в общем владельце — ViewModel со `StateFlow`: " +
                "View собирает его через `repeatOnLifecycle`, Compose — через `collectAsStateWithLifecycle`.\n" +
                "Не дублируй значение в поле View и в `remember` — копии разойдутся.",
            analogy = "Два табло на вокзале берут расписание из одной базы, а не ведут каждое своё.",
            code = """
                // View
                vm.ui.collect { render(it) }
                // Compose
                val ui by vm.ui
                    .collectAsStateWithLifecycle()
            """.trimIndent(),
        ),
    ),
)

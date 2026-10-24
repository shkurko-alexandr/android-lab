package shkurko.lab.compose.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Необязательно: тонкости recomposition. Каждая карточка — вопрос со свёрнутым ответом.
 */
val trickyRecompositionTopic = TheoryTopic(
    id = "tricky-recomposition",
    title = "Recomposition",
    subtitle = "порядок, лямбды, границы",
    about = "Тонкости recomposition, которые спрашивают на собеседованиях.",
    cards = listOf(
        TheoryCard(
            id = "composition-order",
            title = "Порядок вызовов",
            subtitle = "можно ли на него опираться",
            question = "`Column` вызывает `Header()`, потом `Body()`. " +
                "Можно ли рассчитывать, что `Header` всегда выполнится раньше `Body`?",
            code = """
                Column {
                    Header()
                    Body()
                }
            """.trimIndent(),
            definition = "Нет. При recomposition Compose может перезапустить только `Body`, " +
                "пропустив `Header`. Порядок в коде задаёт порядок на экране, но не порядок выполнения.\n" +
                "Поэтому composable-функции не должны общаться через общие переменные.",
            analogy = "Порядок блюд в меню не значит, что повар готовит их в том же порядке.",
        ),
        TheoryCard(
            id = "skipped-lambda",
            title = "Лямбда в параметре",
            subtitle = "мешает ли она пропуску",
            question = "Лямбда в `onClick` создаётся при каждом вызове. Значит, `Button` никогда не пропускается?",
            code = """
                Button(onClick = { vm.save(item) }) {
                    Text("Сохранить")
                }
            """.trimIndent(),
            definition = "Со Strong Skipping — пропускается. Это режим компилятора, включён по умолчанию " +
                "с Kotlin 2.0.20 (подробнее — «Состояние › Под капотом»).\n" +
                "Компилятор сам запоминает лямбду: пока захваченные `vm` и `item` те же, лямбда та же.\n" +
                "В старых проектах без Strong Skipping лямбда с нестабильным захватом и правда мешала пропуску.",
            analogy = "Тот же текст на новом листке: охранник сверяет содержание, а не бумагу.",
        ),
        TheoryCard(
            id = "inline-column-scope",
            title = "Column — не граница",
            subtitle = "почему перезапустился родитель",
            question = "State читается внутри `Column`. Что перезапустится при его изменении: " +
                "только лямбда `Column` или вся `Screen`?",
            code = """
                @Composable
                fun Screen(count: State<Int>) {
                    Title()
                    Column {
                        Text(count.value.toString())
                    }
                }
            """.trimIndent(),
            definition = "Вся `Screen`. `Column`, `Row` и `Box` — inline-функции: их лямбда встраивается " +
                "в тело родителя и не становится отдельным recompose scope.\n" +
                "`Title` при этом пропустится. Сузить перезапуск — вынести чтение в отдельную функцию.",
            analogy = "Шторка вместо стены: ремонт \"комнаты\" задевает всю квартиру.",
        ),
        TheoryCard(
            id = "remember-in-if",
            title = "remember внутри if",
            subtitle = "не перепутаются ли значения",
            question = "Один `remember` стоит внутри `if`, второй — после него. " +
                "Условие переключилось. Не достанется ли второму значение первого?",
            code = """
                if (expanded) {
                    val a = remember { Details() }
                }
                val b = remember { Stats() }
            """.trimIndent(),
            definition = "Нет. Compose оборачивает ветки `if` в отдельные группы Slot Table, " +
                "поэтому `b` не съедет.\n" +
                "Когда условие станет ложным, `a` забудется, а при возврате создастся заново.",
            analogy = "Отдельная полка для сезонных вещей: убрал её — остальные полки не сдвинулись.",
        ),
    ),
)

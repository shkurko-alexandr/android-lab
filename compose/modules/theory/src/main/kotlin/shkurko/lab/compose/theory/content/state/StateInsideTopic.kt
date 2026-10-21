package shkurko.lab.compose.theory.content.state

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: где живут State → как Compose узнаёт читателей → что перезапускается →
 * когда функцию пропускают → от чего зависит пропуск → Strong Skipping → где хранится remember.
 */
val stateInsideTopic = TheoryTopic(
    id = "state-inside",
    title = "Под капотом",
    subtitle = "как Compose решает, что перерисовать",
    about = "Как Compose узнаёт об изменениях и решает, какие функции вызвать снова, а какие пропустить.",
    cards = listOf(
        TheoryCard(
            id = "snapshot-system",
            title = "Snapshot",
            subtitle = "как Compose видит изменения",
            definition = "Все `State` живут в системе Snapshot. " +
                "Она запоминает, какие State прочитали, и узнаёт о каждой записи.\n" +
                "Изменения применяются целиком: Compose не увидит половину обновления. " +
                "Обычно это происходит само, вручную — через `Snapshot.withMutableSnapshot`.",
            analogy = "Банковский перевод: деньги либо ушли и пришли, либо нет. Половины перевода не бывает.",
            code = """
                Snapshot.withMutableSnapshot {
                    name = "Аня"  // оба изменения
                    age = 30      // видны разом
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "read-tracking",
            title = "Отслеживание чтений",
            subtitle = "кто читал, тот и обновится",
            definition = "Во время вызова composable-функции Compose записывает, какие State она прочитала. " +
                "При записи в State перезапускаются только читатели.\n" +
                "Поэтому важно, где читать. Передал вниз значение — читает родитель. " +
                "Передал лямбду — читает тот, кто её вызвал.",
            analogy = "Курьер везёт посылку только тем, кто её заказал, а не всему подъезду.",
            code = """
                // читает родитель: он и перезапустится
                Child(offset = scroll.value)
                // читает ребёнок: родителя не тронут
                Child(offset = { scroll.value })
            """.trimIndent(),
        ),
        TheoryCard(
            id = "recompose-scope",
            title = "Recompose Scope",
            subtitle = "что именно перезапускается",
            definition = "Compose перезапускает не весь экран и не одну строчку, " +
                "а ближайшую функцию или лямбду, которая прочитала State. Это её recompose scope.\n" +
                "Поэтому State, прочитанный в маленьком дочернем компоненте, " +
                "обходится дешевле, чем прочитанный наверху экрана.",
            analogy = "Ремонт одной комнаты, а не всей квартиры.",
            code = """
                @Composable
                fun Screen(time: State<Int>) {
                    Header()    // не перезапустится
                    Timer(time) // читает внутри
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "skipping",
            title = "Skipping",
            subtitle = "пропуск функции без изменений",
            definition = "При recomposition Compose сравнивает новые параметры функции со старыми через `equals`. " +
                "Все равны — функция пропускается целиком вместе с детьми.\n" +
                "Это главный источник скорости Compose. Когда пропуск возможен — в следующей карточке.",
            analogy = "Почтовый ящик: новых писем нет — разбирать его не нужно.",
            code = """
                @Composable
                fun Avatar(url: String) { … }

                // url тот же — Avatar пропущен
                Avatar(user.photoUrl)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "stability",
            title = "Stability",
            subtitle = "можно ли верить equals",
            definition = "Тип стабильный, если по `equals` можно понять, изменился ли он. " +
                "Стабильны примитивы, `String`, лямбды и data class из `val` стабильных типов.\n" +
                "Нестабильны классы с `var`, `List` и классы из модулей без Compose. " +
                "Пометить тип вручную — `@Immutable` или `@Stable`.",
            analogy = "Коробка с пломбой: пломба цела — внутрь можно не заглядывать.",
            code = """
                data class A(val name: String) // ✓
                data class B(var name: String) // ✗
                data class C(val tags: List<String>)
                // C нестабилен: List — интерфейс
            """.trimIndent(),
        ),
        TheoryCard(
            id = "strong-skipping",
            title = "Strong Skipping",
            subtitle = "пропуск и с нестабильными параметрами",
            definition = "С Kotlin 2.0.20 режим Strong Skipping включён по умолчанию. " +
                "Нестабильные параметры сравниваются по ссылке (`===`), и функцию всё равно можно пропустить. " +
                "Лямбды запоминаются автоматически.\n" +
                "Но новый объект с теми же данными — другая ссылка, и recomposition будет.",
            analogy = "Охранник смотрит не в документы, а на сам пропуск: та же карточка — проходи.",
            code = """
                // та же ссылка — пропуск
                Tags(tags = user.tags)
                // новый список, данные те же:
                // ссылка другая — перезапуск
                Tags(tags = user.tags.toList())
            """.trimIndent(),
        ),
        TheoryCard(
            id = "slot-table",
            title = "Slot Table",
            subtitle = "где Compose хранит remember",
            definition = "Дерево и все значения `remember` Compose хранит в Slot Table — " +
                "в порядке вызовов.\n" +
                "Значение `remember` привязано к месту в коде и порядку вызова (positional memoization). " +
                "В цикле без `key` оно привязано к номеру итерации: удалил первый элемент — состояние съехало.",
            analogy = "Билет в театр привязан к креслу, а не к человеку: пересел — сидишь по чужому билету.",
            code = """
                for (user in users) {
                    key(user.id) {
                        UserRow(user) // remember внутри
                    }                 // привязан к id
                }
            """.trimIndent(),
        ),
    ),
)

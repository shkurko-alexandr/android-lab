package shkurko.lab.compose.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: где хранить → каким делать → как отдавать из ViewModel.
 */
val statePracticesTopic = TheoryTopic(
    id = "state-practices",
    title = "Состояние",
    subtitle = "где хранить и как отдавать",
    about = "Рецепты для состояния: куда его поднимать и как отдавать наружу, чтобы его не сломали.",
    cards = listOf(
        TheoryCard(
            id = "hoist-to-common-parent",
            title = "Поднимай до общего родителя",
            subtitle = "не выше и не ниже",
            definition = "Храни состояние в самом нижнем общем родителе всех, кто его читает и меняет.\n" +
                "• Ниже — соседи не увидят изменений.\n" +
                "• Выше — лишние recomposition и параметры у тех, кому оно не нужно.\n" +
                "Нужно бизнес-логике или должно пережить поворот — во ViewModel.",
            analogy = "Пульт кладут на журнальный столик — между всеми, кто смотрит, а не в карман одному.",
            code = """
                @Composable
                fun SearchScreen() {
                    // нужен полю и списку — храним тут
                    var query by rememberSaveable { … }
                    SearchField(query) { query = it }
                    Results(query)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "immutable-state",
            title = "Неизменяемое состояние",
            subtitle = "новый объект вместо правки",
            definition = "UiState делай из `val` и неизменяемых коллекций, а изменение — копией: " +
                "`state.copy(name = x)`.\n" +
                "• Compose надёжно видит изменение: новый объект — новое значение.\n" +
                "• Никто не поменяет объект, пока экран его рисует.",
            analogy = "Новая редакция документа вместо правок поверх: всегда ясно, какая версия актуальна.",
            code = """
                _ui.update {
                    it.copy(isLoading = false, user = u)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "expose-read-only-state",
            title = "Наружу — только чтение",
            subtitle = "MutableStateFlow остаётся внутри",
            definition = "ViewModel объявляет свойство как `StateFlow`, а в `field` кладёт `MutableStateFlow`: " +
                "внутри ViewModel оно изменяемое, снаружи — только для чтения.\n" +
                "Экран читает состояние и шлёт события, но поменять его в обход ViewModel не может. " +
                "Так у состояния остаётся один владелец.",
            analogy = "Витрина в музее: смотреть может каждый, а трогать — только смотритель.",
            code = """
                // в ProfileVm
                val ui: StateFlow<ProfileUi>
                    field = MutableStateFlow(ProfileUi())
            """.trimIndent(),
        ),
    ),
)

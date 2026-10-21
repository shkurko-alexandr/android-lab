package shkurko.lab.compose.theory.content.effects

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: что такое side effect и чем его делать → корутина на время жизни функции →
 * когда она перезапускается → подписка с отпиской → сообщить состояние наружу → свежая лямбда в долгом эффекте.
 */
val effectApiTopic = TheoryTopic(
    id = "effect-api",
    title = "Effect API",
    subtitle = "действия вне описания UI",
    about = "Как сделать действие вне описания UI — запрос, подписку, лог — и не повторять " +
        "его при каждой recomposition.",
    cards = listOf(
        TheoryCard(
            id = "side-effect",
            title = "Side Effect",
            subtitle = "действие, заметное снаружи",
            definition = "Side effect меняет мир за пределами функции: запрос, запись в базу, лог, " +
                "показ Snackbar, подписка.\n" +
                "Для них в Compose есть Effect API. Эффект запускается, когда изменения уже на экране, " +
                "и отменяется вместе с уходом функции.",
            analogy = "Режиссёр описывает сцену, а реквизитор в нужный момент выносит предметы.",
            code = """
                LaunchedEffect   // корутина
                DisposableEffect // подписка + отписка
                SideEffect       // после recomposition
                rememberUpdatedState // свежая лямбда
            """.trimIndent(),
        ),
        TheoryCard(
            id = "launched-effect",
            title = "LaunchedEffect",
            subtitle = "корутина на время жизни функции",
            definition = "`LaunchedEffect(key) { … }` запускает корутину, когда функция появляется на экране, " +
                "и отменяет её, когда функция уходит.\n" +
                "Внутри можно вызывать suspend-функции: `delay`, анимации, `showSnackbar`.",
            analogy = "Свет в холодильнике: включается, когда открыл дверь, и гаснет, когда закрыл.",
            code = """
                LaunchedEffect(error) {
                    if (error != null) {
                        snackbar.showSnackbar(error)
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "effect-keys",
            title = "Ключи эффекта",
            subtitle = "когда перезапускать",
            definition = "Сменился ключ — эффект отменяется и запускается заново.\n" +
                "• `Unit` — один раз за время жизни функции.\n" +
                "• `userId` — заново для каждого пользователя.\n" +
                "Ключи — всё, что эффект читает и при смене чего он должен начать сначала.",
            analogy = "Навигатор строит маршрут заново, когда сменился адрес, а не на каждом светофоре.",
            code = """
                LaunchedEffect(userId) {
                    // старый запрос отменится,
                    // начнётся новый
                    profile = api.load(userId)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "disposable-effect",
            title = "DisposableEffect",
            subtitle = "подписаться и отписаться",
            definition = "`DisposableEffect` — для подписок без корутин: слушатели, колбэки, датчики.\n" +
                "Тело подписывается, `onDispose` отписывается. Отписка вызывается, " +
                "когда функция уходит с экрана или меняется ключ. Без `onDispose` код не скомпилируется.",
            analogy = "Взял книгу в библиотеке — обязан вернуть.",
            code = """
                DisposableEffect(sensor) {
                    val l = Listener { angle = it }
                    sensor.register(l)
                    onDispose { sensor.unregister(l) }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "side-effect-api",
            title = "SideEffect",
            subtitle = "сообщить состояние наружу",
            definition = "`SideEffect { … }` выполняется после каждой успешной recomposition. " +
                "Он нужен, чтобы передать актуальное состояние коду не из Compose: аналитике, внешнему SDK.\n" +
                "Если recomposition отменилась, `SideEffect` не вызовется — " +
                "в отличие от кода прямо в теле функции.",
            analogy = "Отчёт начальнику после каждой законченной задачи, а не после каждой попытки.",
            code = """
                @Composable
                fun Screen(user: User) {
                    SideEffect {
                        analytics.setUser(user.id)
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "remember-updated-state",
            title = "rememberUpdatedState",
            subtitle = "свежее значение в долгом эффекте",
            definition = "Эффект с ключом `Unit` захватывает параметры при старте. " +
                "Пришла новая лямбда — эффект о ней не знает и вызовет старую.\n" +
                "`rememberUpdatedState(x)` даёт State с последним значением и не перезапускает эффект.",
            analogy = "Звонишь по имени из контактов и попадаешь на новый номер, даже если человек его сменил.",
            code = """
                fun Splash(onTimeout: () -> Unit) {
                    val current by
                        rememberUpdatedState(onTimeout)
                    LaunchedEffect(Unit) {
                        delay(2000); current()
                    }
                }
            """.trimIndent(),
        ),
    ),
)

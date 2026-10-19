package shkurko.lab.coroutines.theory.content.practices

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок: где запускать (viewModelScope, lifecycleScope) → почему именно там (configuration change) →
 * как собирать (lifecycle-aware) → что хранить (UI state, события) → работа вне экрана (WorkManager).
 */
val androidTopic = TheoryTopic(
    title = "Android",
    subtitle = "ViewModel, жизненный цикл, состояние экрана, WorkManager",
    cards = listOf(
        TheoryCard(
            title = "viewModelScope",
            subtitle = "scope ViewModel",
            definition = "Scope ViewModel: SupervisorJob + Dispatchers.Main.immediate.\n" +
                "Отменяется в onCleared() — когда экран закрыт насовсем, но не при повороте. " +
                "Главное место для корутин экрана.",
            analogy = "Сотрудник на постоянном контракте: переживает ремонт офиса и уходит, когда закрывают отдел.",
            code = """
                class MyVm(val repo: Repo) : ViewModel() {
                    fun refresh() = viewModelScope.launch {
                        repo.sync()
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "Поворот экрана: загрузка во ViewModel продолжается"),
            ),
        ),
        TheoryCard(
            title = "lifecycleScope",
            subtitle = "scope жизненного цикла",
            definition = "Scope Activity или Fragment. Отменяется в onDestroy — в том числе при повороте экрана.\n" +
                "Подходит для работы, привязанной к самому UI: анимации, подсказки, диалоги.",
            analogy = "Работник на одну смену: смена закончилась — ушёл, даже если дело не доделал.",
            code = """
                lifecycleScope.launch {
                    delay(2_000)
                    hint.isVisible = false
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "Та же загрузка в lifecycleScope обрывается при повороте"),
            ),
        ),
        TheoryCard(
            title = "Configuration change",
            subtitle = "смена конфигурации",
            definition = "Поворот экрана, смена темы или языка пересоздают Activity: её поля и lifecycleScope " +
                "пропадают.\n" +
                "Поэтому загрузку держат во ViewModel, а UI только подписывается на её состояние.",
            analogy = "Переезд в новый кабинет: документы из сейфа (ViewModel) едут с тобой, бумажки со стола — нет.",
            code = """
                // Activity пересоздана → подписались снова
                // и сразу получили последнее состояние,
                // без повторной загрузки
                vm.state.collectAsStateWithLifecycle()
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "Поверни эмулятор во время загрузки и сравни ViewModel с lifecycleScope"),
            ),
        ),
        TheoryCard(
            title = "Lifecycle-aware collection",
            subtitle = "сбор с учётом жизненного цикла",
            definition = "Собирать Flow, только пока экран виден (STARTED), и останавливать в фоне: экономит " +
                "батарею и не обновляет невидимый UI.\n" +
                "Простой launch { collect } в lifecycleScope продолжает собирать и в фоне.",
            analogy = "Свет с датчиком движения: горит, только пока ты в комнате.",
            code = """
                lifecycleScope.launch {
                    repeatOnLifecycle(STARTED) {
                        vm.state.collect { render(it) }
                    }
                }
                // в Compose: collectAsStateWithLifecycle()
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "Сверни приложение: какой сбор остановился, а какой нет"),
            ),
        ),
        TheoryCard(
            title = "UI state / UDF",
            subtitle = "однонаправленный поток данных",
            definition = "ViewModel хранит состояние экрана в одном StateFlow<UiState>.\n" +
                "• Данные идут вниз: UI только рисует состояние.\n" +
                "• События идут вверх: UI сообщает о действиях.",
            analogy = "Пульт и телевизор: ты жмёшь кнопку (событие), а картинку меняет сам телевизор (состояние).",
            code = """
                data class UiState(
                    val query: String = "",
                    val items: List<Item> = emptyList(),
                    val loading: Boolean = false,
                )
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "один UiState вместо разрозненных полей"),
                lesson(18, "экран поиска целиком на UDF"),
            ),
        ),
        TheoryCard(
            title = "One-off events",
            subtitle = "одноразовые события",
            definition = "Snackbar или переход на экран — это не состояние, а событие.\n" +
                "• Надёжно: держать событие в UiState и сбрасывать после показа.\n" +
                "• Channel проще, но событие может потеряться, если в этот момент никто не слушает.",
            analogy = "Уведомление о посылке: его должны увидеть ровно один раз — не ноль и не два.",
            code = """
                data class UiState(val error: String?)
                // UI показал ошибку → сообщил ViewModel
                fun errorShown() = _state.update {
                    it.copy(error = null)
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "Ошибка загрузки → Snackbar ровно один раз, даже после поворота"),
            ),
        ),
        TheoryCard(
            title = "WorkManager / CoroutineWorker",
            subtitle = "фоновая работа с гарантией",
            definition = "Для работы, которая должна выполниться, даже если приложение закрыли: синхронизация, " +
                "отправка файлов.\n" +
                "CoroutineWorker — Worker с suspend-функцией doWork(). При сбое система сама перезапустит работу.",
            analogy = "Курьерская служба: отдал посылку — её доставят, даже если ты ушёл домой.",
            code = """
                class SyncWorker(…) : CoroutineWorker(…) {
                    override suspend fun doWork(): Result {
                        repo.sync()
                        return Result.success()
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(19, "Прогресс и отмена фоновой работы"),
            ),
        ),
    ),
)

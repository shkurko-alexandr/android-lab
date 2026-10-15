package shkurko.coroutinelab.theory.content

import shkurko.coroutinelab.theory.TheoryCard
import shkurko.coroutinelab.theory.TheoryTopic

/*
 * Порядок: где запускать (viewModelScope, lifecycleScope) → почему именно там (configuration change) →
 * как собирать (lifecycle-aware) → что хранить (UI state, события) → работа вне экрана (WorkManager).
 */
val androidTopic = TheoryTopic(
    title = "Android",
    subtitle = "ViewModel, жизненный цикл, состояние экрана, WorkManager",
    cards = listOf(
        TheoryCard(
            term = "viewModelScope",
            translation = "scope ViewModel",
            definition = "Scope ViewModel: SupervisorJob + Dispatchers.Main.immediate. Отменяется в onCleared(), " +
                "когда экран закрыт насовсем, но не при повороте. Главное место для корутин экрана.",
            analogy = "Сотрудник на постоянном контракте: переживает ремонт офиса и уходит, когда закрывают отдел.",
            code = """
                class MyVm(val repo: Repo) : ViewModel() {
                    fun refresh() = viewModelScope.launch {
                        repo.sync()
                    }
                }
            """.trimIndent(),
            lessons = listOf(17),
        ),
        TheoryCard(
            term = "lifecycleScope",
            translation = "scope жизненного цикла",
            definition = "Scope Activity или Fragment. Отменяется в onDestroy, в том числе при повороте экрана. " +
                "Подходит для работы, привязанной к самому UI: анимации, подсказки, диалоги.",
            analogy = "Работник на одну смену: смена закончилась — ушёл, даже если дело не доделал.",
            code = """
                lifecycleScope.launch {
                    delay(2_000)
                    hint.isVisible = false
                }
            """.trimIndent(),
            lessons = listOf(17),
        ),
        TheoryCard(
            term = "Configuration change",
            translation = "смена конфигурации",
            definition = "Поворот экрана, смена темы или языка пересоздают Activity: её поля и lifecycleScope " +
                "пропадают. Поэтому загрузку держат во ViewModel, а UI только подписывается на её состояние.",
            analogy = "Переезд в новый кабинет: документы из сейфа (ViewModel) едут с тобой, бумажки со стола — нет.",
            code = """
                // Activity пересоздана → подписались снова
                // и сразу получили последнее состояние,
                // без повторной загрузки
                vm.state.collectAsStateWithLifecycle()
            """.trimIndent(),
            lessons = listOf(17),
        ),
        TheoryCard(
            term = "Lifecycle-aware collection",
            translation = "сбор с учётом жизненного цикла",
            definition = "Собирать Flow, только пока экран виден (STARTED), и останавливать в фоне: экономит батарею " +
                "и не обновляет невидимый UI. Простой launch { collect } в lifecycleScope собирает и в фоне.",
            analogy = "Свет с датчиком движения: горит, только пока ты в комнате.",
            code = """
                lifecycleScope.launch {
                    repeatOnLifecycle(STARTED) {
                        vm.state.collect { render(it) }
                    }
                }
                // в Compose: collectAsStateWithLifecycle()
            """.trimIndent(),
            lessons = listOf(17),
        ),
        TheoryCard(
            term = "UI state / UDF",
            translation = "состояние экрана / однонаправленный поток данных",
            definition = "ViewModel хранит всё состояние экрана в одном StateFlow<UiState>. UI только рисует это " +
                "состояние и отправляет события наверх. Данные идут вниз, события — вверх (unidirectional data flow).",
            analogy = "Пульт и телевизор: ты жмёшь кнопку (событие), а картинку меняет сам телевизор (состояние).",
            code = """
                data class UiState(
                    val query: String = "",
                    val items: List<Item> = emptyList(),
                    val loading: Boolean = false,
                )
            """.trimIndent(),
            lessons = listOf(17, 18),
        ),
        TheoryCard(
            term = "One-off events",
            translation = "одноразовые события",
            definition = "Snackbar или переход на экран — это не состояние. Надёжный способ — тоже держать их " +
                "в UiState и сбрасывать после показа. Channel проще, но событие может потеряться, " +
                "если в этот момент никто не слушает.",
            analogy = "Уведомление о посылке: его должны увидеть ровно один раз — не ноль и не два.",
            code = """
                data class UiState(val error: String?)
                // UI показал ошибку → сообщил ViewModel
                fun errorShown() = _state.update {
                    it.copy(error = null)
                }
            """.trimIndent(),
            lessons = listOf(17),
        ),
        TheoryCard(
            term = "WorkManager / CoroutineWorker",
            translation = "фоновая работа с гарантией",
            definition = "Для работы, которая должна выполниться, даже если приложение закрыли: синхронизация, " +
                "отправка файлов. CoroutineWorker — Worker с suspend-функцией doWork(). При сбое система " +
                "сама перезапустит работу.",
            analogy = "Курьерская служба: отдал посылку — её доставят, даже если ты ушёл домой.",
            code = """
                class SyncWorker(…) : CoroutineWorker(…) {
                    override suspend fun doWork(): Result {
                        repo.sync()
                        return Result.success()
                    }
                }
            """.trimIndent(),
            lessons = listOf(19),
        ),
    ),
)

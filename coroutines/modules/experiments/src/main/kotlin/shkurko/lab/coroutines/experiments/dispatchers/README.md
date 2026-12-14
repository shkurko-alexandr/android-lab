# Dispatchers и потоки

**Цель:** понимать, какой диспетчер для какой работы, и уметь делать main-safe функции.
**Время:** ~1 ч.

## Ключевые идеи

| Диспетчер | Потоки | Для чего |
|---|---|---|
| `Dispatchers.Main` | один UI-поток | Обновление UI, лёгкая логика |
| `Dispatchers.Main.immediate` | тот же | Как Main, но без лишней постановки в очередь, если мы уже на main. Его используют `viewModelScope` и `lifecycleScope` |
| `Dispatchers.Default` | = числу ядер (минимум 2) | CPU-работа: парсинг, сортировка, обработка картинок |
| `Dispatchers.IO` | до 64 (или больше, если ядер > 64) | **Блокирующие** вызовы: файлы, JDBC, синхронные HTTP-клиенты |
| `Dispatchers.Unconfined` | «где разбудили» | Почти никогда в прикладном коде |
| `X.limitedParallelism(n)` | не больше n потоков из X | Ограничить доступ к ресурсу (БД, слабый сервер) |

- **Default и IO делят один пул потоков** (`DefaultDispatcher-worker-N`). Переход между ними часто не меняет поток.
- Корутины в Room, Retrofit и Ktor **уже** main-safe: оборачивать их в `withContext(IO)` не нужно.
- `withContext` — способ «сходить» на другой поток и вернуться с результатом.

## Как изучать

1. Теория: Thread Pool, Concurrency / Parallelism («Основы › Потоки»), Starvation («Основы › Проблемы потоков»); Dispatcher, Main-Safety («Корутины › Основы»); Dispatchers.Main.immediate («Каверзные вопросы»).
2. Приложение (цвет полосы на таймлайне — поток):
   - «Чтение и фильтры» — чтение занимает все потоки Default. Когда стартуют фильтры?
   - «Чтение уходит на IO» — те же задачи, но чтение на IO. Когда фильтры готовы теперь?
   - «limitedParallelism» — задачи парами.
   - «Кнопка «Отправить»» и «Кнопка на immediate» — тот же обработчик на `Main` и на `Main.immediate`: где в логе спиннер относительно конца обработчика.
   - «Unconfined» — после delay корутина на DefaultExecutor: это не Dispatchers.Default.
   - «Три «сразу»» — UNDISPATCHED, Main.immediate и Unconfined стартуют одинаково, а после delay расходятся по потокам.
   - «Фото с фильтром» — полоса одной корутины меняет цвет.
3. `Dispatchers.kt`: класс `ReportGenerator` — эталон main-safe класса с внедрёнными диспетчерами.
4. Playground `dispatchers/Dispatchers.kt`: считает реальное число потоков у каждого диспетчера и показывает свой диспетчер из Executor.
5. Тесты `DispatchersTest.kt`: как подменять диспетчеры и как проверять параллелизм.

## Идиомы и лайфхаки

```kotlin
// main-safe репозиторий: вызывающему не нужно думать о потоках
class FileRepository(private val io: CoroutineDispatcher) {
    suspend fun read(path: String): String = withContext(io) { File(path).readText() }
}

// не больше 4 одновременных запросов к БД
private val dbDispatcher = Dispatchers.IO.limitedParallelism(4)

// свой однопоточный диспетчер (не забудь close!)
val single = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
```
- Не пиши `withContext(Dispatchers.Main)` в коде, который и так запущен в `viewModelScope`.
- Тяжёлый цикл на Default стоит разбавлять `yield()`: он даст другим корутинам шанс выполниться (и проверит отмену, тема `cancellation`).
- `Dispatchers.IO` в продакшен-коде внедряй через конструктор: в тестах его заменит `StandardTestDispatcher`.

## Частые ошибки

- Блокирующий I/O на Default: голодание всех CPU-задач приложения.
- CPU-работа на IO: работает, но плодит потоки сверх числа ядер, и они конкурируют.
- `withContext(Dispatchers.IO) { roomDao.suspendQuery() }` — лишнее, Room сам переключается.
- Создание `newSingleThreadContext` / Executor-диспетчера без `close()` — утечка потоков.

## Задания

1. Поменяй в опыте «Чтение и фильтры» число чтений на `cores - 1`. Когда теперь будут готовы фильтры и почему?
2. Добавь опыт с `Dispatchers.Default.limitedParallelism(1)` и 3 задачами. Это «последовательный» диспетчер: гарантирует, что задачи не идут одновременно, хотя поток может меняться.
3. Напиши тест для `ReportGenerator`, который проверяет, что `fileContent` вызывается ровно один раз.

## Вопросы для самопроверки

<details><summary>1. Почему в Default столько потоков, сколько ядер?</summary>
CPU-задачи всё время что-то считают. Больше потоков, чем ядер, не ускорит счёт, а только добавит переключений.
</details>

<details><summary>2. Почему IO разрешено иметь 64 потока?</summary>
Блокирующие задачи почти всё время ждут (диск, сеть) и не нагружают процессор. Много потоков позволяет ждать многое одновременно.
</details>

<details><summary>3. Почему viewModelScope использует Main.immediate, а не Main?</summary>
Если мы уже на main, Main.immediate выполняет код сразу, без постановки в очередь. Меньше задержек, и состояние обновляется в том же кадре.
</details>

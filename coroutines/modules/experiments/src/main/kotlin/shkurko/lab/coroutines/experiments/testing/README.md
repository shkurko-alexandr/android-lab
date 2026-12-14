# Тестирование корутин и Flow

**Цель:** писать быстрые и надёжные тесты корутин: виртуальное время, управление планировщиком, бесконечные
потоки, ViewModel и Flow. Сводный гайд по тестам всех тем.
**Время:** ~1 ч.

## Ключевые идеи

- **`runTest { }`** — тест в виртуальном времени: `delay(10_000)` не ждёт, планировщик сразу двигает часы.
  `currentTime` — сколько виртуального времени прошло.
- **Планировщик двигаешь сам:** `runCurrent()` — выполнить готовое, не двигая время; `advanceTimeBy(ms)` —
  сдвинуть время и выполнить то, что подошло; `advanceUntilIdle()` — до конца всех задач.
- **`StandardTestDispatcher`** (по умолчанию) ставит новые корутины в очередь — порядок предсказуем.
  **`UnconfinedTestDispatcher`** запускает их сразу — удобно для сбора `StateFlow` в фоне теста.
- **`backgroundScope`** — для бесконечных корутин (сбор горячего потока, тикер): отменяется сам в конце теста.
  Обычный `launch` с бесконечной работой не даст `runTest` закончиться.
- **Turbine** (`flow.test { awaitItem() }`) — проверка Flow по шагам: лишнее значение или нехватка — тест падает.
- **`Dispatchers.Main`** в unit-тесте не существует: подмени его — `Dispatchers.setMain(testDispatcher)`; в курсе
  это `MainDispatcherExtension` из `testutil`.
- **Диспетчер — параметр:** класс принимает `ioDispatcher: CoroutineDispatcher = Dispatchers.IO`, тест передаёт
  `StandardTestDispatcher(testScheduler)` — и IO тоже идёт в виртуальном времени.

## Как изучать

1. Пройди уроки, где стоят эти опыты, — список в `coroutines/docs/EXPERIMENT_TOPICS.md`. Часть опытов в уроки не вошла:
   их смотри в коде и тестах.
2. Открой `Testing.kt` — код, который тестируем: `slowSum`, `reminders`, `ticker`, `Counter`,
   `ProfileRepository`. Опыты — в
   `TestingExperiments.kt`: те же тесты, но с логом вместо `assert`.
3. В приложении:
   - «Виртуальное время»: виртуально 10 000 мс, на самом деле — доли секунды (первый `runTest` дольше: грузятся классы).
   - «Два напоминания»: после `advanceTimeBy(1500)` — одно напоминание, после `advanceUntilIdle()` — оба.
   - «Тест репозитория»: на настоящем IO тест идёт секунду, а `currentTime` — 0; с
     `StandardTestDispatcher(testScheduler)` та же секунда виртуальная (`ProfileRepository`).
   - «Порядок запуска»: «Standard» и «Unconfined» — строки в обратном порядке.
   - «Бесконечный тикер»: три тика, и тест закончен, хотя тикер бесконечный.
   - «Счётчик по шагам»: `awaitItem` — 0, потом 1.
4. Тесты `TestingTest.kt` — то же с проверками. Тесты других тем:
   - темы `suspension` и `builders`: `runTest`, `runCurrent`, `currentTime`;
   - тема `dispatchers`: подмена диспетчеров, `StandardTestDispatcher(testScheduler)`;
   - тема `structured`: «тесты-исследования» правил библиотеки;
   - темы про Flow, от `coldflow` до `bridges`: Flow через `toList()` и Turbine;
   - темы `lifecycle` и `work`: StateFlow, `stateIn`, логика воркера без Android.

## Под капотом

`runTest` создаёт `TestScope` с `StandardTestDispatcher` и `TestCoroutineScheduler`. `delay` в нём не ставит
таймер, а кладёт задачу в очередь планировщика с виртуальным временем. Когда больше нечего выполнять сейчас,
планировщик перескакивает к ближайшей задаче — поэтому 10 с ожидания проходят мгновенно. Все тестовые
диспетчеры, созданные с одним `testScheduler`, делят одни часы.

## Идиомы и лайфхаки

- Тест ViewModel: `MainDispatcherExtension` + `viewModel.state.test { … }` (Turbine).
- Репозиторий с `withContext(ioDispatcher)` — передай тестовый диспетчер в конструктор.
- Ожидание с таймаутом проверяй через `advanceTimeBy` и `isActive`, а не `Thread.sleep`.

## Частые ошибки

- `Thread.sleep` или настоящий `Dispatchers.IO` в тесте — тест медленный и нестабильный.
- `launch { flow.collect {} }` горячего потока в тесте — `runTest` не закончится; нужен `backgroundScope`.
- Новый `StandardTestDispatcher()` без `testScheduler` — у него свои часы, `advanceTimeBy` его не двигает.
- Забыть `setMain` — `IllegalStateException: Module with the Main dispatcher is missing`.

## Задания

1. Напиши тест `withTimeout(1000) { slowSum(1, 2) }` — что бросит и на какой виртуальной секунде?
2. Проверь `retry(3)` из темы `flowerrors`: сколько попыток и сколько виртуального времени с паузой 1 с между ними?
3. Сделай `Counter` с `viewModelScope`-подобным scope и протестируй его с `MainDispatcherExtension`.

## Вопросы для самопроверки

<details><summary>1. Почему delay(10_000) в runTest проходит мгновенно?</summary>
Планировщик теста не ждёт реальное время: когда выполнять сейчас нечего, он перескакивает виртуальные часы к ближайшей отложенной задаче.
</details>

<details><summary>2. Чем advanceTimeBy отличается от advanceUntilIdle?</summary>
advanceTimeBy сдвигает часы на заданное время и выполняет только то, что подошло к этому моменту. advanceUntilIdle выполняет всё, что есть в очереди, сколько бы времени это ни заняло.
</details>

<details><summary>3. Зачем backgroundScope?</summary>
runTest ждёт всех своих детей. Бесконечная корутина в обычном launch не даст тесту закончиться; backgroundScope отменяется автоматически в конце теста.
</details>

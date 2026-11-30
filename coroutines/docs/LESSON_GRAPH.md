# Граф уроков Coroutines Lab

Генерирует `LessonGraphDocTest` из `Concepts.kt`, `PlannedConcepts.kt` и уроков — руками не править.
Обновить: `UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*LessonGraphDocTest*' --rerun`.
Правила — `docs/product/content/LESSONS.md`.

## Уроки

Стрелка A → B: урок B опирается на понятие, введённое в A; стрелки, которые следуют из других, убраны.
Пунктирная рамка — урок из плана, ещё не сделан.

```mermaid
flowchart TD
  subgraph m0["0. Зачем асинхронность"]
    L1["1. Почему экран зависает"]
    L2["2. Ждать или считать"]
    L3["3. Как жили без корутин"]
  end
  subgraph m1["1. Первая корутина"]
    L4["4. Что такое корутина"]
    L5["5. Как запустить корутину"]
    L6["6. Чем корутины лучше"]
  end
  subgraph m2["2. Запуск и ожидание"]
    L7["7. launch и Job"]
    L8["8. async и await"]
    L9["9. Где живут корутины"]
  end
  subgraph m3["3. Контекст корутины"]
    L10["10. Контекст корутины"]
  end
  subgraph m4["4. Потоки и диспетчеры"]
    L11["11. suspend — не фон"]
    L12["12. Main, IO, Default"]
    L13["13. Сколько одновременно"]
  end
  subgraph m5["5. Отмена"]
    L14["14. Отмена — просьба"]
    L15["15. CancellationException и чистка"]
    L16["16. Таймауты"]
    L17["17. Дерево корутин"]
  end
  subgraph m6["6. Ошибки"]
    L18["18. Ошибка идёт вверх"]
    L19["19. async и ошибки"]
    L20["20. SupervisorJob и обработчик"]
  end
  subgraph m7["7. Под капотом"]
    L21["21. Точка приостановки"]
    L22["22. Колбэк → suspend изнутри"]
    L23["23. Возврат в поток"]
  end
  subgraph m8["8. Общие данные"]
    L24["24. Общее изменяемое состояние"]
    L25["25. Atomic и Mutex"]
    L26["26. Один поток и неизменяемые данные"]
  end
  subgraph m9["9. Flow"]
    L27["27. Холодный Flow"]
    L28["28. Операторы"]
    L29["29. flowOn"]
    L30["30. Медленный коллектор"]
    L31["31. debounce и sample"]
    L32["32. Комбинирование"]
    L33["33. Ошибки и retry"]
  end
  subgraph m10["10. Горячие flow"]
    L34["34. Горячий flow и StateFlow"]
    L35["35. MutableStateFlow и update"]
    L36["36. SharedFlow и shareIn"]
    L37["37. callbackFlow"]
  end
  subgraph m11["11. Каналы"]
    L38["38. Channel и события"]
    L39["39. produce и fan-out"]
    L40["40. select и channelFlow"]
  end
  subgraph m12["12. Android"]
    L41["41. Жизненный цикл"]
    L42["42. Мини-фича «поиск»"]
  end
  subgraph m13["13. Android: фон и Compose"]
    L43["43. WorkManager"]
    L44["44. Корутины в Compose"]
  end
  subgraph m14["14. Тестирование"]
    L45["45. runTest и виртуальное время"]
    L46["46. Диспетчеры в тестах"]
    L47["47. Turbine"]
  end
  L1 --> L2
  L2 --> L3
  L3 --> L4
  L4 --> L5
  L5 --> L6
  L5 --> L7
  L7 --> L8
  L8 --> L9
  L7 --> L10
  L10 --> L11
  L11 --> L12
  L11 --> L13
  L11 --> L14
  L14 --> L15
  L15 --> L16
  L9 --> L17
  L17 --> L18
  L18 --> L19
  L10 --> L20
  L18 --> L20
  L5 --> L21
  L7 --> L22
  L21 --> L22
  L9 --> L23
  L11 --> L23
  L21 --> L23
  L11 --> L24
  L24 --> L25
  L13 --> L26
  L25 --> L26
  L5 --> L27
  L15 --> L28
  L27 --> L28
  L11 --> L29
  L27 --> L29
  L29 --> L30
  L28 --> L31
  L29 --> L31
  L31 --> L32
  L18 --> L33
  L27 --> L33
  L9 --> L34
  L29 --> L34
  L25 --> L35
  L34 --> L35
  L34 --> L36
  L22 --> L37
  L27 --> L37
  L35 --> L38
  L36 --> L38
  L13 --> L39
  L38 --> L39
  L37 --> L40
  L39 --> L40
  L34 --> L41
  L37 --> L41
  L32 --> L42
  L35 --> L42
  L9 --> L43
  L15 --> L43
  L27 --> L43
  L41 --> L44
  L5 --> L45
  L34 --> L46
  L45 --> L46
  L35 --> L47
  L45 --> L47
  classDef planned stroke-dasharray: 5 5
  class  planned
```

## Магия

Форма понятия, показанная до его урока с пояснением «зачем» на месте; дальше она знакома.

| Урок | Форма | Понятия (вводит урок) |
|---|---|---|
| 1 | Thread.sleep — «запрос» на потоке | поток (2), блокирующий вызов (2) |
| 2 | фоновый поток | фоновый поток (3) |
| 3 | корутина | корутина (4) |
| 4 | launch { } — запустить корутину | launch (5), scope (5) |
| 5 | lifecycleScope | lifecycleScope (9) |
| 5 | viewModelScope | viewModelScope (9) |
| 10 | диспетчер — на каком потоке | диспетчер (11), Dispatchers.Default (11), Dispatchers.IO (11), Dispatchers.Main (11) |

## Модуль 3. Контекст корутины

Понятия модуля (рамка) и понятия курса, которым они нужны напрямую; в скобках — урок.
Пунктир от понятия — ссылка вперёд на второстепенное (`later`); от урока — магия до урока модуля.

```mermaid
flowchart LR
  subgraph ctx["модуль 3"]
    C32["CoroutineContext (10)"]
    C33["CoroutineName (10)"]
    C34["наследование контекста (10)"]
  end
  C35["withContext (11)"]
  C43["NonCancellable (15)"]
  C48["SupervisorJob (20)"]
  C49["CoroutineExceptionHandler (20)"]
  C53["ContinuationInterceptor (23)"]
  C63["flowOn (29)"]
  C28["диспетчер (11)"]
  C32 --> C33
  C32 --> C34
  C32 --> C35
  C32 --> C43
  C32 --> C48
  C32 --> C49
  C32 --> C53
  C32 --> C63
  C32 -.-> C28
```

## Уроки по понятиям

«Опирается» — предпосылки вводимых понятий и найденное в карточках, описаниях и коде опытов.

| № | Урок | Вводит | Опирается на |
|---|---|---|---|
| 1 | Почему экран зависает | главный поток, кадр, jank, ANR |  |
| 2 | Ждать или считать | блокирующий вызов, поток, I/O-bound, CPU-bound, пул потоков | главный поток (1) |
| 3 | Как жили без корутин | фоновый поток, runOnUiThread, колбэк | главный поток (1), поток (2), блокирующий вызов (2) |
| 4 | Что такое корутина | корутина, suspend-функция, delay | главный поток (1), кадр (1), поток (2), блокирующий вызов (2), колбэк (3) |
| 5 | Как запустить корутину | launch, scope, runBlocking | главный поток (1), кадр (1), блокирующий вызов (2), поток (2), корутина (4), suspend-функция (4), delay (4) |
| 6 | Чем корутины лучше |  | блокирующий вызов (2), поток (2), колбэк (3), корутина (4), delay (4), scope (5), launch (5) |
| 7 | launch и Job | Job, join, cancel, дочерняя корутина | корутина (4), suspend-функция (4), delay (4), launch (5), scope (5) |
| 8 | async и await | async, Deferred, await, coroutineScope | suspend-функция (4), корутина (4), delay (4), launch (5), scope (5), Job (7), дочерняя корутина (7) |
| 9 | Где живут корутины | viewModelScope, lifecycleScope | колбэк (3), корутина (4), delay (4), suspend-функция (4), scope (5), launch (5), cancel (7), coroutineScope (8) |
| 10 | Контекст корутины | CoroutineContext, CoroutineName, наследование контекста | фоновый поток (3), корутина (4), launch (5), scope (5), Job (7), дочерняя корутина (7) |
| 11 | suspend — не фон | диспетчер, Dispatchers.Main, Dispatchers.Default, Dispatchers.IO, withContext, main-safe | главный поток (1), кадр (1), пул потоков (2), CPU-bound (2), I/O-bound (2), блокирующий вызов (2), поток (2), фоновый поток (3), корутина (4), suspend-функция (4), scope (5), launch (5), CoroutineContext (10), CoroutineName (10) |
| 12 | Main, IO, Default |  | блокирующий вызов (2), поток (2), фоновый поток (3), корутина (4), suspend-функция (4), scope (5), launch (5), диспетчер (11), Dispatchers.Default (11), Dispatchers.IO (11), withContext (11) |
| 13 | Сколько одновременно | limitedParallelism, Semaphore | блокирующий вызов (2), поток (2), suspend-функция (4), корутина (4), delay (4), launch (5), scope (5), диспетчер (11), Dispatchers.IO (11) |
| 14 | Отмена — просьба | кооперативная отмена, ensureActive | блокирующий вызов (2), корутина (4), suspend-функция (4), delay (4), scope (5), launch (5), cancel (7), Job (7), диспетчер (11), Dispatchers.Default (11) |
| 15 | CancellationException и чистка | CancellationException, чистка в finally, NonCancellable | корутина (4), suspend-функция (4), delay (4), scope (5), launch (5), cancel (7), дочерняя корутина (7), Job (7), CoroutineContext (10), withContext (11), кооперативная отмена (14) |
| 16 | Таймауты | withTimeout | блокирующий вызов (2), корутина (4), delay (4), suspend-функция (4), scope (5), launch (5), cancel (7), диспетчер (11), Dispatchers.Default (11), ensureActive (14), CancellationException (15) |
| 17 | Дерево корутин | дерево корутин | корутина (4), delay (4), suspend-функция (4), scope (5), launch (5), дочерняя корутина (7), cancel (7), Job (7), coroutineScope (8), viewModelScope (9) |
| 18 | Ошибка идёт вверх | ошибка идёт вверх | корутина (4), delay (4), launch (5), scope (5), дочерняя корутина (7), viewModelScope (9), дерево корутин (17) |
| 19 | async и ошибки | ошибка в async | корутина (4), delay (4), suspend-функция (4), launch (5), scope (5), дочерняя корутина (7), async (8), await (8), coroutineScope (8), ошибка идёт вверх (18) |
| 20 | SupervisorJob и обработчик | SupervisorJob, CoroutineExceptionHandler | корутина (4), delay (4), launch (5), scope (5), Job (7), дочерняя корутина (7), coroutineScope (8), viewModelScope (9), CoroutineContext (10), CoroutineName (10), наследование контекста (10), ошибка идёт вверх (18) |
| 21 | Точка приостановки | Continuation, suspendCoroutine | главный поток (1), кадр (1), suspend-функция (4), корутина (4), delay (4), scope (5), launch (5) |
| 22 | Колбэк → suspend изнутри | suspendCancellableCoroutine | колбэк (3), suspend-функция (4), корутина (4), delay (4), scope (5), launch (5), cancel (7), suspendCoroutine (21), Continuation (21) |
| 23 | Возврат в поток | ContinuationInterceptor, Main.immediate | главный поток (1), корутина (4), delay (4), scope (5), launch (5), viewModelScope (9), lifecycleScope (9), CoroutineContext (10), диспетчер (11), Dispatchers.Main (11), Continuation (21) |
| 24 | Общее изменяемое состояние | общее изменяемое состояние, гонка | главный поток (1), поток (2), корутина (4), suspend-функция (4), delay (4), scope (5), launch (5), диспетчер (11), Dispatchers.Default (11) |
| 25 | Atomic и Mutex | atomic, Mutex | главный поток (1), suspend-функция (4), корутина (4), delay (4), scope (5), launch (5), диспетчер (11), Dispatchers.Default (11), общее изменяемое состояние (24), гонка (24) |
| 26 | Один поток и неизменяемые данные | один поток, неизменяемые данные | главный поток (1), корутина (4), suspend-функция (4), scope (5), launch (5), диспетчер (11), Dispatchers.Default (11), withContext (11), limitedParallelism (13), общее изменяемое состояние (24), гонка (24), Mutex (25) |
| 27 | Холодный Flow | Flow | suspend-функция (4), корутина (4), delay (4), scope (5), launch (5) |
| 28 | Операторы | операторы Flow | корутина (4), delay (4), suspend-функция (4), scope (5), launch (5), чистка в finally (15), Flow (27) |
| 29 | flowOn | flowOn | блокирующий вызов (2), корутина (4), suspend-функция (4), delay (4), scope (5), launch (5), CoroutineContext (10), диспетчер (11), Dispatchers.IO (11), withContext (11), Flow (27) |
| 30 | Медленный коллектор | медленный коллектор | корутина (4), suspend-функция (4), delay (4), scope (5), launch (5), Flow (27), flowOn (29) |
| 31 | debounce и sample | debounce | кадр (1), delay (4), корутина (4), scope (5), launch (5), Flow (27), операторы Flow (28), flowOn (29) |
| 32 | Комбинирование | комбинирование Flow | корутина (4), delay (4), scope (5), launch (5), Flow (27), операторы Flow (28), flowOn (29), debounce (31) |
| 33 | Ошибки и retry | ошибки Flow | корутина (4), delay (4), scope (5), launch (5), ошибка идёт вверх (18), Flow (27) |
| 34 | Горячий flow и StateFlow | StateFlow | корутина (4), delay (4), scope (5), launch (5), lifecycleScope (9), viewModelScope (9), Flow (27), flowOn (29) |
| 35 | MutableStateFlow и update | MutableStateFlow и update | delay (4), корутина (4), scope (5), launch (5), диспетчер (11), Dispatchers.Default (11), гонка (24), Mutex (25), atomic (25), Flow (27), StateFlow (34) |
| 36 | SharedFlow и shareIn | SharedFlow | корутина (4), delay (4), scope (5), launch (5), viewModelScope (9), Flow (27), flowOn (29), StateFlow (34) |
| 37 | callbackFlow | callbackFlow | колбэк (3), корутина (4), suspend-функция (4), delay (4), scope (5), launch (5), cancel (7), Continuation (21), suspendCancellableCoroutine (22), Flow (27) |
| 38 | Channel и события | Channel | suspend-функция (4), корутина (4), delay (4), launch (5), scope (5), viewModelScope (9), lifecycleScope (9), CoroutineName (10), Flow (27), StateFlow (34), MutableStateFlow и update (35), SharedFlow (36) |
| 39 | produce и fan-out | produce, fan-out | корутина (4), delay (4), scope (5), launch (5), CoroutineName (10), Semaphore (13), SharedFlow (36), Channel (38) |
| 40 | select и channelFlow | select, channelFlow | колбэк (3), корутина (4), delay (4), suspend-функция (4), launch (5), scope (5), cancel (7), Deferred (8), CoroutineContext (10), CoroutineName (10), withContext (11), Flow (27), callbackFlow (37), Channel (38), produce (39) |
| 41 | Жизненный цикл | repeatOnLifecycle | колбэк (3), delay (4), корутина (4), launch (5), lifecycleScope (9), viewModelScope (9), CoroutineName (10), Flow (27), flowOn (29), StateFlow (34), callbackFlow (37) |
| 42 | Мини-фича «поиск» |  | delay (4), scope (5), launch (5), viewModelScope (9), CoroutineName (10), Flow (27), операторы Flow (28), flowOn (29), debounce (31), комбинирование Flow (32), StateFlow (34), MutableStateFlow и update (35) |
| 43 | WorkManager | WorkManager | корутина (4), suspend-функция (4), scope (5), launch (5), viewModelScope (9), CoroutineName (10), ensureActive (14), чистка в finally (15), Flow (27) |
| 44 | Корутины в Compose | LaunchedEffect, rememberCoroutineScope | корутина (4), suspend-функция (4), delay (4), launch (5), scope (5), Job (7), cancel (7), viewModelScope (9), CoroutineContext (10), CoroutineName (10), withContext (11), Flow (27), repeatOnLifecycle (41) |
| 45 | runTest и виртуальное время | runTest | кадр (1), delay (4), корутина (4), suspend-функция (4), runBlocking (5), scope (5), launch (5) |
| 46 | Диспетчеры в тестах | тестовые диспетчеры | delay (4), корутина (4), suspend-функция (4), scope (5), launch (5), viewModelScope (9), диспетчер (11), Dispatchers.IO (11), Dispatchers.Main (11), withContext (11), StateFlow (34), runTest (45) |
| 47 | Turbine | Turbine | фоновый поток (3), корутина (4), delay (4), scope (5), launch (5), Flow (27), StateFlow (34), MutableStateFlow и update (35), runTest (45) |

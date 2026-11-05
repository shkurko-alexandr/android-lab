# Граф уроков Coroutines Lab

Генерирует `LessonGraphDocTest` из `Concepts.kt`, `PlannedConcepts.kt` и уроков — руками не править.
Обновить: `UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*LessonGraphDocTest*' --rerun`.
Правила — `docs/LESSONS.md`.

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
    L24["24. ThreadLocal в корутинах"]
  end
  subgraph m8["8. Общие данные"]
    L25["25. Общее изменяемое состояние"]
    L26["26. Mutex и atomic"]
    L27["27. Один поток и неизменяемые данные"]
  end
  subgraph m9["9. Flow"]
    L28["28. Холодный Flow"]
    L29["29. Операторы"]
    L30["30. flowOn"]
    L31["31. Медленный коллектор"]
    L32["32. debounce и sample"]
    L33["33. Комбинирование"]
    L34["34. Ошибки и retry"]
  end
  subgraph m10["10. Горячие потоки"]
    L35["35. StateFlow"]
    L36["36. SharedFlow, stateIn, shareIn"]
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
  L4 --> L6
  L4 --> L7
  L7 --> L8
  L8 --> L9
  L7 --> L10
  L10 --> L11
  L11 --> L12
  L9 --> L13
  L11 --> L13
  L11 --> L14
  L14 --> L15
  L15 --> L16
  L9 --> L17
  L10 --> L17
  L17 --> L18
  L18 --> L19
  L18 --> L20
  L8 --> L21
  L10 --> L21
  L21 --> L22
  L9 --> L23
  L12 --> L23
  L21 --> L23
  L11 --> L24
  L6 --> L25
  L12 --> L25
  L15 --> L26
  L25 --> L26
  L13 --> L27
  L26 --> L27
  L10 --> L28
  L15 --> L29
  L28 --> L29
  L11 --> L30
  L28 --> L30
  L30 --> L31
  L29 --> L32
  L30 --> L33
  L32 --> L33
  L18 --> L34
  L29 --> L34
  L27 --> L35
  L28 --> L35
  L30 --> L36
  L35 --> L36
  L28 --> L37
  L36 --> L38
  L38 --> L39
  L37 --> L40
  L39 --> L40
  L36 --> L41
  L37 --> L41
  L33 --> L42
  L36 --> L42
  L9 --> L43
  L15 --> L43
  L28 --> L43
  L41 --> L44
  L5 --> L45
  L35 --> L46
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
| 4 | lifecycleScope | lifecycleScope (9) |
| 4 | CoroutineName | CoroutineName (10) |
| 6 | join | join (7) |
| 6 | coroutineScope | coroutineScope (9) |
| 6 | мост из колбэка в suspend | cancel (7), Continuation (21), suspendCancellableCoroutine (22) |
| 10 | диспетчер — на каком потоке | диспетчер (11), Dispatchers.Default (11), Dispatchers.IO (11), Dispatchers.Main (12) |
| 10 | CoroutineExceptionHandler | CoroutineExceptionHandler (20) |
| 10 | ContinuationInterceptor | ContinuationInterceptor (23) |

## Модуль 3. Контекст корутины

Понятия модуля (рамка) и понятия курса, которым они нужны напрямую; в скобках — урок.
Пунктир от понятия — ссылка вперёд на второстепенное (`later`); от урока — магия до урока модуля.

```mermaid
flowchart LR
  subgraph ctx["модуль 3"]
    C33["CoroutineContext (10)"]
    C34["CoroutineName (10)"]
    C35["наследование контекста (10)"]
  end
  C36["withContext (11)"]
  C44["NonCancellable (15)"]
  C49["SupervisorJob (20)"]
  C50["CoroutineExceptionHandler (20)"]
  C53["ContinuationInterceptor (23)"]
  C55["ThreadLocal (24)"]
  C62["flowOn (30)"]
  C29["диспетчер (11)"]
  C33 --> C34
  C33 --> C35
  C33 --> C36
  C33 --> C44
  C33 --> C49
  C33 --> C50
  C33 --> C53
  C33 --> C55
  C33 --> C62
  C33 -.-> C29
  U4(["урок 4"]) -.-> C34
```

## Уроки по понятиям

«Опирается» — предпосылки вводимых понятий и найденное в карточках, описаниях и коде опытов.

| № | Урок | Вводит | Опирается на |
|---|---|---|---|
| 1 | Почему экран зависает | главный поток, кадр, jank, ANR |  |
| 2 | Ждать или считать | поток, блокирующий вызов, I/O-bound, CPU-bound, пул потоков | главный поток (1) |
| 3 | Как жили без корутин | фоновый поток, runOnUiThread, колбэк | главный поток (1), поток (2), блокирующий вызов (2) |
| 4 | Что такое корутина | корутина, launch, scope, suspend-функция, delay | главный поток (1), кадр (1), поток (2), блокирующий вызов (2), колбэк (3) |
| 5 | Как запустить корутину | runBlocking | главный поток (1), блокирующий вызов (2), поток (2), фоновый поток (3), launch (4), корутина (4), suspend-функция (4), scope (4), delay (4) |
| 6 | Чем корутины лучше | гонка | главный поток (1), поток (2), блокирующий вызов (2), колбэк (3), корутина (4), delay (4), scope (4), launch (4), suspend-функция (4) |
| 7 | launch и Job | Job, join, cancel, дочерняя корутина | launch (4), scope (4), корутина (4), suspend-функция (4), delay (4) |
| 8 | async и await | async, Deferred, await | launch (4), корутина (4), scope (4), suspend-функция (4), Job (7), дочерняя корутина (7) |
| 9 | Где живут корутины | viewModelScope, lifecycleScope, coroutineScope | scope (4), suspend-функция (4), корутина (4), launch (4), delay (4), cancel (7), дочерняя корутина (7), async (8), await (8) |
| 10 | Контекст корутины | CoroutineContext, CoroutineName, наследование контекста | корутина (4), launch (4), scope (4), delay (4), Job (7), дочерняя корутина (7) |
| 11 | suspend — не фон | диспетчер, withContext, Dispatchers.Default, Dispatchers.IO, main-safe | главный поток (1), пул потоков (2), CPU-bound (2), I/O-bound (2), блокирующий вызов (2), поток (2), корутина (4), suspend-функция (4), scope (4), launch (4), CoroutineContext (10), CoroutineName (10) |
| 12 | Main, IO, Default | Dispatchers.Main | главный поток (1), блокирующий вызов (2), поток (2), корутина (4), scope (4), launch (4), suspend-функция (4), CoroutineName (10), диспетчер (11), Dispatchers.Default (11), Dispatchers.IO (11), main-safe (11) |
| 13 | Сколько одновременно | limitedParallelism, Semaphore | блокирующий вызов (2), поток (2), suspend-функция (4), launch (4), scope (4), корутина (4), delay (4), async (8), await (8), coroutineScope (9), CoroutineName (10), диспетчер (11), Dispatchers.IO (11), withContext (11) |
| 14 | Отмена — просьба | кооперативная отмена, ensureActive | поток (2), блокирующий вызов (2), корутина (4), scope (4), launch (4), suspend-функция (4), delay (4), cancel (7), Job (7), join (7), CoroutineName (10), диспетчер (11), Dispatchers.Default (11), withContext (11), Dispatchers.IO (11) |
| 15 | CancellationException и чистка | CancellationException, чистка в finally, NonCancellable | корутина (4), scope (4), launch (4), suspend-функция (4), delay (4), Job (7), CoroutineContext (10), CoroutineName (10), withContext (11), диспетчер (11), Dispatchers.Default (11), кооперативная отмена (14) |
| 16 | Таймауты | withTimeout | блокирующий вызов (2), корутина (4), launch (4), scope (4), delay (4), suspend-функция (4), cancel (7), CoroutineName (10), диспетчер (11), Dispatchers.Default (11), ensureActive (14), CancellationException (15) |
| 17 | Дерево корутин | дерево корутин | корутина (4), scope (4), launch (4), delay (4), дочерняя корутина (7), cancel (7), Job (7), coroutineScope (9), viewModelScope (9), CoroutineName (10) |
| 18 | Ошибка идёт вверх | ошибка идёт вверх | корутина (4), scope (4), launch (4), delay (4), дочерняя корутина (7), CoroutineName (10), дерево корутин (17) |
| 19 | async и ошибки | ошибка в await | scope (4), launch (4), корутина (4), delay (4), дочерняя корутина (7), async (8), await (8), coroutineScope (9), CoroutineName (10), ошибка идёт вверх (18) |
| 20 | SupervisorJob и обработчик | SupervisorJob, CoroutineExceptionHandler | корутина (4), launch (4), suspend-функция (4), scope (4), delay (4), Job (7), дочерняя корутина (7), viewModelScope (9), lifecycleScope (9), CoroutineContext (10), CoroutineName (10), ошибка идёт вверх (18) |
| 21 | Точка приостановки | Continuation | главный поток (1), кадр (1), suspend-функция (4), корутина (4), scope (4), launch (4), delay (4), await (8), CoroutineName (10) |
| 22 | Колбэк → suspend изнутри | suspendCancellableCoroutine | колбэк (3), suspend-функция (4), корутина (4), scope (4), launch (4), delay (4), cancel (7), CoroutineName (10), Continuation (21) |
| 23 | Возврат в поток | ContinuationInterceptor, Main.immediate | главный поток (1), кадр (1), корутина (4), launch (4), scope (4), delay (4), viewModelScope (9), lifecycleScope (9), CoroutineContext (10), CoroutineName (10), диспетчер (11), Dispatchers.Default (11), Dispatchers.Main (12), Continuation (21) |
| 24 | ThreadLocal в корутинах | ThreadLocal | корутина (4), scope (4), launch (4), delay (4), CoroutineContext (10), CoroutineName (10), наследование контекста (10), withContext (11), диспетчер (11), Dispatchers.IO (11), Dispatchers.Default (11) |
| 25 | Общее изменяемое состояние | общее изменяемое состояние | корутина (4), scope (4), launch (4), suspend-функция (4), delay (4), гонка (6), Job (7), CoroutineName (10), диспетчер (11), Dispatchers.Default (11), Dispatchers.Main (12) |
| 26 | Mutex и atomic | Mutex, atomic | suspend-функция (4), корутина (4), scope (4), launch (4), гонка (6), Job (7), CoroutineName (10), Dispatchers.Default (11), диспетчер (11), чистка в finally (15), общее изменяемое состояние (25) |
| 27 | Один поток и неизменяемые данные | один поток | фоновый поток (3), корутина (4), scope (4), launch (4), suspend-функция (4), гонка (6), Job (7), CoroutineName (10), Dispatchers.IO (11), диспетчер (11), Dispatchers.Default (11), withContext (11), Dispatchers.Main (12), limitedParallelism (13), общее изменяемое состояние (25), Mutex (26) |
| 28 | Холодный Flow | Flow | suspend-функция (4), корутина (4), delay (4), scope (4), launch (4), CoroutineName (10) |
| 29 | Операторы | операторы Flow | scope (4), launch (4), delay (4), suspend-функция (4), CoroutineName (10), чистка в finally (15), Flow (28) |
| 30 | flowOn | flowOn | блокирующий вызов (2), корутина (4), scope (4), launch (4), delay (4), CoroutineContext (10), CoroutineName (10), диспетчер (11), Dispatchers.IO (11), withContext (11), Flow (28) |
| 31 | Медленный коллектор | медленный коллектор | корутина (4), scope (4), launch (4), suspend-функция (4), delay (4), CoroutineName (10), Flow (28), flowOn (30) |
| 32 | debounce и sample | debounce | delay (4), scope (4), launch (4), CoroutineName (10), Flow (28), операторы Flow (29) |
| 33 | Комбинирование | комбинирование Flow | scope (4), launch (4), delay (4), CoroutineName (10), Flow (28), операторы Flow (29), flowOn (30), debounce (32) |
| 34 | Ошибки и retry | ошибки Flow | корутина (4), scope (4), launch (4), delay (4), suspend-функция (4), CoroutineName (10), ошибка идёт вверх (18), Flow (28), операторы Flow (29) |
| 35 | StateFlow | StateFlow | scope (4), launch (4), delay (4), корутина (4), гонка (6), CoroutineName (10), Dispatchers.Default (11), один поток (27), Flow (28) |
| 36 | SharedFlow, stateIn, shareIn | SharedFlow | scope (4), launch (4), delay (4), viewModelScope (9), CoroutineName (10), Flow (28), flowOn (30), StateFlow (35) |
| 37 | callbackFlow | callbackFlow | колбэк (3), корутина (4), suspend-функция (4), scope (4), launch (4), delay (4), cancel (7), CoroutineName (10), Flow (28) |
| 38 | Channel и события | Channel | launch (4), suspend-функция (4), корутина (4), scope (4), delay (4), CoroutineName (10), Flow (28), StateFlow (35), SharedFlow (36) |
| 39 | produce и fan-out | produce, fan-out | scope (4), корутина (4), launch (4), delay (4), CoroutineName (10), Semaphore (13), SharedFlow (36), Channel (38) |
| 40 | select и channelFlow | select, channelFlow | колбэк (3), launch (4), корутина (4), scope (4), suspend-функция (4), cancel (7), Deferred (8), CoroutineContext (10), CoroutineName (10), withContext (11), Flow (28), callbackFlow (37), Channel (38), produce (39) |
| 41 | Жизненный цикл | repeatOnLifecycle | колбэк (3), launch (4), delay (4), scope (4), корутина (4), lifecycleScope (9), viewModelScope (9), CoroutineName (10), Flow (28), flowOn (30), SharedFlow (36), callbackFlow (37) |
| 42 | Мини-фича «поиск» |  | scope (4), launch (4), delay (4), viewModelScope (9), CoroutineName (10), Flow (28), операторы Flow (29), flowOn (30), debounce (32), комбинирование Flow (33), StateFlow (35), SharedFlow (36) |
| 43 | WorkManager | WorkManager | корутина (4), scope (4), suspend-функция (4), launch (4), viewModelScope (9), CoroutineName (10), ensureActive (14), чистка в finally (15), Flow (28) |
| 44 | Корутины в Compose | LaunchedEffect, rememberCoroutineScope | launch (4), scope (4), корутина (4), suspend-функция (4), delay (4), Job (7), cancel (7), viewModelScope (9), CoroutineContext (10), CoroutineName (10), withContext (11), Flow (28), repeatOnLifecycle (41) |
| 45 | runTest и виртуальное время | runTest | кадр (1), delay (4), корутина (4), scope (4), launch (4), suspend-функция (4), runBlocking (5) |
| 46 | Диспетчеры в тестах | тестовые диспетчеры | delay (4), корутина (4), scope (4), launch (4), suspend-функция (4), viewModelScope (9), диспетчер (11), Dispatchers.IO (11), withContext (11), Dispatchers.Main (12), StateFlow (35), runTest (45) |
| 47 | Turbine | Turbine | фоновый поток (3), scope (4), launch (4), корутина (4), delay (4), Flow (28), StateFlow (35), runTest (45) |

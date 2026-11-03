# Граф уроков Coroutines Lab

Генерирует `LessonGraphDocTest` из `Concepts.kt`, `PlannedConcepts.kt` и уроков — руками не править.
Обновить: `UPDATE_DOCS=1 ./gradlew :app:testDebugUnitTest --tests '*LessonGraphDocTest*' --rerun`.
Правила — `docs/LESSONS_PLAN.md`, принцип 7.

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
  subgraph m3["3. Потоки и диспетчеры"]
    L10["10. suspend — не фон"]
    L11["11. Main, IO, Default"]
    L12["12. Сколько одновременно"]
  end
  subgraph m4["4. Контекст корутины"]
    L13["13. Контекст корутины"]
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
    L20["20. SupervisorJob и CoroutineExceptionHandler"]
  end
  subgraph m7["7. Под капотом"]
    L21["21. Точка приостановки и Continuation"]
    L22["22. Колбэк → suspend изнутри"]
    L23["23. Как корутина возвращается в поток"]
    L24["24. ThreadLocal и невидимые переключения"]
  end
  subgraph m8["8. Общие данные"]
    L25["25. Гонка"]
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
    L35["35. StateFlow"]
    L36["36. SharedFlow, stateIn и shareIn"]
    L37["37. callbackFlow"]
  end
  subgraph m10["10. Android"]
    L38["38. Жизненный цикл"]
    L39["39. Мини-фича «поиск»"]
    L40["40. WorkManager"]
  end
  subgraph m11["11. Тестирование"]
    L41["41. runTest и виртуальное время"]
    L42["42. Диспетчеры в тестах"]
    L43["43. Turbine"]
  end
  L1 --> L2
  L2 --> L3
  L3 --> L4
  L4 --> L5
  L4 --> L6
  L4 --> L7
  L7 --> L8
  L8 --> L9
  L4 --> L10
  L10 --> L11
  L9 --> L12
  L10 --> L12
  L7 --> L13
  L11 --> L13
  L7 --> L14
  L13 --> L15
  L14 --> L15
  L15 --> L16
  L9 --> L17
  L17 --> L18
  L18 --> L19
  L13 --> L20
  L18 --> L20
  L4 --> L21
  L7 --> L22
  L21 --> L22
  L13 --> L23
  L21 --> L23
  L13 --> L24
  L6 --> L25
  L25 --> L26
  L12 --> L27
  L25 --> L27
  L4 --> L28
  L28 --> L29
  L13 --> L30
  L28 --> L30
  L28 --> L31
  L29 --> L32
  L29 --> L33
  L18 --> L34
  L28 --> L34
  L28 --> L35
  L35 --> L36
  L28 --> L37
  L9 --> L38
  L28 --> L38
  L4 --> L40
  L5 --> L41
  L10 --> L42
  L41 --> L42
  L28 --> L43
  L41 --> L43
  classDef planned stroke-dasharray: 5 5
  class L14,L15,L16,L17,L18,L19,L20,L21,L22,L23,L24,L25,L26,L27,L28,L29,L30,L31,L32,L33,L34,L35,L36,L37,L38,L39,L40,L41,L42,L43 planned
```

## Упоминания наперёд

Понятие названо раньше своего урока, с пояснением на месте (`mentions` урока).

| Урок | Упоминает | Вводит урок |
|---|---|---|
| 1 | поток | 2 |
| 1 | блокирующий вызов | 2 |
| 2 | фоновый поток | 3 |
| 3 | корутина | 4 |
| 4 | lifecycleScope | 9 |
| 4 | CoroutineName | 13 |
| 5 | CoroutineName | 13 |
| 6 | join | 7 |
| 6 | cancel | 7 |
| 6 | coroutineScope | 9 |
| 6 | CoroutineName | 13 |
| 6 | Continuation | 21 |
| 6 | suspendCancellableCoroutine | 22 |
| 7 | CoroutineName | 13 |
| 8 | coroutineScope | 9 |
| 8 | CoroutineName | 13 |
| 9 | CoroutineName | 13 |
| 10 | CoroutineContext | 13 |
| 10 | CoroutineName | 13 |
| 11 | CoroutineName | 13 |
| 12 | CoroutineName | 13 |
| 13 | CoroutineExceptionHandler | 20 |
| 13 | ContinuationInterceptor | 23 |

## Модуль 4. Контекст корутины

Понятия модуля (рамка) и понятия курса, которым они нужны напрямую; в скобках — урок.
Пунктир — упоминание до урока модуля.

```mermaid
flowchart LR
  subgraph ctx["модуль 4"]
    C37["CoroutineContext (13)"]
    C38["CoroutineName (13)"]
    C39["наследование контекста (13)"]
  end
  C44["NonCancellable (15)"]
  C49["SupervisorJob (20)"]
  C50["CoroutineExceptionHandler (20)"]
  C53["ContinuationInterceptor (23)"]
  C55["ThreadLocal (24)"]
  C62["flowOn (30)"]
  C37 --> C38
  C37 --> C39
  C37 --> C44
  C37 --> C49
  C37 --> C50
  C37 --> C53
  C37 --> C55
  C37 --> C62
  U4(["урок 4"]) -.-> C38
  U5(["урок 5"]) -.-> C38
  U6(["урок 6"]) -.-> C38
  U7(["урок 7"]) -.-> C38
  U8(["урок 8"]) -.-> C38
  U9(["урок 9"]) -.-> C38
  U10(["урок 10"]) -.-> C37
  U10(["урок 10"]) -.-> C38
  U11(["урок 11"]) -.-> C38
  U12(["урок 12"]) -.-> C38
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
| 10 | suspend — не фон | диспетчер, withContext, Dispatchers.Default, Dispatchers.IO, main-safe | главный поток (1), пул потоков (2), CPU-bound (2), I/O-bound (2), блокирующий вызов (2), поток (2), корутина (4), suspend-функция (4), scope (4), launch (4) |
| 11 | Main, IO, Default | Dispatchers.Main | главный поток (1), блокирующий вызов (2), поток (2), корутина (4), scope (4), launch (4), suspend-функция (4), диспетчер (10), Dispatchers.Default (10), Dispatchers.IO (10), main-safe (10) |
| 12 | Сколько одновременно | limitedParallelism, Semaphore | блокирующий вызов (2), поток (2), suspend-функция (4), launch (4), scope (4), корутина (4), delay (4), async (8), await (8), coroutineScope (9), диспетчер (10), Dispatchers.IO (10), withContext (10) |
| 13 | Контекст корутины | CoroutineContext, CoroutineName, наследование контекста | корутина (4), launch (4), scope (4), delay (4), Job (7), дочерняя корутина (7), диспетчер (10), Dispatchers.IO (10), Dispatchers.Default (10), Dispatchers.Main (11) |
| 14 | Отмена — просьба *(план)* | кооперативная отмена, ensureActive | cancel (7), Job (7) |
| 15 | CancellationException и чистка *(план)* | CancellationException, чистка в finally, NonCancellable | withContext (10), CoroutineContext (13), кооперативная отмена (14) |
| 16 | Таймауты *(план)* | withTimeout | CancellationException (15) |
| 17 | Дерево корутин *(план)* | дерево корутин | дочерняя корутина (7), cancel (7), coroutineScope (9) |
| 18 | Ошибка идёт вверх *(план)* | ошибка идёт вверх | дерево корутин (17) |
| 19 | async и ошибки *(план)* | ошибка в await | async (8), ошибка идёт вверх (18) |
| 20 | SupervisorJob и CoroutineExceptionHandler *(план)* | SupervisorJob, CoroutineExceptionHandler | Job (7), CoroutineContext (13), ошибка идёт вверх (18) |
| 21 | Точка приостановки и Continuation *(план)* | Continuation | suspend-функция (4) |
| 22 | Колбэк → suspend изнутри *(план)* | suspendCancellableCoroutine | колбэк (3), cancel (7), Continuation (21) |
| 23 | Как корутина возвращается в поток *(план)* | ContinuationInterceptor, Main.immediate | диспетчер (10), Dispatchers.Main (11), CoroutineContext (13), Continuation (21) |
| 24 | ThreadLocal и невидимые переключения *(план)* | ThreadLocal | withContext (10), CoroutineContext (13) |
| 25 | Гонка *(план)* | общее изменяемое состояние | гонка (6) |
| 26 | Mutex и atomic *(план)* | Mutex, atomic | suspend-функция (4), общее изменяемое состояние (25) |
| 27 | Один поток и неизменяемые данные *(план)* | один поток | limitedParallelism (12), общее изменяемое состояние (25) |
| 28 | Холодный Flow *(план)* | Flow | suspend-функция (4), корутина (4) |
| 29 | Операторы *(план)* | операторы Flow | Flow (28) |
| 30 | flowOn *(план)* | flowOn | диспетчер (10), CoroutineContext (13), Flow (28) |
| 31 | Медленный коллектор *(план)* | медленный коллектор | Flow (28) |
| 32 | debounce и sample *(план)* | debounce | delay (4), операторы Flow (29) |
| 33 | Комбинирование *(план)* | комбинирование Flow | операторы Flow (29) |
| 34 | Ошибки и retry *(план)* | ошибки Flow | ошибка идёт вверх (18), Flow (28) |
| 35 | StateFlow *(план)* | StateFlow | Flow (28) |
| 36 | SharedFlow, stateIn и shareIn *(план)* | SharedFlow | scope (4), StateFlow (35) |
| 37 | callbackFlow *(план)* | callbackFlow | колбэк (3), Flow (28) |
| 38 | Жизненный цикл *(план)* | repeatOnLifecycle | lifecycleScope (9), Flow (28) |
| 39 | Мини-фича «поиск» *(план)* |  |  |
| 40 | WorkManager *(план)* | WorkManager | корутина (4) |
| 41 | runTest и виртуальное время *(план)* | runTest | delay (4), runBlocking (5) |
| 42 | Диспетчеры в тестах *(план)* | тестовые диспетчеры | диспетчер (10), runTest (41) |
| 43 | Turbine *(план)* | Turbine | Flow (28), runTest (41) |

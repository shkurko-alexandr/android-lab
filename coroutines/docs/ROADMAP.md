# Дорожная карта

Уроки идут от простого к сложному. Каждый опирается на предыдущие, поэтому лучше не перескакивать.
Отмечай `[x]`, когда урок пройден: сценарии запущены, тесты прочитаны, задания сделаны, на вопросы для самопроверки можешь ответить своими словами.

## Перед стартом
- [ ] **Теория → Основы**: ликбез по многопоточности
- [ ] Перед каждой частью уроков — разделы теории: «Корутины» (часть I), «Flow» (часть II),
  «Лучшие практики → Android» (часть III), «Тестирование» (часть IV); «Под капотом» в них — после уроков части
- [ ] После частей II–III — «Лучшие практики» и «Устранение проблем»
- [ ] Для работы с существующими проектами — «Миграция»; «Каверзные вопросы» — по желанию

## Часть I. Основы корутин — уроки 1–10 готовы

| | Урок | Главное | Статус |
|---|---|---|---|
| [ ] | 1. suspend и Continuation | приостановка vs блокировка, CPS, state machine, колбэк → suspend | ✅ |
| [ ] | 2. Coroutine builders | launch, async, coroutineScope, withContext, runBlocking, CoroutineStart | ✅ |
| [ ] | 3. CoroutineContext | элементы, +, наследование, свой элемент, ThreadLocal | ✅ |
| [ ] | 4. Dispatchers | Default / IO / Main / immediate / Unconfined, limitedParallelism, main-safety | ✅ |
| [ ] | 5. Structured concurrency | дерево Job, отмена вниз, ошибка вверх, состояния Job, утечки | ✅ |
| [ ] | 6. Отмена | кооперативность, isActive / ensureActive / yield, CPU-цикл, NonCancellable, withTimeout, проглоченный CancellationException, cancel vs cancelChildren | ✅ |
| [ ] | 7. Исключения | launch vs async, CoroutineExceptionHandler, supervisorScope, ловушка `launch(SupervisorJob())` | ✅ |
| [ ] | 8. Параллельная работа | fan-out / fan-in, Semaphore, «первый ответ» через select, частичные ошибки | ✅ |
| [ ] | 9. Общее состояние | гонки, Mutex, atomic, thread confinement, actor | ✅ |
| [ ] | 10. Channels | типы буферов, produce, fan-in / fan-out, select | ✅ |

## Часть II. Flow

| | Урок | Главное | Статус |
|---|---|---|---|
| [ ] | 11. Холодный Flow | builders, операторы, context preservation, flowOn | ✅ |
| [ ] | 12. Backpressure | buffer, conflate, collectLatest, debounce, sample | ✅ |
| [ ] | 13. Комбинирование | flatMapConcat / Merge / Latest, combine, zip | ✅ |
| [ ] | 14. Ошибки | catch, retry / retryWhen, onCompletion, exception transparency | ✅ |
| [ ] | 15. Горячие потоки | StateFlow, SharedFlow, replay / buffer / overflow, stateIn / shareIn, WhileSubscribed | ✅ |
| [ ] | 16. Мосты | callbackFlow, channelFlow, awaitClose | ✅ |

## Часть III. Android

| | Урок | Главное | Статус |
|---|---|---|---|
| [ ] | 17. ViewModel и жизненный цикл | viewModelScope, repeatOnLifecycle, collectAsStateWithLifecycle, поворот экрана, one-shot события | ✅ |
| [ ] | 18. Мини-фича «поиск» | debounce + flatMapLatest, offline-first репозиторий, UiState через combine + stateIn | ✅ |
| [ ] | 19. WorkManager | CoroutineWorker, прогресс, отмена | ✅ |

Compose здесь используется только как простая обвязка: сложные Compose-темы (side effects и т.п.) намеренно не затрагиваются.

## Часть IV. Тестирование

Тесты есть к каждому уроку. Идти по ним стоит параллельно с уроками:
- уроки 1–2: `runTest`, `runCurrent`, `currentTime` — виртуальное время;
- урок 4: подмена диспетчеров, `StandardTestDispatcher(testScheduler)`;
- урок 5: «тесты-исследования» правил библиотеки;
- урок 20 (✅, `l20_testing`): сводный гайд — `StandardTestDispatcher` vs `UnconfinedTestDispatcher`, `MainDispatcherExtension` (JUnit 5), `backgroundScope`, **Turbine**, тесты отмены, таймаутов и retry.

## Часть V. Корутины без многопоточности ✅

Урок 21 — `l21_no_threads`:

- `sequence { }` / `iterator { }` — генераторы, restricted suspension
- suspend как «сценарий»: дождаться ответа диалога, пошаговый визард
- `DeepRecursiveFunction`
- конечный автомат на корутине

## Часть VI. Корутины в Compose ✅

Урок 22 — `l22_compose`: модель эффектов на обычных корутинах (движок опытов не рисует Composable; настоящие эффекты —
в Compose Lab, «Побочные эффекты»):

- `LaunchedEffect(key)` — `launch` в scope композиции, перезапуск по ключу, отмена при уходе
- `rememberCoroutineScope` — scope экрана для нажатий против scope ViewModel

## Бонус ⏳
- Отладка: вкладка Coroutines в отладчике, `-Dkotlinx.coroutines.debug`, чтение stack trace
- Сводный чек-лист антипаттернов

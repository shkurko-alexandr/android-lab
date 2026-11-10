# Coroutines Lab: «Уроки · На практике · Справочник» (2026-11-05)

Решение владельца: уроки — база о технологии, теория — книга практик, справочник — указатель со ссылками на уроки.
Опыты — только в уроках. Что уже есть в уроках — удалено; что в уроки не вошло — **оставлено в коде** на просмотр
(17 карточек — пакет `theory/unused`, 27 опытов — в своих темах), разбор —
`docs/backlog/coroutines/coroutines-024-unused-after-three-sections.md`.

## Было → стало
| | Было (0.42) | Стало (0.43) |
|---|---|---|
| Главный | Теория · Опыты · Уроки · Beta | Уроки · На практике · Справочник |
| Теория | 8 разделов, 186 карточек (с «О приложении») | «На практике»: 4 раздела, 101 карточка |
| Опыты | раздел: 23 темы, 123 опыта, свой прогресс | только в уроках: 96 опытов; прогресс — уроков |
| Ссылки с карточек | «Опыты N» → тема опытов | «Урок N» → урок, где этот опыт (76 ссылок) |
| Понятия | — | справочник: 82 понятия графа → карточка урока |

## Что в приложении теперь
- **Уроки** — без пометки Beta, первой плиткой.
- **На практике** (`coroutinesTheory`, `Theory.title`): Лучшие практики (26) · Устранение проблем с «Отладкой» (33) ·
  Миграция (25) · Каверзные вопросы (17, необязательный).
- **Справочник** (`docs/product/specs/reference.md`): «Понятия» (с фильтром; тап — урок на карточке понятия), «Опыты» (по
  урокам; тап — урок на шаге опыта), «Каверзные вопросы» (раздел «На практике»), «О приложении» (тексты обновлены
  под три раздела).
- lab-kit: `Theory.title`, `LabHomeScreen(before)`, `ExperimentCatalog.linkLabel`, `lessonLink`, `TheoryLinks`,
  `Route.CourseScreen`. Compose Lab не изменился.

## Убрано из приложения, лежит в коде
### Теория: 80 карточек убрано, 17 лежат в `coroutines/modules/theory/.../theory/unused/` (`unusedTheoryParts`)
Покрытие уроками — по поиску в текстах уроков; «частично» — есть рядом, но без своей карточки. Карточки, покрытые
уроками, удалены; в `unused` — выделенные жирным и «частично» из последней колонки.

| Раздел · тема | Карточки | Не покрыто уроками — оставлено в `unused` |
|---|---|---|
| Основы · Введение (4) | Отзывчивый интерфейс, I/O-Bound Work, CPU-Bound Work, Многопоточность сложна | — (уроки 1, 2, 25) |
| Основы · Потоки (8) | Process, Thread, Main Thread, Jank / ANR, Sync / Async и Blocking, Callback, Concurrency / Parallelism, Thread Pool | **Process**; Concurrency / Parallelism — частично (урок 2) |
| Основы · Проблемы потоков (5) | Race Condition, Lock / Critical Section, Deadlock, Starvation, Thread Safety | **Deadlock, Starvation** (задача 025); Lock — частично (урок 26), Thread Safety — частично (урок 25) |
| Корутины · Основы корутин (11) | Сила корутин, Coroutine, suspend function, launch vs async, Job, CoroutineScope, CoroutineContext, Dispatcher, withContext, Main-Safe Function, CoroutineStart | CoroutineStart — частично (UNDISPATCHED в уроке 23, LAZY нет) |
| Корутины · Отмена и ошибки (8) | Structured Concurrency, Cancellation, runInterruptible, CancellationException, withTimeout / withTimeoutOrNull, Exception Propagation, SupervisorJob / supervisorScope, CoroutineExceptionHandler | — (уроки 14–20) |
| Корутины · Под капотом (7) | Suspension Point, Continuation / State Machine, Почему корутина дешёвая, Как корутина возвращается в поток, Cooperative Scheduling, Как отмена проходит по дереву, Как ошибка идёт вверх | **Cooperative Scheduling** (`yield`) |
| Корутины · Минусы (4) | Корутины не дают потокобезопасности, suspend «заражает» код, Невидимые переключения потоков, Обрезанные stack traces | **suspend «заражает» код, невидимые переключения**; stack traces — частично («На практике → Отладка → Debug Mode») |
| Flow · Основы (8) | Сила Flow, Flow, Cold Flow, Intermediate / Terminal Operators, flowOn, Exception Transparency, retry / retryWhen, callbackFlow | Exception Transparency — частично (урок 34 и «try/catch вокруг emit») |
| Flow · Операторы (7) | Backpressure, Conflation, debounce, flatMapConcat / flatMapMerge, flatMapLatest, combine, zip | flatMapConcat / flatMapMerge — частично (упомянуты в уроке 33) |
| Flow · Горячие потоки (6) | Hot Flow, StateFlow, SharedFlow, stateIn / shareIn, Channel, Холодность Flow не видна | «Холодность не видна» — частично (урок 36) |
| Flow · Под капотом (4) | Flow — это одна функция, Flow последовательный, buffer и flowOn изнутри, Context Preservation | **Flow — одна функция, последовательный, buffer изнутри** (близко — «Каверзные: что делает map внутри») |
| Тестирование · Основы (5) | runTest, Virtual Time, StandardTestDispatcher / UnconfinedTestDispatcher, Один TestScheduler на тест, Dispatchers.setMain | — (уроки 45–46) |
| Тестирование · Flow (3) | Turbine, backgroundScope, Тест StateFlow | — (урок 47) |

### Опыты без урока: 27 — в `experimentTopics`, в приложении не видны
| Опыт | Предложение |
|---|---|
| `2/lazy-async` | урок 8, дополнительно (CoroutineStart.LAZY — из убранной карточки) |
| `2/start-undispatched` | урок 23, дополнительно |
| `3/custom-element` | урок 24, дополнительно (свой элемент контекста) |
| `3/with-context-temporary` | урок 11 (подмена диспетчера на время блока) |
| `4/shared-pool` | урок 12 (Default и IO делят пул) |
| `4/unconfined` | урок 23, дополнительно; ссылка «Каверзные: Unconfined» уже ведёт в 23 |
| `5/child-cancel` | урок 17 (отмена ребёнка вверх не идёт) |
| `5/global-scope` | урок 17 («как рвут дерево») |
| `5/job-states` | урок 7, дополнительно; ссылка «Каверзные: Состояния Job» ведёт в 7 |
| `5/supervisor-job` | урок 20 |
| `6/cancel-children` | удалить: повторяет `5/cancel-down` (урок 17) |
| `6/yield-shares-thread` | урок 21 или новый — Cooperative Scheduling |
| `7/supervisor-job-trap` | урок 20, дополнительно; ссылка «Job() в launch» обещает его |
| `8/fan-out` | урок 8 (awaitAll) |
| `8/first-wins` | урок 40 (select) или «На практике» |
| `8/one-error-cancels-all` | удалить: план назвал громоздким, суть — `2/async-error` (урок 8) |
| `9/nested-lock` | урок 26 или новый урок про deadlock (задача 025); ссылка «Повторный вход в Mutex» обещает его |
| `10/conflated`, `10/unlimited` | урок 38, дополнительно; ссылка «Каверзные: ёмкость Channel» обещает их |
| `12/conflate` | урок 31 |
| `13/flat-map-concat` | урок 33 |
| `14/on-completion` | урок 34; ссылка «Отладка Flow» обещает его |
| `14/transparency` | урок 34; ссылка «try/catch вокруг emit» обещает его |
| `18/cache-first` | урок 42 или 40 |
| `21/confirm-dialog` | урок 22 (колбэк диалога → suspend) |
| `21/deep-recursion`, `21/lazy-sequence` | урок 21, дополнительно, или удалить |

«Дополнительно» — механики пока нет: урок держит 5–7 шагов (`LessonPlanTest`); нужен либо шаг «ещё посмотреть» вне
счёта, либо опыт в справочнике без урока.

### Ссылки «На практике», которые обещают опыт без урока
Текст ссылки (`focus`) переписан не был — номер сменился на урок, где опыт этой темы: `debugging-flow` → 34
(onCompletion), `try-catch-around-emit` → 34 (transparency), `mutex-reentry` → 26 (nested-lock), `job-in-launch` → 20
(supervisor-job-trap), `job-lifecycle` → 7 (job-states), `dispatchers-unconfined` → 23 (unconfined), `channel-types` → 38
(conflated, unlimited), `explicit-parallelism` — вторая ссылка (fan-out / awaitAll) убрана.

### Раздел «Опыты» — удалён
Список тем и тема опытов целиком, `CoroutineLabApp.experimentProgress` (прогресс на телефоне остаётся, его никто не
читает). Экраны движка (`ExperimentTopicsScreen`, `ExperimentsScreen`) живы — их рисует урок. Старый стек со экраном
опытов открывает список опытов справочника.

## Проверка
- `./gradlew testDebugUnitTest` обоих курсов, `tools/check.sh` (detekt, Lint, сборка без предупреждений) — зелёные.
- Новые тесты: `ReferenceTest` (каждое понятие один раз, ведёт на карточку с ним; опыты — на свой шаг), `TheorySearchTest`
  обновлён, `TheoryContentTest.lastLesson = 47` (ссылки — номера уроков).
- Эмулятор (`Medium_Phone_API_37.0`, авиарежим): главный с тремя плитками, справочник, понятия с фильтром «job» →
  тап «Job» открыл урок 7 на карточке «Job»; опыты по урокам; «О приложении» листается; «На практике → Синхронизация →
  Mutex» — ссылка «Урок 26» открыла урок 26. Найдено и исправлено: заглавная буква у имён API («Async») и повтор
  подсказки («Дочерняя корутина · дочерняя корутина»).
- Не проверено: переход со старого сохранённого стека (экран опытов 0.42) — только по коду; телефон не трогал.

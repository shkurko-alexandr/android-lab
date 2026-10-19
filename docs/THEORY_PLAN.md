<!-- План развития раздела «Теория». Согласован с владельцем 2026-10-19. Статус шагов — в конце файла. -->

# План: раздел «Теория»

## Контекст
Сейчас в «Теории» 6 тем и около 90 карточек. Это в основном словарь: что такое Job, Flow, StateFlow. Best practices живут отдельным экраном-списком в старом формате.

Владелец хочет, чтобы теория давала комплексный разбор:
- понятия — просто и на примерах;
- как это устроено внутри — чтобы понимать, а не запоминать;
- как применять;
- типичные ошибки и минусы инструмента;
- тестирование и отладка;
- поиск, чтобы быстро вернуться к понятию.

Чего избегаем:
- перекоса в числе тем между частями;
- узких знаний в основном пути — они уходят в отдельную необязательную часть «Для любопытных».

## Структура: одна «Теория», 7 частей, 22 темы
На главном экране остаётся один пункт «Теория», а пункт «Best practices» убираем — практики переезжают в карточки. Экран тем группируется заголовками частей (`SectionHeader`).

| Часть | Темы | Что даёт |
|---|---|---|
| **1. Основы** | Введение · Многопоточность · Корутины · Отмена и ошибки · Flow | словарь: что это такое |
| **2. Под капотом** | Как устроены корутины · Как устроен Flow | механика, без которой ошибки непонятны (частый вопрос на собеседованиях) |
| **3. Лучшие практики** | Корутины · Flow · **Android** | как применять |
| **4. Подводные камни** | Минусы и цена · Ошибки: корутины · Ошибки: Flow · **Ошибки: Android** | топ ошибок «плохо → так лучше» |
| **5. Тестирование и отладка** | Тестирование (проверка кодом) · Отладка (проверка руками) | как убедиться, что работает, и найти, почему нет |
| **6. Миграция** | Стратегия · Мосты со старым кодом · По слоям · Ошибки миграции | как внедрять в большой существующий проект (senior) |
| **7. Для любопытных** | Корутины изнутри · Flow и каналы изнутри | необязательно: детали реализации и редкие инструменты |

**Android — отдельно везде, где он есть:**
- в «Лучших практиках» и «Подводных камнях» — своя тема;
- в смешанных темах (Тестирование, Отладка) Android-карточки идут последними, а `subtitle` начинается с «Android ·». Например, «Android · подмена главного диспетчера».

Так видно, что общее для Kotlin, а что — специфика платформы.

## Карточки по темам
Обозначения: (есть) — существующая карточка, (+) — новая, (→) — переезжает из другой темы. Заголовки существующих карточек не меняются, поэтому прогресс чтения сохраняется.

### 1. Основы
- **Введение** (есть, 8): без изменений.
- **Многопоточность** (есть, 17): без изменений.
- **Корутины** (15):
  - (есть) Coroutine, suspend function, Coroutine builder, Job, Deferred, CoroutineScope, CoroutineContext, Dispatcher, Main.immediate, withContext, Main-safety, Semaphore, Mutex, Channel;
  - (+) **launch vs async**: когда что, join и await (классика собеседований).
- **Отмена и ошибки** (10):
  - (есть) Structured concurrency, Cancellation, CancellationException, Exception propagation, SupervisorJob / supervisorScope, CoroutineExceptionHandler;
  - (+) **Cooperative cancellation** — `isActive` / `ensureActive()` / `yield()`: долгий цикл и не-suspend код сами отмену не заметят. Сейчас это одна строка в Cancellation, станет отдельной карточкой;
  - (+) **runInterruptible** — блокирующий вызов, который всё-таки отменяется;
  - (+) **NonCancellable** — suspend-очистка в finally;
  - (+) **withTimeout / withTimeoutOrNull**.
- **Flow** (17):
  - (есть) Flow … retry, Hot flow, StateFlow, SharedFlow, stateIn / shareIn, callbackFlow;
  - (+) **flatMapConcat / Merge / Latest** — три стратегии; карточка flatMapLatest расширится до этой, `id` сохраню;
  - (+) **Terminal operators**: collect, first, toList, launchIn.

  Сейчас на эти темы есть только ссылки на урок 13.

### 2. Под капотом (главное, без деталей реализации)
- **Как устроены корутины** (8):
  - (→) Suspension point, Continuation, CPS / State machine;
  - (+) Почему корутина дешёвая — автомат в куче против стека потока;
  - (+) Как корутина возвращается в свой поток — диспетчер ставит continuation в очередь;
  - (+) Cooperative scheduling — корутину никто не вытесняет, отсюда Starvation;
  - (+) Как отмена проходит по дереву — флаг сверху вниз, CancellationException в точке приостановки;
  - (+) Как ошибка идёт вверх — ребёнок → родитель → братья; почему supervisor её останавливает.
- **Как устроен Flow** (6):
  - (+) collect и emit — это просто вызовы функций, Flow — интерфейс из одного метода;
  - (+) Оператор — обёртка над исходным Flow;
  - (+) По умолчанию всё последовательно: emit ждёт коллектора;
  - (+) buffer и flowOn — это Channel и вторая корутина;
  - (+) Context preservation — почему нельзя emit из withContext; channelFlow;
  - (+) StateFlow: equality conflation — одинаковое значение не придёт.

### 3. Лучшие практики (из BestPracticesData + новое)
- **Корутины** (~12): нет GlobalScope; не передавать Job() в launch; suspend без «хвостов»; параллельно — явно через async/awaitAll; ограничение параллелизма (Semaphore, limitedParallelism); main-safe функции; диспетчеры через конструктор; блокирующее — только на IO; delay, а не sleep; callback → suspendCancellableCoroutine (+); retry с backoff и таймаутом (+); single-flight — один запрос на всех (+).
- **Flow** (~7): наружу read-only; flowOn вместо withContext; flatMapLatest / collectLatest для «отменить предыдущее»; один горячий Flow в свойстве; поиск с debounce + distinctUntilChanged (+); прогресс операции через Flow (+); combine для UI-состояния из нескольких источников (+).
- **Android** (~11):
  - (→) 7 карточек из старой темы Android: viewModelScope, lifecycleScope, Configuration change, Lifecycle-aware collection, UI state / UDF, One-off events, WorkManager / CoroutineWorker;
  - stateIn(WhileSubscribed(5000)); ViewModel запускает, данные отдают suspend и Flow;
  - (+) **StateFlow vs LiveData** (собеседования);
  - (+) Room, Retrofit и DataStore уже main-safe — withContext вокруг них не нужен;
  - applicationScope для работы дольше экрана.

### 4. Подводные камни
- **Минусы и цена** (6): suspend «заражает» API; обрезанные stack traces; отмена только кооперативная; переключения потоков не видны в коде; холодность Flow неочевидна; корутины не делают код потокобезопасным.
- **Ошибки: корутины** (12):
  - проглоченный CancellationException (`catch (e: Exception)`, `runCatching`);
  - try/catch вокруг launch не ловит ошибку;
  - try вокруг await не спасает родителя;
  - `Job()` или `SupervisorJob()` в launch;
  - SupervisorJob не в том месте;
  - блокирующий вызов в корутине;
  - **цикл и CPU-работа без ensureActive — отмена «не работает»**;
  - suspend-вызов в finally без NonCancellable;
  - suspend внутри synchronized;
  - Mutex не реентерабельный → deadlock;
  - `CoroutineScope(...)` без отмены — утечка;
  - гонка: корутины на Default меняют общий список.
- **Ошибки: Flow** (7): после collect у StateFlow код не выполнится никогда; StateFlow не замечает мутированный объект; stateIn в функции — новый поток на каждый вызов; холодный Flow собран дважды → два запроса; withContext внутри `flow {}`; catch стоит не там; emit после ошибки коллектора.
- **Ошибки: Android** (7): collect в lifecycleScope без repeatOnLifecycle; события через StateFlow повторяются после поворота, через SharedFlow теряются; работа, которая должна пережить экран, запущена в viewModelScope; runBlocking на main → ANR; ссылка на Activity или View в долгой корутине — утечка; collect в onResume — подписчики копятся; Dispatchers.Main в unit-тесте падает без setMain.

### 5. Тестирование и отладка
- **Тестирование** (7):
  - (есть) runTest, Virtual time, Standard/Unconfined TestDispatcher, Dispatcher injection, Turbine;
  - (+) Один TestScheduler на тест;
  - (есть) Dispatchers.setMain с subtitle «Android · …» — последней.
- **Отладка** (8):
  - Debug mode (`-Dkotlinx.coroutines.debug`, имя корутины в имени потока);
  - CoroutineName;
  - Stacktrace recovery — почему стек обрезан и как его читать;
  - логирование потока и Job в своих логах;
  - отладка Flow через onStart/onEach/onCompletion;
  - DebugProbes — дамп зависших корутин;
  - Android · Coroutines в отладчике Android Studio;
  - Android · StrictMode — ловить блокировки main.

### 6. Миграция (существующие проекты)
Какие старые решения встречаются:
- RxJava 2/3: Single, Completable, Maybe, Observable, Flowable, Subjects, Schedulers;
- LiveData, включая SingleLiveEvent;
- колбэки и Listener'ы из SDK;
- AsyncTask и Loaders (deprecated);
- Executor и Handler/Looper;
- Future: Guava ListenableFuture, CompletableFuture;
- EventBus/Otto.

Главная сложность: suspend нельзя «просто вызвать» из старого кода, а у Rx другая семантика (Disposable, onError, отсутствие null, Schedulers). Поэтому мигрируют не переписыванием, а **по шагам через мосты на границах**.

- **Стратегия** (6):
  - Почему нельзя переписать разом — suspend «заражает» вызывающих, большой риск;
  - Снизу вверх: data → domain → UI; на каждой границе мост, остальной код не меняется;
  - Вертикальный срез: мигрируем одну фичу целиком, а не слой во всём приложении сразу;
  - Новый код — сразу на корутинах, старый — когда его трогаешь;
  - Сначала тесты на поведение, потом миграция;
  - Когда остановиться: стабильный Rx-код без изменений можно оставить.
- **Мосты со старым кодом** (8):
  - Rx ↔ suspend: `Single.await()`, `rxSingle {}` (kotlinx-coroutines-rx2/rx3);
  - Observable/Flowable ↔ Flow: `asFlow()`, `asObservable()`, `asFlowable()`;
  - LiveData ↔ Flow: `asLiveData()`, `asFlow()`, `liveData {}`;
  - Колбэки → suspend / Flow — ссылка на suspendCancellableCoroutine и callbackFlow;
  - Future → suspend: `ListenableFuture.await()`, `CompletableFuture.await()`, `future {}`;
  - Вызов suspend из Java: обёртка `future {}` или колбэк, потому что suspend из Java не вызвать;
  - Executor → `asCoroutineDispatcher()`; Handler.postDelayed → delay;
  - Отмена через мост: dispose ↔ cancel работает в обе стороны — проверить.
- **По слоям** (9):
  - Data: Retrofit (Call/RxAdapter → suspend), Room (Rx/LiveData → suspend и Flow), SharedPreferences → DataStore, SDK-колбэки;
  - Domain: Single/Completable/Maybe → suspend, Observable/Flowable → Flow;
  - Domain: таблица Rx → Flow: subscribeOn/observeOn → flowOn, flatMap → flatMapMerge, concatMap → flatMapConcat, switchMap → flatMapLatest, BehaviorSubject → MutableStateFlow, PublishSubject → MutableSharedFlow;
  - Schedulers → Dispatchers: io/computation/mainThread → IO/Default/Main;
  - UI: LiveData → StateFlow, observe → repeatOnLifecycle / collectAsStateWithLifecycle;
  - UI: SingleLiveEvent → состояние или Channel;
  - UI: CompositeDisposable → viewModelScope.
- **Ошибки миграции** (6, «плохо → так лучше»):
  - `blockingGet()` / runBlocking на стыке → фриз и deadlock;
  - двойное переключение потоков (subscribeOn + withContext);
  - мост теряет отмену — запрос живёт после закрытия экрана;
  - разная семантика null и ошибок: Maybe и nullable, onError и исключение, Completable и Unit;
  - Subject → Flow: перепутана «горячесть», значения теряются или повторяются;
  - тесты: RxJavaPlugins/TrampolineScheduler рядом с runTest — время не синхронизировано.

### 7. Для любопытных (необязательная часть)
- **Корутины изнутри** (7): COROUTINE_SUSPENDED; ContinuationInterceptor и DispatchedContinuation; Default и IO — один пул, work stealing, лимит 64; Job lifecycle — 6 состояний; Dispatchers.Unconfined; CoroutineStart (LAZY, ATOMIC, UNDISPATCHED); ThreadLocal и asContextElement.
- **Flow и каналы изнутри** (6): (→) select; типы Channel (rendezvous, buffered, conflated, unlimited); produce; буфер SharedFlow (replay, extraBufferCapacity, onBufferOverflow); как take и first прерывают источник; callbackFlow изнутри — channel + awaitClose.

### Что намеренно не берём
Не нужны прикладному разработчику и перегрузят обучение:
- actor (устаревает);
- internals Kotlin/Native и JS;
- newSingleThreadContext;
- кастомные CoroutineContext.Element;
- `startCoroutine`, `createCoroutine` и intrinsics вне COROUTINE_SUSPENDED;
- реализация Mutex и Semaphore;
- `launchWhenStarted` (deprecated) — упомянем одной строкой в карточке про repeatOnLifecycle.

### Чек-лист частых вопросов на собеседованиях — где ответ
- launch vs async — Основы.
- Как корутины работают под капотом (CPS) — Под капотом.
- Чем корутина легче потока — Под капотом.
- Structured concurrency, Job vs SupervisorJob — Основы.
- Как отменить корутину и почему она не отменяется — Отмена и ошибки, Ошибки.
- CancellationException нельзя глотать — Ошибки.
- Dispatchers: в чём разница, где блокирующий код — Основы.
- withContext vs launch — Основы.
- Cold vs Hot, StateFlow vs SharedFlow vs LiveData — Основы, Android.
- flatMapLatest / Concat / Merge, combine vs zip — Основы.
- flowOn, обработка ошибок в Flow — Основы, Под капотом.
- repeatOnLifecycle, viewModelScope, stateIn(WhileSubscribed) — Android.
- Тестирование: runTest, virtual time — Тестирование.

## Изменения в коде
- `theory/TheoryModel.kt`:
  - `TheoryPart(title, subtitle, topics, optional: Boolean = false)`;
  - `theoryParts`; плоский `theoryTopics = theoryParts.flatMap { it.topics }` для прогресса и тестов;
  - в `TheoryCard` — необязательные `bad: String?` и `good: String?`.
- `theory/CardsScreen.kt`: `bad` и `good` рендерятся через `CodeBlock` с подписью «Плохо» / «Так лучше» на `LabTheme.colors.badContainer` / `successContainer` (цвета уже есть в `core-design-system/theme/Color.kt`).
- `theory/TopicsScreen.kt`:
  - заголовки частей через `SectionHeader` (`designsystem/component/Common.kt`);
  - у «Для любопытных» пометка «необязательно».
- `theory/content/` — по папке на часть: `basics/`, `deep/`, `practices/`, `pitfalls/`, `testing/`, `migration/`, `curious/`.
- Удаляются `reference/BestPracticesData.kt`, `ReferenceScreens.kt`, маршрут `practices` в `MainActivity.kt` и пункт на `HomeScreen.kt`.
- `TheoryContentTest`:
  - учесть `bad` и `good` в оценке высоты;
  - у каждого блока ≤ 5 строк и ≤ 43 символов;
  - у карточки с `bad` обязательно есть `good`;
  - ссылки `lesson(N)` — только на уроки из ROADMAP.

## Шаги — каждый отдельный коммит после ревью
0. Зафиксировать договорённости, чтобы не потерялись:
   - `CLAUDE.md`, раздел «Теория»: 7 частей, Android отдельно, `bad`/`good`, «Для любопытных» для узкого, ничего лишнего;
   - `docs/THEORY_PLAN.md` — этот план целиком: карточки по темам, чек-лист собеседований, поиск;
   - память проекта — статус работы над теорией.
1. Модель: части, `bad`/`good`, рендер, тест.
2. Перетасовка существующих карточек по частям и темам, без нового текста.
3. Основы: новые карточки (launch vs async, Cooperative cancellation, runInterruptible, NonCancellable, таймауты, flatMap*, terminal operators).
4. Под капотом.
5. Лучшие практики (миграция Best practices, удаление старого экрана).
6. Подводные камни (4 темы).
7. Тестирование и отладка.
8. Миграция (4 темы).
9. Для любопытных.
10. README, ROADMAP, CLAUDE.md (раздел «Теория» — про части, `bad`/`good`, пометку «Android ·»).
11. **Поиск по карточкам.**

Перед коммитом каждого шага с контентом — скриншоты на эмуляторе, чтобы владелец прочитал карточки.

## Поиск по карточкам (шаг 11)
Сценарий: вернуться и быстро вспомнить понятие («CoroutineContext», «отмена»).

**UX по Material 3:**
- **Вход.** Иконка 🔍 (`Icons.Default.Search`) в top app bar экрана тем — стандартное место поиска в M3.
- **Экран поиска.** Компонент M3 `SearchBar` в раскрытом, полноэкранном виде (на телефоне это search view):
  - поле ввода сразу в фокусе, открыта клавиатура;
  - слева «назад», справа ✕ — очистить;
  - placeholder: «Понятие, ошибка, оператор…».
- **Выдача** сгруппирована по частям: subheader и пункты под ним (так M3 советует для списков с контекстом).
  - Subheader — название части.
  - Пункт — `ListItem`:
    - overline: тема;
    - headline: заголовок карточки, совпадение выделено жирным;
    - supporting: subtitle.
  - Один термин встречается в нескольких частях: CoroutineContext в «Основах», «Под капотом», «Подводных камнях». Группировка сразу показывает, где определение, а где — ошибка.
- **Пустые состояния:** пустой запрос → подсказка «Ищи по названию понятия или по тексту карточки»; нет результатов → «Ничего не найдено».
- **Переход.** Тап открывает тему сразу на этой карточке. «Назад» возвращает в поиск с тем же запросом: состояние в `rememberSaveable`.

**Логика** — чистый Kotlin, `theory/TheorySearch.kt`, с юнит-тестами:
- `search(query): List<SearchHit>`, где `SearchHit(part, topic, card, cardIndex, rank)`;
- без учёта регистра, `ё` = `е`, пробелы по краям обрезаются, ищем от 2 символов;
- ранжирование внутри части:
  1. заголовок начинается с запроса;
  2. заголовок содержит запрос;
  3. запрос в subtitle;
  4. запрос в тексте, аналогии или коде.

  Части идут в обычном порядке.

**Изменения:**
- `TopicsScreen.kt` — иконка поиска;
- новый `theory/SearchScreen.kt`;
- `CardsScreen` получает `initialCard: Int`;
- маршруты `theory/search` и `theory/{topic}/{card}` в `MainActivity.kt`;
- `TheorySearchTest`: «context» находит CoroutineContext первым в «Основах»; ё/е и регистр; один символ → пусто.

## Проверка
- `./gradlew spotlessCheck testDebugUnitTest :app:assembleDebug`.
- `TheoryContentTest`: высота, ширина кода, уникальность заголовков, аналогии, пары `bad`/`good`.
- Эмулятор:
  - экран тем с семью частями;
  - карточка «плохо → так лучше»;
  - прогресс старых карточек сохранился;
  - ссылки на уроки работают;
  - поиск «context»: группы по частям, тап открывает нужную карточку, «назад» сохраняет запрос.

## Статус
2026-10-20, по отзывам 0.11.2: 8 разделов — Основы, Под капотом, Лучшие практики, Подводные камни, Тестирование
(«Основы тестов», «Flow в тестах»), Решение проблем (новый: Синхронизация, Лимиты и очереди, Отладка), Миграция,
Для любознательных (бывший «Для любопытных»); названия тем укорочены.

По ходу добавлен экран «Разделы» (Теория → разделы → темы → карточки), карточки Android и тестирования
распределены по разделам, тема «Отмена и ошибки» в Основах — 10 карточек.

- [x] 0. Договорённости (этот файл, CLAUDE.md, память)
- [x] 1. Модель: части, bad/good
- [x] 2. Перетасовка
- [x] 3. Основы: новые карточки
- [x] 4. Под капотом
- [x] 5. Лучшие практики
- [x] 6. Подводные камни
- [x] 7. Тестирование и отладка
- [x] 8. Миграция
- [x] 9. Для любопытных
- [x] 10. README, ROADMAP, CLAUDE.md
- [x] 11. Поиск

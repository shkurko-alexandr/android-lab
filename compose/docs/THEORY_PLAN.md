<!-- План раздела «Теория» Compose Lab. Согласован с владельцем 2026-10-21. Статус шагов — в конце файла. -->

# План: теория Compose Lab

## Принципы
Те же, что в Coroutines Lab (`../../coroutines/docs/THEORY_PLAN.md`):
- **практический фокус**: каждая карточка помогает писать, читать или чинить UI на Compose;
- **простой, но точный язык**: читатель может быть junior;
- «Под капотом» — внутри предметных разделов: механика, без которой не понять рекомпозиции и ошибки;
- одна ошибка — в одном месте; узкое и «для собеседования» — в «Каверзных вопросах»;
- **только своё для Compose** (по отзывам 0.1.0): знакомое по View и понятное из названия не разжёвываем.
  Карточка-понятие + главные параметры одной строкой, а не карточка на каждый параметр.
- **от ситуации к термину** (по отзывам 0.2.3): сначала случай из приложения (поиск, лента, форма), потом термин.

Объём — 145 карточек.

## Структура: 11 разделов
| # | Раздел (`id`) | Темы (`id`) |
|---|---|---|
| 1 | **Основы** (`basics`) | Введение (`about`) · Декларативный UI (`declarative`) · Composable (`composable`) |
| 2 | **Компоновка** (`layout`) | Modifier (`modifier`) · Layouts (`layouts`) · Списки (`lists`) · Под капотом (`layout-inside`) |
| 3 | **Состояние** (`state`) | Основы State (`state-basics`) · Hoisting (`hoisting`) · Под капотом (`state-inside`) |
| 4 | **Побочные эффекты** (`effects`) | Effect API (`effect-api`) · Корутины и Flow (`effect-coroutines`) · Жизненный цикл (`composable-lifecycle`) |
| 5 | **Оформление** (`styling`) | Тема (`theme`) · CompositionLocal (`composition-local`) · Анимации (`animation`) · Жесты и Canvas (`gestures-canvas`) |
| 6 | **Экран и навигация** (`screen`) | Экран (`screen-structure`) · Навигация (`navigation`) |
| 7 | **Лучшие практики** (`practices`) | Состояние (`state-practices`) · Performance (`performance`) · API компонентов (`component-api`) · Android (`android`) |
| 8 | **Устранение проблем** (`problems`) | Ошибки: State (`state-mistakes`) · Ошибки: эффекты (`effect-mistakes`) · Ошибки: списки (`list-mistakes`) · Ошибки: Android (`android-mistakes`) · Отладка (`debugging`) |
| 9 | **Тестирование** (`testing`) | Основы тестов (`testing-basics`) · Подходы (`testing-approaches`) |
| 10 | **Миграция** (`migration`) | Стратегия (`strategy`) · Interop (`interop`) |
| 11 | **Каверзные вопросы** (`tricky`, необязательный) | Recomposition (`tricky-recomposition`) · State (`tricky-state`) · Android (`tricky-android`) |

Папка `content/<id раздела>/`, файл темы — `*Topic.kt`.

**Где что живёт:**
- понятие и как применять — разделы 1–6;
- рецепт «как делать» — «Лучшие практики»; ошибка «плохо → так лучше» — «Устранение проблем»;
- узкое и «для собеседования» — «Каверзные вопросы».

**Android в Compose-курсе** — стык с платформой: lifecycle, смена конфигурации, process death, insets,
ViewModel, ресурсы, accessibility. Своя тема — в разделах 7, 8 и 11.

## Карточки (код — заголовок)
**1. Основы**
- Введение: `compose-lab` Compose Lab · `how-to-read-cards` Как читать карточки.
- Декларативный UI: `imperative-vs-declarative` Imperative vs Declarative · `ui-as-function-of-state` UI = f(state) ·
  `unidirectional-data-flow` Unidirectional Data Flow · `compose-vs-views` Чем Compose удобнее View.
- Composable: `composable-function` @Composable · `composable-naming` Правила имён · `composition-tree` Дерево UI ·
  `recomposition` Recomposition · `content-lambda` Вложенный контент · `may-run-often` Вызывается часто · `no-side-effects` Без побочных эффектов ·
  `preview` @Preview.

**2. Компоновка**
- Modifier (идёт первым: встречается в коде раньше контейнеров): `modifier-chain` Цепочка Modifier
  (с главными звеньями) · `modifier-order` Порядок важен (и «нет margin») · `conditional-modifier` Условный Modifier.
- Layouts: `column-row-box` Column, Row, Box (с Arrangement, Alignment и weight) · `scaffold` Scaffold.
- Списки: `lazy-column` LazyColumn (сетка и Pager — строкой) · `item-key` key · `content-type` contentType ·
  `lazy-list-state` LazyListState.
- Под капотом: `three-phases` Composition, Layout, Drawing · `constraints` Constraints · `single-measure` Один замер ·
  `custom-layout` Свой Layout · `intrinsics` Intrinsic Measurements · `subcompose-layout` SubcomposeLayout.

**3. Состояние**
- Основы State: `mutable-state` MutableState · `remember` remember · `remember-saveable` rememberSaveable ·
  `remember-key` remember(key) · `state-collections` mutableStateListOf · `derived-state` derivedStateOf.
- Hoisting: `state-hoisting` State Hoisting · `stateless-vs-stateful` Stateless и Stateful ·
  `state-holder-class` State Holder · `where-state-lives` Где хранить состояние ·
  `single-source-of-truth` Single Source of Truth.
- Под капотом: `snapshot-system` Snapshot · `read-tracking` Отслеживание чтений · `recompose-scope` Recompose Scope ·
  `skipping` Skipping · `stability` Stability · `strong-skipping` Strong Skipping · `slot-table` Slot Table.

**4. Побочные эффекты**
- Effect API: `side-effect` Side Effect · `launched-effect` LaunchedEffect · `effect-keys` Ключи эффекта ·
  `disposable-effect` DisposableEffect · `side-effect-api` SideEffect · `remember-updated-state` rememberUpdatedState.
- Корутины и Flow: `remember-coroutine-scope` rememberCoroutineScope ·
  `collect-as-state-with-lifecycle` collectAsStateWithLifecycle · `produce-state` produceState · `snapshot-flow` snapshotFlow.
- Жизненный цикл: `enter-recompose-leave` Вход, рекомпозиция, выход · `effects-after-apply` Когда запускаются эффекты ·
  `lifecycle-event-effect` LifecycleEventEffect (Android).

**5. Оформление**
- Тема: `material-theme` MaterialTheme (роли цветов и шрифтов) ·
  `dark-dynamic-color` Тёмная тема и Dynamic Color · `custom-tokens` Свои токены.
- CompositionLocal: `composition-local` CompositionLocal · `provide-local` CompositionLocalProvider ·
  `static-vs-dynamic-local` static или обычный.
- Анимации: `animate-as-state` animate*AsState · `animated-visibility` AnimatedVisibility ·
  `animated-content` AnimatedContent · `update-transition` updateTransition · `animatable` Animatable ·
  `animation-spec` spring и tween.
- Жесты и Canvas: `pointer-input` pointerInput · `draggable` draggable · `canvas` Canvas · `draw-behind` drawBehind.

**6. Экран и навигация**
- Экран: `route-and-screen` Route и Screen · `ui-state` UiState · `ui-events` События — лямбдами ·
  `one-off-events` Одноразовые события · `screen-preview` Preview экрана.
- Навигация (Navigation 3 — стабильна и рекомендуется для нового кода): `back-stack` Back Stack ·
  `nav-display` NavDisplay · `nav-keys` Ключи экранов · `nav-viewmodel-scope` ViewModel экрана ·
  `navigation-compose` Navigation Compose (прежний API).

**7. Лучшие практики**
- Состояние: `hoist-to-common-parent` Поднимай до общего родителя · `immutable-state` Неизменяемое состояние ·
  `expose-read-only-state` Наружу — только чтение.
- Performance: `lambda-modifiers` Лямбда-модификаторы · `derived-only-when-rarer` derivedStateOf — не всегда ·
  `stable-params` Стабильные параметры · `light-list-items` Лёгкие элементы списка · `baseline-profiles` Baseline Profiles.
  (Убраны дубли: лямбды вместо ViewModel — в «События — лямбдами», тяжёлое в remember — в `remember(key)`,
  derivedStateOf для частых изменений — в «Состоянии», замеры в release — в «Отладке».)
- API компонентов: `modifier-parameter` Параметр modifier · `slot-api` Slot API · `defaults-object` Объект Defaults.
- Android: `edge-to-edge` Edge-to-edge и insets · `config-changes` Смена конфигурации ·
  `accessibility-semantics` Accessibility.

**8. Устранение проблем** (пары «Плохо» / «Так лучше»)
- Ошибки: State: `state-without-remember` · `mutable-list-not-observed` · `backwards-write` · `stale-remember`.
- Ошибки: эффекты: `work-in-composition` · `launched-effect-stale-key` · `own-scope-in-composable` · `effect-restart-loop`.
- Ошибки: списки: `index-as-key` · `nested-scroll-same-direction` · `column-for-long-list`.
- Ошибки: Android: `collect-without-lifecycle` · `lost-on-process-death` · `context-leak` · `viewmodel-in-child`.
- Отладка: `layout-inspector-counts` Счётчики рекомпозиций · `compiler-reports` Compiler Reports ·
  `composition-tracing` Composition Tracing · `debug-build-slow` Debug медленнее.

**9. Тестирование**
- Основы тестов: `compose-test-rule` createComposeRule · `find-act-assert` Найти, сделать, проверить ·
  `test-tag` testTag · `semantics-tree` Semantics Tree · `test-synchronization` Синхронизация и mainClock.
- Подходы: `test-state-holder` Логика без UI · `screenshot-tests` Скриншот-тесты · `robolectric` Robolectric.

**10. Миграция**
- Стратегия: `new-screens-first` Сначала новые экраны · `leaf-components-first` Снизу вверх ·
  `one-theme-source` Одна тема · `mixed-navigation` Навигация в смешанном приложении.
- Interop: `compose-view` ComposeView · `view-composition-strategy` ViewCompositionStrategy ·
  `android-view` AndroidView · `interop-state` Состояние на стыке.

**11. Каверзные вопросы** (поле `question`, ответ свёрнут)
- Recomposition: `composition-order` · `skipped-lambda` · `inline-column-scope` · `remember-in-if`.
- State: `state-from-background` · `derived-vs-remember-key` · `equals-and-skipping`.
- Android: `saveable-size-limit` · `recreate-vs-recomposition` · `dialog-own-window`.

## Статус
- [x] 1. План и каркас: раздел «Введение» → «Основы» (`basics`)
- [x] 2. Основы
- [x] 3. Компоновка
- [x] 4. Состояние
- [x] 5. Побочные эффекты
- [x] 6. Оформление
- [x] 7. Экран и навигация
- [x] 8. Лучшие практики
- [x] 9. Устранение проблем
- [x] 10. Тестирование и Миграция
- [x] 11. Каверзные вопросы
- [x] 12. Проход на практичность и простоту

По отзывам 0.1.0 (2026-10-22): Recomposition переехала в «Composable», Modifier — первая тема «Компоновки»;
убрано знакомое по View: Arrangement, weight, Адаптивная вёрстка, Размеры, padding без margin, clickable,
LazyVerticalGrid, HorizontalPager, ColorScheme, Typography, Зона нажатия, stringResource, Мелкие функции;
«Поиск узлов» и «Действия и проверки» слиты.

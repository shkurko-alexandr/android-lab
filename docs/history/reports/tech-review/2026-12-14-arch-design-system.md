# Arch-ревью `lab-kit/design-system` 2026-12-14 (CRL 0.50.1 / CPL 0.9.0)

> Шаг 2 задачи `labkit-052`, четвёртый модуль после `shell`, `theory`, `core-engine`. Снимок до правок; код не менялся.
> Статика — `measure/static.sh coroutines :lab-kit:design-system`; использование символов — `grep` по всем сборкам.

## Общее впечатление
Модуль ровный: 30 файлов кода, самый большой 160 строк (`Color.kt` — данные), detekt — 0 находок, функций с CC > 15
и длиннее 120 строк нет. Чистой логики немного и она под тестами (`pageMove`, `TopicExits`, `MenuProgress`, `plural`,
палитры). Слабые места не в сложности, а в границах: модуль, который должен быть «внешним видом», держит имена курсов,
цвета одного курса и мёртвый код, а пакет `component` (24 файла) свалил в одну кучу рисование, жесты, подсветку кода
и модели прогресса.

## Находки
| # | Что | Где | Чем мешает | Польза / цена |
|---|---|---|---|---|
| 1 | **lab-kit знает о курсах.** В `LabColors` поля `composeBadge`, `coroutinesBadge` (+ `on…`, ×2 палитры). Ещё цвета одного курса: `running`, `failed`, `threadPalette`, `secondAction` — читают только CRL `core-engine` (`TimelineView`, `LaneMarks`, `LogConsole`, `MainThreadHeartbeat`, `ExperimentBottomBar`) и по одному разу плашки — `MainActivity` CPL и `HomeScreen` CRL | `Color.kt:70-160`, `Theme.kt:56` (KDoc «цвет статуса корутины») | нарушает направление «lab-kit не знает о курсах» (CLAUDE.md); новый курс — правка в общем модуле; `HomeTitle` уже принимает цвета параметрами, так что общего знания не нужно | высокая / M |
| 2 | **Мёртвый код.** `Breadcrumbs` — нет вызовов во всём репозитории (кроме ссылки в KDoc `LabScaffold`); `LabColors.suspended` и `blocked` — 0 чтений, по 2 значения в палитрах; `LabAppTheme(dynamicColor)` — единственный вызов (`LabShell.kt:57`) его не задаёт, ветка `dynamic…ColorScheme` и `Build` не выполняются | `Breadcrumbs.kt:19-47`, `Color.kt:59-63,99-103`, `Theme.kt:24-45` | `unused.py` их не видит: `Breadcrumbs` упомянут в KDoc, поля — в конструкторе. Читатель думает, что это работает | средняя / S |
| 3 | **`component` — свалка из 24 файлов, логика и рисование в одних файлах.** `PageSteps.kt`: `StepsBar` + `PageMove`/`isForwardTap`/`pageMove`; `PageBars.kt`: `NextKind` + кнопки; `Common.kt`: `SectionHeader`, `NumberBadge`, `CodeTone`, `CodeBlock` (код-блок живёт в «общем»); подсветка кода, отступ и inline-код разбросаны по трём файлам. Чистая логика (без `androidx.compose.ui/foundation/material3`) не отделена и ничем не охраняется | `component/*` | искать нечего: жесты листалки, прогресс, код — в одном пакете; решение о состоянии шага (`StepsBar`: «текущий», «пройден», «начат», «серый») спрятано в `Box(...background(when…))` без теста | средняя / M |
| 4 | Публичное, что нужно только модулю: `Token`, `TokenKind`, `tokenizeKotlin` (читает только тест), `NightPaletteItems` (зовут `NightThemeButton` и `OverflowMenu`) | `KotlinHighlighter.kt:17-19,39`, `NightThemeButton.kt:~115` | непонятно, что — API для курсов | низкая / S |
| 5 | Отступы числами при наличии `Spacing`: `padding(horizontal = 4.dp, vertical = 2.dp)`, `padding(horizontal = 2.dp)`, `padding(start = 8.dp)`, `spacedBy(3.dp)` (в `Breadcrumbs` — мёртвом — и `PathLine`, `ProgressTitle`, `StepsBar`). CLAUDE.md: «отступы — только из темы» | `Breadcrumbs.kt:47,80,97`, `PageSteps.kt:59` | правило из CLAUDE.md держится на глаз | низкая / S |
| 6 | `MenuProgress.of` — шаблонная строка с переносом внутри `${…}` (след форматера), читается плохо; `KotlinHighlighter.nextNonSpace` через `drop(from)` копирует хвост строки на каждое слово (O(n²) на коде карточки; на коротких примерах не заметно) | `MenuProgress.kt:13-19`, `KotlinHighlighter.kt:57` | мелочи читаемости | низкая / S |
| 7 | Покрытие: `component` 9 % (66 из 713 строк), `theme` 38 %, `text` 100 %. Низкое покрытие рисования нормально, но решения без тестов: видимость «⋮» в `OverflowMenu` (`hasNight || resetLabel != null`), правило цвета шага в `StepsBar` | `OverflowMenu.kt`, `PageSteps.kt:53-72` | см. находку 3 | средняя / S |

## Что проверил и не включил
- `NightPalette` + `Tones`/`Neutrals`/`nightScheme` — таблица данных и одна функция сборки вместо четырёх копий по 30 строк; ровно то, что просит ось «в таблицу». `Color.kt` длинный, но это данные.
- `LabIcons` — 24 значка, у каждого есть вызов (в т. ч. по одному); «своя иконка вместо `material-icons`» — осознанный выбор, записан в KDoc.
- `PageBarRow`, `NextPageButton`, `PreviousPageButton`, `pagePadding`, `pageSpacing`, `FINISH_FLASH_MS`: зовут другие модули — публичные по делу.
- `LabScaffold` — две перегрузки и три ветки по режимам; CC ниже порога, `OverlineTopBar` нарочно своя (причина в KDoc).
- `plural` — одна копия в репозитории (прошлый обзор считал 1).
- Зависимости: только Compose/Material3, о других модулях lab-kit не знает; `api` на Compose — осознанно (комментарий в `build.gradle.kts`).
- Отдельный Gradle-модуль оправдан: его берут `shell`, `theory`, `feedback`, `core-engine` и `lessons`.

## План (каждый шаг — отдельный коммит, без смены поведения)
1. **Мёртвое.** Удалить `Breadcrumbs`, `suspended`, `blocked`, параметр `dynamicColor` с веткой; поправить KDoc в `LabScaffold` и `Theme.kt`.
   Метрика: мёртвых символов 4 → 0, строк в модуле 2314 → ≈2240. Проверка: `:lab-kit:design-system:testDebugUnitTest`, компиляция обоих курсов.
2. **Цвета курсов — в курсы.** Плашки названий — пары light/dark в `app` каждого курса (выбор по `isSystemInDarkTheme()`);
   `running`, `failed`, `threadPalette`, `secondAction` — `EngineColors` в `core-engine` (свой `CompositionLocal`, как `LabColors`).
   Значения те же. Метрика: упоминаний имён курсов в `design-system` 4 → 0; полей `LabColors` 17 → 6. Проверка: скриншоты
   эмулятора до/после — главный экран обоих курсов и опыт с таймлайном (режим «цвет по потокам», упавшая корутина, кнопка
   второго шага), светлая и тёмная темы; все пиксели совпадают.
3. **Пакеты вместо свалки.** `component` → `paging` (листалка: `PageBars`, `PageSteps`, `EdgeSwipe`, `PageNumber`,
   `TapHaptic`, `TopicExits`), `code` (`CodeBlock`, подсветка, `compactIndent`, inline-код), `menu` (`MenuCard`,
   `MenuProgress`, `OverflowMenu`, `ScreenMenu`, `NightThemeButton`, `HomeButton`, `ResetProgressDialog`), в `component`
   остаётся каркас и мелочь. `Common.kt` разобрать по файлам. Чистая логика — в файлы без Compose
   (`PageMove.kt`, `NextKind.kt`, `StepState`), тест-страж: файлы пакетов `model` и `text` не импортируют
   `androidx.compose.ui|foundation|material3`. Метрика: файлов в `component` 24 → ≤ 8; импортов Compose в чистой логике → 0
   под стражем (сейчас охраны нет). Проверка: компиляция обоих курсов, тесты `lab-kit`.
4. **Состояние шага — функцией.** `StepsBar` берёт цвет сегмента из `stepState(i, current, done, isDone, isStarted)` (enum) —
   тест на четыре состояния и режим «> 20 шагов»; правило видимости `OverflowMenu` — функцией `hasMenu(...)` с тестом.
   Метрика: решений в Composable без теста 2 → 0; покрытие `model` ≥ 80 %. Проверка: `:lab-kit:design-system:testDebugUnitTest`,
   скриншоты полосы шагов (теория и урок) до/после.
5. **Видимость.** `Token`, `TokenKind`, `tokenizeKotlin`, `NightPaletteItems` — `internal`. Метрика: лишнего публичного 4 → 0.
6. **Мелочи.** Отступы `PathLine`/`ProgressTitle`/`StepsBar` — через `Spacing`; `MenuProgress.of` — без переноса внутри
   шаблона; `nextNonSpace` без `drop`. Метрика: числовых отступов 4 → 0 (кроме размеров значков). Проверка: тесты `KotlinHighlighterTest`, `MenuProgressTest`.
7. В конце — `testDebugUnitTest` обоих курсов, `tools/check.sh`, `measure/static.sh` «стало», скриншоты шагов 2 и 4,
   запись «стало» в этот файл и в `labkit-052`.

Крупного, что не влезло в 2 часа, нет — новых задач в `docs/backlog/` не заводил.

## Метрики «было»
| Метрика | Было | Цель |
|---|---|---|
| detekt находок / файлов > 400 строк | 0 / 0 | 0 / 0 |
| Строк кода в модуле (main + test) | 2314 | ≈2240 |
| Мёртвых символов (`Breadcrumbs`, `suspended`, `blocked`, `dynamicColor`) | 4 | 0 |
| Имён курсов в `design-system` (`composeBadge`, `coroutinesBadge`) | 4 поля | 0 |
| Полей `LabColors` | 17 | 6 |
| Файлов в пакете `component` | 24 | ≤ 8 |
| Лишнего публичного | 4 | 0 |
| Решений в Composable без теста | 2 | 0 |
| Охрана чистой логики от Compose | нет | тест-страж |
| Числовых отступов вместо `Spacing` | 4 | 0 |
| Покрытие строк: всего / `component` / `theme` / `text` | 17 % (170/971) / 9 % / 38 % / 100 % | чистая логика ≥ 80 % |

## Решение владельца (2026-12-14)
План утверждён целиком: цвета курсов уходят в курсы, пакеты переименовываем сейчас (импорты правятся в 38 файлах,
а не в 30). Тест-страж из шага 3 не делаем: чистых файлов единицы, он того не стоит.

## Итог 2026-12-14
Сделаны все шаги. Две цели не достигнуты: файлов в `component` — 10 вместо 8, покрытие — по решениям, а не «≥ 80 %».

| Метрика | Было | Цель | Стало |
|---|---|---|---|
| Мёртвых символов | 4 | 0 | 0 |
| Полей с именами курсов / всего полей `LabColors` | 4 / 17 | 0 / 6 | 0 / 6 |
| Файлов в `component` | 24 | ≤ 8 | **10** (`paging` 10, `menu` 7, `code` 4) |
| Решений в Composable без теста | 2 | 0 | 0 (`stepState`, `hasOverflowMenu`) |
| Лишнего публичного | 4 | 0 | 0 |
| Покрытие строк модуля | 17 % (170/971) | — | 19 % (176/909) |
| Строк в модуле (с тестами) | 2 314 | ≈ 2 240 | 2 335 |
| Находок detekt | 0 | 0 | 0 |

- **`component`**: оставшиеся десять — каркас, значки и мелкие общие части; сливать файлы ради числа не стали.
- **Строк стало больше**: мёртвое ушло, но добавились два теста и шапки новых файлов.
- **Отступы 2 dp (`PathLine`) и 3 dp (`StepsBar`)** остались числами: в `Spacing` таких нет, замена на 4 dp сменила бы вид.
- **`nextNonSpace`** не тронут: без `drop` читается хуже, а на примерах в 40 строк разницы нет.
- **Попутно**: у `LabAppTheme` нет параметра `darkTheme` (его никто не передавал) — цвета курсов и тема берут
  светлую/тёмную из одного места. `OverflowMenu` больше не принимает `null`. Закрыта `labkit-010`.
- **Скриншоты** (13 экранов, светлая и тёмная тема): 22 из 26 совпали до пикселя. Четыре — таймлайн после запуска
  опыта: длина полос зависит от времени запуска, набор цветов тот же.
- **Чего снимки не показывают**: вспышку полосы в конце темы (порядок цветов держит `StepStateTest`) и открытое меню «⋮».
- В конце: тесты обоих курсов, `tools/check.sh`, UI-тесты `theory`, `feedback`, `shell` на эмуляторе — зелёные.

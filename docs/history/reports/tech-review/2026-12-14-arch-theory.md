# Arch-ревью `lab-kit/theory` 2026-12-14 (CRL 0.50.1 / CPL 0.9.0)

> Шаг 2 задачи `labkit-052`, второй модуль после `shell`. Снимок до правок; код не менялся.
> Статика — `measure/static.sh coroutines :lab-kit:theory`, покрытие по файлам — из отчёта kover.

## Общее впечатление
Модуль ровный: 16 файлов кода и 10 тестов, самый большой 280 строк, detekt — 0 находок, функций с CC > 15 и длиннее 120 строк нет.
Правила чтения темы уже вынесены в `TheoryTopicReader` и `ReadProgress` и под тестами (25 из 26 и 34 из 44 строк).
Слабое место — три экрана-списка и экран карточек: они гоняют одну и ту же связку параметров, по-своему считают
«прочитано целиком» и сброс, а часть решений живёт в Composable без теста. Единственный вызывающий экранов — `shell`
(`TheoryRoutes.kt`), поэтому гибкость, которой никто не пользуется, только раздувает списки параметров.

## Находки
| # | Что | Где | Чем мешает | Польза / цена |
|---|---|---|---|---|
| 1 | **Одна связка из пяти параметров размножена по экранам**: `onHome`, `nightPalette`, `onNightPalette`, `ratedKeys`, `onForgetFeedback`. `TheoryCardsScreen` — 17 параметров, `TheoryTopicsScreen` — 12, `TheoryPartsScreen` — 8. Умолчания и `null`-ветки (`onHome == null`, `nightPalette == null`, `feedback == null`, `onPreviousTopic = {}`, `onOpenPart = onBack`) в приложении не выполняются: `shell` передаёт всё. Их используют только UI-тест и «на всякий случай» | `TheoryCardsScreen.kt:67-85`, `TheoryTopicsScreen.kt:51-65`, `TheoryPartsScreen.kt:36-44`; вызов — `TheoryRoutes.kt:31-77` | новый экран теории тянет за собой те же пять параметров; читая экран, не понять, что обязательно | высокая / M |
| 2 | **«Прочитано целиком» — 6 копий** вместо `TheoryTopic.isDone`: `PartDots` (`StepDots.kt:62`), `SectionCard.kt:36`, `partsDone` и `topicsDone` (`TheoryPartsScreen.kt:51-52`), `TopicCard` (`TheoryTopicsScreen.kt:152`), `ProgressLine` (`:189`). У раздела `isDone` нет совсем. Копии расходятся: `ProgressLine` требует `total > 0`, остальные нет | перечислены | правило «готово» правится в шести местах; пустой раздел в одних местах «готов», в других нет | средняя / S |
| 3 | **Процент — 3 формулы** `read * 100 / total`: `ProgressLine` (`TheoryTopicsScreen.kt:193`), `TheoryTopicReader.percent` (`:72`, делится на `cards.size` без защиты от 0), `Theory.percent` (`ReadProgress.kt:89`, с `coerceAtLeast(1)`) | перечислены | тот же класс «снова разошлось»: защиты от нуля нет в одной копии из трёх | средняя / S |
| 4 | **Сброс прогресса — три раза по-своему.** Правило «сброс доступен, если что-то прочитано или оценено» — 3 копии (`TheoryCardsScreen.kt:195`, `TheoryTopicsScreen.kt:87`, `TheoryPartsScreen.kt:62`); `rated = keys.any { it in ratedKeys }` — 3 копии; диалог подтверждения: два экрана берут `ResetProgressDialog`, третий (`TheoryPartsScreen.kt:100-117`) рисует свой `AlertDialog` | перечислены | сброс правили не раз (спека, правило 12); текст диалога и условие живут в трёх местах | средняя / S |
| 5 | **Решения в Composable без unit-теста**: (а) что засчитывать и что запомнить при листании — цикл `MarkReadWhileReading` дёргает `reader` и `progress` по шагам (`TheoryCardsScreen.kt:214-230`); (б) куда ведёт кнопка раздела — следующая тема, следующий раздел или ничего (`TheoryTopicsScreen.kt:104-108`, с `nextPart?.title.orEmpty()` вместо проверки); (в) куда ведёт «дальше» с последней карточки — тема, финал курса или список (`TheoryCardsScreen.kt:99-107`) | перечислены | покрытие экранов 0 %: 0 из 115, 141 и 72 строк; ошибка здесь — «Продолжить» ведёт не туда | высокая / M |
| 6 | **Публичное, что нужно только внутри модуля**: `TheoryTopicReader`, `StartAction`, `ProgressLine`, `cardsCount`, `Theory.introCard`, `firstUnreadTopic`, `nextUnreadTopic`, `nextUnreadPart` — снаружи (другие модули, `src/main`) не использует никто; тестам модуля хватит `internal` | `TheoryTopicReader.kt`, `ReadProgress.kt:93-100`, `TheoryTopicsScreen.kt:179`, `TheoryModel.kt:98` | непонятно, что из этого — API для курса и `shell` | средняя / S |
| 7 | Имя файла не про содержимое: `TopicHeader.kt` — это `TopicOverline` и `TopicName`; `CardText.kt` — `Paragraphs`, `ParagraphText` | по модулю | искать приходится по символу, не по файлу | низкая / S |
| 8 | `TheoryPartsScreen.onOpenPart: (index: Int)`, а `TheoryTopicsScreen.onOpenPart: (part: TheoryPart)` — одно действие, два вида аргумента; `shell` переводит индекс в маршрут отдельно | `TheoryPartsScreen.kt:34`, `TheoryTopicsScreen.kt:48`, `TheoryRoutes.kt:35,48` | мелкая путаница, одна лишняя точка перевода | низкая / S |

## Что проверил и не включил
- `Experiment…` в именах (`ExperimentCatalog`, `ExperimentTopicLink`, `lessonLink`) при том, что в UI это уроки: так записано
  в словаре `docs/product/specs/README.md`, «Термины» — нарочно.
- `SectionCard` и `ProgressLine` стоят в `theory`, хотя `SectionCard` нужен ещё модулю уроков. Отдельный модуль или
  design-system ради двух виджетов не окупится: `lessons` и так зависит от `theory`. Вернуться, если понадобится третьему.
- Размеры: файлов > 400 строк нет, функций > 11 на файл нет, сложных функций нет. Новая сложность не набирается.
- Направление зависимостей верное: `theory` знает только `design-system`; курс подаёт уроки через `ExperimentCatalog`.
- `TheoryCardsScreenState` (0 из 29 строк) — переходы pager, нужен Compose; его закрывает `TheoryCardsScreenTest`
  (androidTest). Решений в нём нет: они в `TheoryTopicReader` (`move`, `startPage`).
- Идиомы (`docs/code/KOTLIN.md`): `field` у `StateFlow` уже применён, интерфейс только на границе (`ExperimentCatalog`,
  `ProgressStore`), наследования нет. Мёртвого кода и константного входа — 0 (`measure/unused.py`), кроме умолчаний
  из находки 1: скрипт параметры по умолчанию не видит, проверено `grep` по вызовам.
- Спеки: правила 1–17 `theory-reading.md` — с тестом или «вручную»; расхождений с кодом не нашёл.

## План (каждый шаг — отдельный коммит, поведение приложения не меняется)
Порядок — по убыванию пользы; шаги 2–3 лучше до 1: меньше правок в сигнатурах.

1. **Одно «готово» и один процент** (находки 2, 3). `TheoryPart.isDone`, `percentOf(read, total)` с защитой от нуля;
   `ProgressLine`, `Reader.percent`, `Theory.percent`, `SectionCard`, `PartDots`, `TopicCard`, `partsDone` берут их.
   Тест на пустую тему и пустой раздел — сначала. Метрика: копий «прочитано целиком» 6 → 0 (одна функция на тему и
   на раздел), формул процента 3 → 1. Проверка: `:lab-kit:theory:testDebugUnitTest`.
2. **Сброс — одно место** (находка 4). Класс `RatedFeedback(ratedKeys, forget)` с `anyOf(keys)`; правило
   `canReset(read, keys)` рядом; `TheoryPartsScreen` берёт `ResetProgressDialog` (текст — параметром, чтобы не
   менять слова). Метрика: копий правила доступности сброса 3 → 1, своих диалогов 3 → 1 общий. Проверка: тесты
   модуля; скриншот шторки сброса на корне теории до и после.
3. **Решения из Composable в классы** (находка 5). `ReadingTracker` (или метод `TheoryTopicReader`) —
   «что засчитать и запомнить при переходе со страницы на страницу» по `ReadProgress`; `Theory.continueAfter(part,
   readIds)` — `NextStep` из трёх вариантов (тема, раздел, нет) для кнопки раздела; выбор «дальше с последней
   карточки» (тема / финал / список) — функцией с тестом. Сначала тесты, потом перенос. Метрика: решений в Composable
   3 → 0; покрытие логики `theory` 15 % → ≥ 25 % (строк 128/809 → ≥ 200). Проверка: тесты модуля, `TheoryCardsScreenTest`.
4. **Пять параметров — в два класса** (находка 1). `ScreenMenu(onHome, nightPalette, onNightPalette)` и
   `RatedFeedback` из шага 2; `null`-ветки и умолчания, которых `shell` не использует, убрать (`feedback`,
   `onHome`, `nightPalette` — обязательные у экранов тем и раздела, у корня теории — как сейчас). Правка вызова
   в `TheoryRoutes.kt`. Метрика: параметров `TheoryCardsScreen` 17 → ≤ 12, `TheoryTopicsScreen` 12 → ≤ 8, Composable
   с > 7 параметрами 4 → ≤ 2 (остаются `SectionCard` 9 и `TheoryPartsScreen`). Проверка: компиляция обоих курсов,
   UI-тест `:lab-kit:theory`, скриншоты трёх экранов обоих курсов до и после.
5. **Видимость и имена** (находки 6–8). `internal` для восьми символов; `TopicHeader.kt` → `TopicTitle.kt`, `CardText.kt` →
   `Paragraphs.kt`; `onOpenPart` — один вид аргумента (только если не усложнит `shell`). Метрика: лишнего
   публичного 8 → 0. Проверка: сборка обоих курсов.
6. В конце один раз: `./gradlew testDebugUnitTest` обоих курсов, `tools/check.sh`,
   `ANDROID_SERIAL=emulator-5554 ./gradlew :lab-kit:theory:connectedDebugAndroidTest`, `static.sh` «стало» — в этот файл.
   Спеки: правки в `theory-reading.md` не нужны, если шаги не меняют поведения; шаг 3 — добавить в правила ссылки на новые тесты.

Крупного, что не влезло, нет: отдельных задач в `docs/backlog/` не завожу.

## Вопрос владельцу
- Шаг 4 убирает возможность показать экран темы без домика, звезды отзыва или пункта «Ночная тема». Приложение этим не
  пользуется (`shell` передаёт всё), нужен только одному UI-тесту. Убираем?

## Метрики «было»
| Метрика | Было |
|---|---|
| detekt находок / LLOC / сумма CC | 0 / 961 / 196 |
| Покрытие модуля, строк | 15 % (128/809) |
| Покрытие `TheoryTopicReader` / `ReadProgress` / `ResumePlace` | 25 из 26 / 34 из 44 / 7 из 7 |
| Покрытие `TheoryTopicsScreen`, `TheoryPartsScreen`, `TheoryCardsScreen`, `TheoryCardsScreenState` | 0 из 115 / 72 / 141 / 29 |
| Параметров: `TheoryCardsScreen` / `TheoryTopicsScreen` / `TheoryPartsScreen` / `SectionCard` | 17 / 12 / 8 / 9 |
| Копий «прочитано целиком» вне `isDone` | 6 |
| Формул процента | 3 |
| Копий правила «сброс доступен» / своих диалогов сброса | 3 / 3 (два через общий, один свой) |
| Решений в Composable без теста | 3 |
| Лишнего публичного | 8 |
| Мёртвый код (`measure/unused.py`) | 0 в модуле (1 вне — `DefaultDispatchers`, учебный пример) |

Скорость и отрисовка не меняются: замеры A-B-A не нужны; проверка поведения — тесты и скриншоты экранов теории
обоих курсов до и после шагов 2 и 4.

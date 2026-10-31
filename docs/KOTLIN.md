# Kotlin в android-lab: как писать каркас

Правила для **каркаса** — `lab-kit/`, `core-engine`, экраны, `app/`. Учебный код опытов и карточек (`lessons/`,
`*/modules/theory`) нарочно бывает плохим — к нему правила не относятся, пока «плохо» не мешает учебной цели.
Опора: [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html),
[Android Kotlin style guide](https://developer.android.com/kotlin/style-guide),
[Compose API guidelines](https://android.googlesource.com/platform/frameworks/support/+/androidx-main/compose/docs/compose-api-guidelines.md),
«Effective Kotlin» (Moskała). Что проверяет инструмент — detekt и правила Compose
([compose-rules](https://mrmans0n.github.io/compose-rules/)) из `build-logic/detekt.yml`, перед каждым пушем.

## 1. Данные и композиция вместо наследования
`abstract`/`open` — только когда у типа правда несколько реализаций с общим поведением. Вариант поведения —
параметр-функция, а не переопределение.
```kotlin
// плохо: наследник ради одной фабрики, перегрузки open-функций, флаг через override
object SuspendExperiments : ExperimentTopic(1, "…", "…") {
    override fun experiments(scope: CoroutineScope, tracer: Tracer) = …
}
// так: обычный класс, поведение — лямбда с окружением темы (scope, tracer, экран) как receiver
val suspendExperiments = ExperimentTopic(number = 1, title = "…", summary = "…") {
    with(tracer) { listOf(…) }
}
```

## 2. Один класс — одна роль
Признаки второй роли: класс больше ~10 функций (`TooManyFunctions`), один и тот же параметр приходит в половину
методов, в классе есть «служебный» блок другого уровня (UI-подписи в правилах прогресса). Решение — снимок-значение
(`TopicProgress(ran)` вместо `isRan(i, ran)`, `allRan(ran)`…) или отдельный класс на роль.

## 3. Типы вместо примитивов
- Идентификаторы и ключи — `value class`/`data class`, строка — только на границе хранения:
  `StepKey(topic, id, step)`, а не `"$topic/$id#$step"` + `startsWith`.
- Состояния — `sealed`: `TopicPage.Intro` / `TopicPage.Experiment(index)`, а не `Int` и `page - 1` у каждого вызова.
- `Boolean`-параметр — только именованным аргументом (`ExperimentStep("Отменить", cancels = true)`); вариантов
  больше двух или флаги сочетаются — enum или `sealed`.
- `null` значит «нет значения», а не «другой режим»: режим с умолчанием — свойство в одном месте.

## 4. Неизменяемость
`val`, `List`, `data class` по умолчанию — для значений. Не для держателей лямбд и живых объектов (`Job`,
scope, колбэки): равенство по полям у них ложное; поэтому detekt `UseDataClass` не включён. Изменяемое — приватно, наружу — `StateFlow`/Compose State.
Публичный `var` у долгоживущего объекта — признак того, что значение надо передать параметром.

## 5. Один конструктор
Варианты — именованными аргументами с умолчаниями или фабричной функцией с говорящим именем. Вторичные конструкторы
и перегрузки ради «короткой формы» удваивают способы прочитать один вызов. Исключение — короткая форма DSL
с завершающей лямбдой: `Experiment(id = "…", …) { тело }` — опыт из одного шага; так опыты пишут уроки.

## 6. stdlib вместо ручных циклов
`buildList`, `groupBy`, `associate`, `zipWithNext`, `windowed`, `fold`, `generateSequence`, `sequence { }`,
`firstOrNull { }`. `while (true)` с `break` и `var` снаружи — только если без них правда хуже.

## 7. Повтор — функция, магия — имя
Повтор ≥ 2 раз — функция (`inline` для try/finally вокруг блока). Строковые ключи, имена файлов, префиксы — константа
или тип в одном месте. Одна формула — одно место (`CLAUDE.md`, «Код»).

## 8. Видимость и место
`private`/`internal` по умолчанию, `public` — то, что правда зовут снаружи модуля. Расширение — в файле типа, который
расширяют, или рядом с единственным потребителем. Файл — одна зона или одно понятие, сверху вниз (`CLAUDE.md`).

## 9. Composable
- Не больше ~7 параметров; принимает **маленькое состояние** (`StepButtonState(label, style, enabled)`, `now: () -> Long`),
  а не `runner`, `reader`, `tracer` целиком ради одного значения.
- `modifier: Modifier = Modifier` — первый необязательный параметр; события — `onXxx`.
- Состояние экрана — в holder-классе `rememberXxxState(…)`; одно поле пишется из одного места.
- Решения — в обычных классах с тестами; Composable рисует (`CLAUDE.md`).

## 10. Корутины
- Ждать событие, а не опрашивать: `state.first { !it.busy }`, а не `while (busy()) delay(16)`. Опрос — только
  если у источника нет потока изменений, с причиной в комментарии (конец опыта: дети Job — `ExperimentControl`).
- Scope с `SupervisorJob` и обработчиком собирается в одной функции.
- `GlobalScope`, `runBlocking` на main, ловля `CancellationException` — только в учебном коде, который это показывает.

## 11. Библиотека или свой код
Библиотека — если она убирает **больше**, чем добавляет: строк своего кода, понятий для читателя, тестов. Свой код —
если он короткий, читается целиком и под тестами. Решения по каркасу (разбор 2026-10-31):

| Что | Решение | Почему |
|---|---|---|
| Навигация shell | Navigation 3 | стандарт Android, уходят строковые пути, saver, ручной back |
| Код опытов для вкладки «Код» | вырезать при сборке | парсер Kotlin не нужен в APK |
| Русские склонения | одна `plural(n, one, few, many)` | ресурсы `plurals` потянули бы Context в чистые тесты |
| Загрузка APK | stdlib `DigestOutputStream` | без буфера в памяти, без OkHttp |
| Подсветка кода, CSV отзывов, разбор Drive, настройки | свой код | 25–80 строк под тестами; библиотеки (Highlight, kotlin-csv, Jsoup, DataStore) убрали бы меньше, чем добавили |

## 12. Читаемость строки
Выражение, которое форматтер разорвал посреди (`if (it.id ==\n work.id)`), — вынести в именованный `val`.
Имя объясняет «что», комментарий — только «почему» (`CLAUDE.md`).

## Что проверяет какой слой
Перед пушем — `tools/check.sh` (хук `pre-push`), во всех сборках:
- **компилятор Kotlin** — предупреждение (устаревший API, opt-in) — ошибка (`allWarningsAsErrors`);
- **detekt** и **compose-rules** — идиомы, сложность, правила Compose (`build-logic/detekt.yml`);
- **Android Lint** — Android-специфичное: ресурсы, манифест, API (предупреждение — ошибка, без baseline);
- **ktlint** (`spotlessCheck`) — формат `*.kt` и `*.gradle.kts`.
Инспекции Android Studio (например, «interpolation prefix») из командной строки не гоняются — их видно только в
студии; подсветку там исправлять так же, как находки. Qodana, которая гоняет их без студии, — в бэклоге.

## Учебный код и detekt
Нарочно плохой код в `lessons/` — исключение по пути в `build-logic/detekt.yml` с причиной, а не `@Suppress`:
aннотация попала бы на вкладку «Код». Правило для каркаса при этом не отключается.

# Тесты в android-lab

Как писать и проверять тесты во всех курсах и `lab-kit/`. Основная проверка — unit-тесты на JUnit 5;
UI-тестов (`src/androidTest`) минимум — жесты и связка экрана с логикой, без Robolectric.
Запуск — `./gradlew testDebugUnitTest` из папки курса (раздел «Сборка и проверка» в `CLAUDE.md`).

## 1. F.I.R.S.T. — что каждая буква значит у нас
- **Fast** — весь прогон курса укладывается в минуты: время в тестах виртуальное (`runTest`), настоящее — только
  там, где проверяем настоящие потоки (раздел 3).
- **Isolated** — тест не зависит от порядка и соседей: свои файлы во временной папке (`@TempDir`), свой scope,
  `Dispatchers.setMain` возвращается после теста (`MainDispatcherExtension`).
- **Repeatable** — проходит одинаково на свободном и на занятом CPU (запущен эмулятор, сборка рядом). Упал с первого
  раза и прошёл со второго — это баг теста, а не «случайность» (`docs/history/fuckups/2026-11-10-flaky-tests.md`).
- **Self-validating** — итог — зелёный или красный, без чтения лога глазами. Сообщение у `assert…` — по-русски
  и говорит, что не так: `assertTrue(files.isNotEmpty(), "нет исходников пакета $pkg")`.
- **Timely** — тест пишется вместе с кодом; баг → сначала тест, который его воспроизводит, потом исправление.

## 2. Четыре вида тестов
| Вид | Что проверяет | Примеры |
|---|---|---|
| Логика | один класс, обычно в `runTest` | `LabNavigatorTest`, `TopicProgressTest`, `FeedbackDraftStoreTest` |
| Весь контент | правило сразу для всех карточек, уроков, опытов курса | `TheoryContentRules` (`lab-kit/theory-testing`) → `TheoryContentTest` курса; `ExperimentRunOfTopicsTest`, `LessonConceptsTest` |
| Правила архитектуры | границы пакетов и модулей по импортам исходников | `PackageRulesTest` (`core-engine`, `lessons`) |
| Настоящие потоки | то, чего не видно в виртуальном времени: имя потока, ANR, гонки | `RealThreadExperimentsTest`, `ThreadsExperimentsTest`, `reportGeneratorReadsFileOnIoThread`, `ExperimentRunnerTest` |

- Правило для всего контента — один тест на абстракциях, а конкретные API и слова — данными: новый урок проверяется
  без правки теста.
- Правило архитектуры падает с подсказкой, что делать: `"новый пакет — сначала правило для него здесь"`.

## 3. Виртуальное и настоящее время
**В `runTest` все диспетчеры — на часах теста.** `advanceUntilIdle()` ждёт только корутины своего планировщика;
работу на настоящем `Dispatchers.IO` он не видит, и под нагрузкой проверка опережает её.
```kotlin
// было: файлы пишутся на настоящем IO — под нагрузкой тест падал 2 из 8
val outbox = FeedbackOutbox(store) { f -> … }
// стало: IO — на часах теста
val outbox = FeedbackOutbox(store, StandardTestDispatcher(testScheduler)) { f -> … }
```
Поэтому класс принимает диспетчер параметром (`DispatcherProvider`, в тестах — `TestDispatchers`), а не берёт
`Dispatchers.IO` сам.

**Где нужен настоящий поток — ждать событие, а не время.**
```kotlin
// было: «за 50 мс поток успеет стартовать» — на занятом CPU не успевал
val worker = Thread { busy { Thread.sleep(200) } }.apply { start() }
Thread.sleep(50)
// стало: поток сам говорит, что начал, и ждёт, пока его отпустят
val started = CountDownLatch(1)
val release = CountDownLatch(1)
val worker = Thread { busy { started.countDown(); release.await() } }.apply { start() }
started.await()
// … проверки …
release.countDown()
worker.join()
```

**Предел времени — с запасом в разы и на конкретный тест или опыт, не на пачку.** Предел ловит «не кончается
никогда», а не «медленно»: если ждём, пока работа идёт, большой предел замедляет только падающий прогон.
Длительности опытов рассчитаны на человека у экрана: тест по настоящим часам ускоряет их множителем трейсера
(`fastTracer`, ×0,1 — `Tracer.timeScale`), а не поднимает предел. Шаги, main и потоки идут тогда по одним часам
(`RealThreadExperimentsTest`); в виртуальном времени настоящие потоки опыта не ускорить — шаги там мгновенны.

**Каждый тест — не дольше 5 с** (`junit.jupiter.execution.timeout.default` в `build-logic/.../JUnit5.kt`): зависший
тест падает сам, с именем, а не держит весь прогон. Запас ×3 от замера: самый долгий обычный тест — 1,8 с под нагрузкой. Тест идёт в своём потоке (`SEPARATE_THREAD`), поэтому падает
и бесконечный цикл, который не откликается на interrupt. Тесту на настоящих потоках, которому нужно больше, —
`@Timeout` с причиной в комментарии. У `runTest` свой
предел 60 с, но раньше срабатывает предел JUnit.

**Угадывание времени ловит detekt** — по `src/test` свой набор правил (`build-logic/detekt-test.yml`): запрещены
`Thread.sleep`, `System.currentTimeMillis`, `System.nanoTime` и `runBlocking` (вместо него `runTest`: работу на
настоящем `Dispatchers.IO` он тоже дожидается). Где настоящее время — суть теста (гонки, CPU-циклы, опыты на потоках),
`@Suppress("ForbiddenMethodCall")` с причиной в комментарии. Android Lint тоже проверяет тесты (`checkTestSources`).

## 4. Раскладка и имена
- Пакеты тестов повторяют пакеты кода, класс тестов — на класс кода: `…/engine/run/ExperimentRunner.kt` →
  `src/test/…/engine/run/ExperimentRunnerTest.kt`. Общие помощники — в `testutil/` модуля.
- Имя теста — camelCase по-английски и говорит, что ломалось или что обещано:
  `twoConcurrentSendsDoNotDuplicateFeedback`, `backPopsScreenButNeverTheLast`. Не `test1`, не `sendWorks`.
- Комментарий в тесте — только «почему» (как в коде): `// IO — на часах теста: …`.

## 5. Тест на прочность
- **Вернуть старый код — тест должен упасть.** Не упал — он не проверяет баг; ищи, что он видит на самом деле.
- **Нестабильный тест** — прогнать под нагрузкой CPU N раз было и стало:
  ```bash
  for i in $(seq 12); do (yes > /dev/null &); done   # 12 процессов, занятых на 100 %
  for n in $(seq 8); do ./gradlew :lab-kit:feedback:testDebugUnitTest --rerun-tasks -q || echo "упал $n"; done
  pkill yes
  ```
  Итог — в описании исправления: «старый падал 2 из 8, новый — 0 из 8».
- **«Исправлено»** — только после того, как воспроизвёл сценарий владельца (его шаги, его данные через `run-as`).

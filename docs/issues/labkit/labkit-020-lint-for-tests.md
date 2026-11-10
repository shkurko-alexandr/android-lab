# detekt и Android Lint — для кода тестов

- Дата: 2026-11-10
- Источник: владелец, разбор coroutines-018
- Область: build-logic (lab.quality, lint), detekt.yml
- Версия: —
- Влияние: 4 — ошибку «тест угадывает время» линтер не даст повторить (оценка Claude)
- Уверенность: 4 (оценка Claude)
- Сложность: M

## Детали
Сейчас тесты проверяет только ktlint: detekt — `source.setFrom("src/main/kotlin")` (`lab.quality.gradle.kts`),
Android Lint — без `checkTestSources`.
- Отдельный запуск detekt по `src/test` со своим набором правил (метрики сложности для тестов не нужны):
  `ForbiddenMethodCall` — `java.lang.Thread.sleep`, `java.lang.System.currentTimeMillis`, `System.nanoTime`,
  `kotlinx.coroutines.runBlocking`; где настоящее время — суть теста (опыты на потоках), исключение `@Suppress` с причиной.
- Android Lint: `checkTestSources = true`.
- Новые правила — по одному, с исправлением всех находок (правило CLAUDE.md); включить в `tools/check.sh`.

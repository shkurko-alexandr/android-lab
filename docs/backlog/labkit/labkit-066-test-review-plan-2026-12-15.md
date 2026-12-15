# Уборка тестов по ревью 2026-12-15 — план из отчёта /review-test

- Дата: 2026-12-15
- Источник: `/review-test`, `/review-tech` 2026-12-15; план утвердил владелец
- Область: CRL core-engine, lessons, experiments; lab-kit; .claude/skills/review-test; спеки reference, home
- Версия: CRL 0.51.0
- Влияние: 3 — тест ширины лога сейчас ничего не ловит, замер skill неполный (оценка Claude)
- Уверенность: 5 — находки подтверждены чтением и пробной поломкой
- Сложность: M
- Группа: Техдолг

## Детали
План, метрики и способ проверки — [отчёт](../../history/reports/review-test/2026-12-15.md), раздел «План»; решения —
там же, «Решения владельца». Каждый шаг — отдельный коммит.
1. `LogConsole` и тест ширины — одна функция строк лога; пробы прочности повторить.
2. `timings.py` видит JVM-модули (`lab.kotlin.library`).
3. `lessonIdsInOrder` убрать из `src/main`, тест порядка — отдельный.
4. ~~`reference#8` тестом~~ — пропустить: стек обновление не переживает; правило 8 пометить, как `home#7`.
5. `measureMaxParallelism` — в тесты.
6. `ExperimentRunnerTest` — по тесту на состояние.
7. `scan.py` пропускает `"""…"""`.
8. `home#3` в спеке — ссылка на тест палитры.
9. `MainDispatcherExtension` подключить в тесте, где Main подменяют вручную: образец из `coroutines/CLAUDE.md`,
   `TESTING.md` и README темы `testing` должен работать.

В конце: `testDebugUnitTest` обоих курсов, `tools/check.sh`. Сделано — файл задачи удалить; часть `labkit-064`
(кандидаты `shownLogLines`, `lessonIdsInOrder`) закрывается шагами 1 и 3.

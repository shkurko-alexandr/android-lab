# Тесты отмены: ждать старта корутины, а не delay(50)

- Дата: 2026-11-10
- Источник: Claude, разбор labkit-020 (detekt для тестов)
- Область: CRL опыты — `CancellationTest` (l06_cancellation)
- Версия: —
- Влияние: 3 — под нагрузкой CPU тест может упасть «случайно», а это баг теста (оценка Claude)
- Уверенность: 3 — пока ни разу не падал, риск по устройству теста (оценка Claude)
- Сложность: S
- Группа: Техдолг

## Детали
`crunchIgnoresCancelAndCodeAfterItStillRuns`, `crunchCancellableStopsRightAfterCancel`, `sleepInterruptibleStopsOnCancel`:
`launch(Dispatchers.Default) { … }`, потом `delay(50)` в надежде, что за 50 мс корутина начала работу, и только потом
`cancelAndJoin()`. На занятом CPU корутина может не стартовать за 50 мс — тогда отмена приходит до начала работы:
`crunch` не запустится, `took` окажется маленьким, проверка «cancel не остановил цикл» упадёт.
Как в `docs/code/TESTING.md`, раздел 3, — ждать событие: `CompletableDeferred`/`CountDownLatch`, который корутина
отмечает первой строкой, и `await()` вместо `delay(50)`. Сами `crunch*` — учебный код опыта, их не трогать: сигнал —
в теле `launch` теста.
Проверка: старый вариант под нагрузкой (`yes` × 12, `--rerun-tasks` × 8) — сколько падений; новый — 0 из 8.

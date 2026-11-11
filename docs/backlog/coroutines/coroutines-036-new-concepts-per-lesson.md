# Не больше 3 новых понятий на урок: закрыть долг

- Дата: 2026-11-11
- Источник: fable_analysis
- Область: CRL уроки, `LessonMethodTest`
- Версия: CRL 0.44.2
- Влияние: 4 — перегруженный урок: понятие объяснено полуфразой (оценка Claude)
- Уверенность: 4 — факт по числам, предел 3 — предложение (оценка Claude)
- Сложность: M

## Детали
Тест есть: `LessonMethodTest.lessonIntroducesAtMostThreeConcepts`; спутники (`Concept.companionOf`: кадр, CPU-bound,
`delay`, `join`, `cancel`, `Deferred`, `await`) в счёт не идут. Осталось закрыть долг `MethodDebt.overloaded`:
- пилот, правится в `coroutines-034`: урок 2 (поток, блокирующий вызов, I/O-bound, пул потоков — «поток» ученик
  знает), урок 4 (корутина, `launch`, scope, suspend-функция — `launch` и scope уходят в урок 5);
- проход модуля 4: урок 11 (диспетчер, `withContext`, `Dispatchers.Default`, `Dispatchers.IO`, main-safe).

Спутников в модулях 3–14 назначать при их каркасе. Исправил урок — убрать номер из долга. Задача закрыта, когда
список пуст. Правило — `docs/product/content/METHOD.md`, раздел 1.

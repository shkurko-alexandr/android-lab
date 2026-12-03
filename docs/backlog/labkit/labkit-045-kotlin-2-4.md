# Kotlin 2.4: обновить сборку и примеры кода в курсах

- Дата: 2026-11-30
- Источник: владелец, чтение урока 34 (CRL 0.44.2)
- Область: `gradle/libs.versions.toml`, build-logic, оба курса и lab-kit; примеры кода в уроках, опытах и «На практике»
- Версия: CRL 0.44.2
- Влияние: 4 — курс учит писать по-современному, а отстаёт от Kotlin на два релиза (оценка Claude)
- Уверенность: 5 — просьба владельца
- Сложность: M
- Группа: Техдолг
- Решение владельца (2026-12-03): делать сейчас, до модуля 11 (`coroutines-055`)

## Детали
В проекте Kotlin 2.2.10. Стабильная линия — 2.4 (2.4.0 — лето 2026, дальше 2.4.20), 2.5 в бете. Владелец хочет
сделать эту задачу в приоритете: сразу после курса, а может, и до следующего модуля.

**1. Сборка.** Поднять `kotlin` в `gradle/libs.versions.toml` до последней 2.4.x и проверить, что с ней работают
AGP, плагин Compose, detekt, Spotless/ktlint и kotlinx-coroutines. Сборка и тесты обоих курсов, `tools/check.sh`
— без предупреждений.

**2. Примеры кода.** Пройти код карточек, опытов и «На практике» и заменить старые приёмы, у которых в 2.4 есть
стабильная замена. Главное — explicit backing fields (`field = …`) вместо пары `_state` + `asStateFlow()`:
```kotlin
val chats: StateFlow<List<Chat>>
    field = MutableStateFlow(emptyList())
```
- **Обязательно — карточка 35.2 `mutable-state-flow`** (`Module10Lessons.kt`): здесь `MutableStateFlow` и пара
  `_filter` + `asStateFlow()` вводятся впервые (модуль 10 переделан: в 34.3 `StateFlow` делается через `stateIn`,
  backing field там не нужен). Основной код — `field`, а пару `_x` + `asStateFlow()` упомянуть одной фразой: так
  написано в большинстве существующих проектов. Дальше по модулю 10 — тем же видом: 35.6 (`_message`), 35.4
  (`_state`), 36.2 (`_reactions` + `asSharedFlow()`); опыты темы 15 — `HotFlowsExperiments.kt`.
- Где ещё есть пара `_x` + `asStateFlow()` / `asSharedFlow()`: `Module11Lessons.kt`, `HotFlows.kt` и его
  `README.md`, «На практике» — `FlowPracticesTopic.kt`, `StatePracticesTopic.kt`, `AndroidTopic.kt`, `Testing.kt`.
  Список собрать заново: `grep -rn "asStateFlow\|asSharedFlow\|private val _"`.
- Проверить, что ещё стало стабильным в 2.3–2.4 и встречается в примерах (context parameters и др.,
  kotlinlang.org/docs/whatsnew24.html). Без нужды в урок не тащить: менять, только если старый код ученику больше
  не встретится.

Проверка: тесты уроков, опытов и теории, выгрузка уроков с изменённым кодом (skill `content-review`, шаг 1).

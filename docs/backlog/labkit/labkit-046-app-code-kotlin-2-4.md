# Код приложения под Kotlin 2.4: `field` вместо пары `_x` + `asStateFlow()`

- Дата: 2026-12-03
- Источник: владелец, после перехода на Kotlin 2.4
- Область: lab-kit (feedback, shell, theory, updater), CRL core-engine; `docs/code/KOTLIN.md`, detekt
- Версия: CRL 0.44.2
- Влияние: 2 — владелец учится и по коду каркаса: в нём должны быть те же идиомы, что в уроках
- Уверенность: 5 — просьба владельца
- Сложность: S
- Группа: Техдолг

## Детали
Материалы курса на Kotlin 2.4: примеры в уроках, опытах и «На практике» уже пишут свойство как `StateFlow`,
а в `field` кладут `MutableStateFlow`. В коде самого приложения осталась старая пара:
```kotlin
private val _state = MutableStateFlow(…)
val state = _state.asStateFlow()
```
Где: `FeedbackStore.kt`, `FeedbackOutbox.kt`, `FeedbackDraftStore.kt`, `FeedbackUser.kt` (lab-kit/feedback),
`ThemeSettings.kt` (shell), `ReadProgress.kt` (theory), `Updater.kt` (updater), `Tracer.kt` и
`ExperimentProgress.kt` (CRL core-engine). Список собрать заново: `grep -rn "asStateFlow\|asSharedFlow"`.

Сделать:
1. Заменить на вид:
   ```kotlin
   val state: StateFlow<State>
       field = MutableStateFlow(State())
   ```
   Внутри класса писать в `state.value`, `state.update { }`, без `_`.
2. Записать идиому в `docs/code/KOTLIN.md`.
3. Держать правило проверкой: в detekt `ForbiddenMethodCall` на `asStateFlow` и `asSharedFlow`.
   Тексты карточек — строки, их проверка не задевает. `Channel` + `receiveAsFlow()` под `field` не подходит
   (`Channel` не Flow) — его не трогать.

Проверка: `tools/check.sh`, тесты обоих курсов, UI-тесты `lab-kit:feedback` (`connectedDebugAndroidTest`
на эмуляторе).

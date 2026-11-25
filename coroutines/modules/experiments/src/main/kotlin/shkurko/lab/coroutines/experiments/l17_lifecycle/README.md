# Урок 17. ViewModel и жизненный цикл

**Цель:** понять, какие корутины переживают поворот экрана и сворачивание приложения, а какие нет, и где
что запускать на Android.
**Время:** ~1 ч. Нужен телефон или эмулятор: опыты — с поворотом и сворачиванием.

## Ключевые идеи

- **`viewModelScope`** живёт, пока жива ViewModel: поворот экрана её не трогает. Загрузку данных запускают здесь.
- **`lifecycleScope`** живёт, пока жив экран (Activity / Fragment): поворот его пересоздаёт — корутины отменяются
  и, если запуск в `onCreate`, начинаются заново.
- **`repeatOnLifecycle(STARTED)`** — сбор, пока экран виден: в фоне блок отменяется, при возврате стартует заново.
  В Compose то же делает **`collectAsStateWithLifecycle()`**.
- **Одно состояние экрана** — `StateFlow` во ViewModel (`stateIn(viewModelScope, WhileSubscribed(5000), …)`),
  экран только подписывается.
- **One-shot события** (Snackbar, навигация) — не в `StateFlow`: новый экран после поворота получит последнее
  значение ещё раз. `Channel` + `receiveAsFlow()` отдаёт событие ровно один раз.

## Как изучать

1. Теория: «Лучшие практики» — Android (ViewModel, жизненный цикл, UiState), «Устранение проблем» — ошибки на Android.
2. Открой `Lifecycle.kt` — что изучаем: `ticks`, `Events`. Опыты — в `LifecycleExperiments.kt`: `viewModelScope` —
   scope опыта, переживает поворот; `screen.onScreen` — работа экрана, внутри `lifecycleScope`, он умирает с экраном.
3. В приложении (включи автоповорот):
   - «Поворот экрана»: поверни телефон, пока идут загрузки, — «экран» ✕ и новая дорожка, «vm» — без перерыва.
   - «Сверни приложение»: сверни на 2–3 с и вернись — у «launch» тики шли в фоне, у «repeat» — пропуск и новый отсчёт.
   - «Событие один раз»: поверни после Snackbar — «StateFlow» показал его ещё раз, «Channel» — нет.
   - «stateIn и поворот»: поверни — при «Подписка 5 с» одна дорожка «источник», при «Подписка 0 с» — две.
4. Тесты `LifecycleTest.kt`: поворот в тесте — отписка и новая подписка через 100 мс.
5. Playground `l17/L17_Lifecycle.kt` — StateFlow против Channel и WhileSubscribed без Android.

## Под капотом

`viewModelScope` = `CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)`, его отменяют в `onCleared()`.
ViewModel хранит `ViewModelStore` Activity: при повороте Activity пересоздаётся, а store переживает — поэтому
и scope. `repeatOnLifecycle` подписывается на события жизненного цикла: на `ON_START` запускает блок в
новой корутине, на `ON_STOP` её отменяет — и так, пока жив `Lifecycle`.

## Идиомы и лайфхаки

- Загрузка — во ViewModel; экран вызывает `viewModel.load()` или собирает `stateIn`, который стартует сам.
- `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)`: 5 с хватает пережить поворот, а в
  фоне источник останавливается.
- В Compose: `val state by viewModel.state.collectAsStateWithLifecycle()`.

## Частые ошибки

- Загрузка в `lifecycleScope.launch` из `onCreate` — повторяется на каждом повороте.
- `lifecycleScope.launch { flow.collect { } }` без `repeatOnLifecycle` — сбор и в фоне: батарея и падения при
  обновлении невидимого UI.
- Snackbar через `StateFlow` — показывается снова после поворота.
- `WhileSubscribed()` без таймаута — поворот перезапускает источник (лишний запрос).

## Задания

1. В «Поворот экрана» сделай, чтобы загрузка «экран» после поворота не начиналась заново (подсказка: где хранить результат?).
2. В «Сверни приложение» замени `STARTED` на `RESUMED` — что изменится, если открыть шторку уведомлений?
3. Сделай one-shot событие через `SharedFlow(replay = 0)` — когда оно потеряется?

## Вопросы для самопроверки

<details><summary>1. Почему viewModelScope переживает поворот, а lifecycleScope нет?</summary>
Поворот пересоздаёт Activity, а с ней её Lifecycle и lifecycleScope. ViewModel хранится в ViewModelStore, который переживает пересоздание, — вместе с ней и viewModelScope.
</details>

<details><summary>2. Зачем WhileSubscribed(5000), а не просто WhileSubscribed()?</summary>
При повороте старый экран отписывается, новый подписывается через мгновение. Без таймаута источник успевает остановиться и запускается заново; 5 с покрывают поворот, но в фоне источник всё же остановится.
</details>

<details><summary>3. Почему Snackbar не стоит хранить в StateFlow?</summary>
StateFlow всегда отдаёт последнее значение новому подписчику. Новый экран после поворота подпишется и покажет то же событие ещё раз. Channel отдаёт событие одному получателю и один раз.
</details>

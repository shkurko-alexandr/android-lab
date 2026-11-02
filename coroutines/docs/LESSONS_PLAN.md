# Уроки (эксперимент): теория и опыты одной лентой

Отзывы на 0.40: теория местами дублирует опыты, ссылки «многие ко многим» уводят из раздела в раздел.
Урок собирает в одну ленту карточки и опыты одной темы: понятие → опыт → понятие → опыт → проверь себя.
«Теория» и «Опыты» остаются как есть. Урок ссылается на их карточки и опыты по `id`. Копия с правками —
только если в ленте нужно иначе.

## Как собран урок
- **Основа урока — тема опытов N.** Карточки к ней — по смыслу, а не по первой ссылке: по ссылкам в уроки 1 и 4
  стекаются 18–19 карточек (основы и каверзные), а у уроков 7, 17–21 своих карточек нет.
- **Карточка перед опытом идёт без кода** (`без кода`), если опыт показывает то же самое: код увидишь через
  страницу, на вкладке «Код». Код остаётся, если в опытах его нет.
- **Описание опыта короче** (`коротко`), если оно повторяет карточку перед ним: на вкладке «Код» остаётся только
  «на что смотреть».
- **Проверь себя** — в конце: карточки ошибок («Плохо / Так лучше»), практики и каверзные вопросы этой темы.
  Позже их можно заменить проверочными опытами «предскажи и запусти».
- **Только справочник, без уроков**: «Миграция» (25 карточек), «Отладка» (`debugprobes`,
  `android-studio-debugger`), `process`, `process-death`, `visibility`, `truncated-stack-traces`.

## Уроки 0–3 — по порядку ленты

### 0. Потоки (без своей темы опытов)
`responsive-ui` → `main-thread` → `jank-anr` → опыт `1/sleep-freezes-main` → `thread` → `thread-pool` →
`sync-async-blocking` → опыт `1/thread-sleep-blocks` → `io-bound-work` → `cpu-bound-work` → опыт `4/default-cpu` →
`concurrency-parallelism` → `multithreading-is-hard` → `race-condition` → опыт `9/race` → `callback`.
Проверь себя: `deadlock`, `starvation`, `thread-safety`.
Урок для проверки идеи «урок из чужих опытов»: опыты берутся из тем 1, 4 и 9.

### 1. suspend и Continuation — в приложении
1. `why-coroutines` — с кодом (колбэки против корутин в опытах не показаны)
2. `coroutine` — без кода
3. опыт `delay-not-blocking`
4. опыт `thread-sleep-blocks`
5. опыт `sleep-freezes-main` — пока урока 0 нет
6. `suspend-function` — без кода
7. опыт `suspend-not-background`
8. `suspension-point`
9. `continuation-state-machine`
10. опыт `doorbell`
11. `callback-to-suspend` — без кода
12. опыт `callback-to-suspend`
13. опыт `cancel-suspend`
14. `why-coroutine-is-cheap` — без кода
15. опыт `threads-1000`

Проверь себя: `suspend-is-contagious`, `coroutine-suspended`.

### 2. Coroutine builders — в приложении
1. `io-bound-work` — без кода (зачем async)
2. `launch-vs-async` — без кода
3. опыт `launch-job`
4. `job` — без кода
5. опыт `sequential`
6. `coroutinescope` — с кодом (класс со своим scope в опытах не показан)
7. опыт `coroutine-scope-waits`
8. `coroutinestart` — без кода
9. опыт `lazy-async`
10. опыт `start-undispatched`

Проверь себя: `suspend-without-leftovers`, `explicit-parallelism`.

### 3. CoroutineContext — в приложении
1. `coroutinecontext` — без кода
2. опыт `context-elements`
3. опыт `inheritance`
4. опыт `custom-element`
5. опыт `with-context-temporary`
6. `coroutinename` — с кодом
7. `invisible-thread-switches` — без кода
8. опыт `thread-local`
9. опыт `thread-local-element`

Проверь себя: `threadlocal-and-ascontextelement`, `debug-mode`.

## Уроки 4–21 — состав, порядок — при сборке
Опыты — все опыты темы по порядку. Карточки и «проверь себя» — по смыслу; перенесено против первой ссылки:
отмена (5 → 6) и ошибки (5 → 7), Android-практики (проверь себя → основа 17–19), тесты (→ 20).

| Урок | Карточки | Проверь себя |
|---|---|---|
| 4. Dispatchers | `dispatcher`, `withcontext`, `main-safety`, `how-coroutine-returns-to-thread`, `limitedparallelism` | `libraries-already-main-safe`, `inject-dispatchers`, `blocking-call-in-coroutine`, `strictmode`, `continuationinterceptor`, `default-and-io-pool`, `dispatchers-unconfined`, `dispatchers-main-immediate` |
| 5. Structured concurrency | `structured-concurrency`, `how-cancellation-spreads`, `how-error-propagates` | `scope-with-lifecycle`, `coroutinescope-without-cancel`, `job-lifecycle` |
| 6. Отмена | `cancellation`, `cooperative-scheduling`, `runinterruptible`, `cancellationexception`, `withtimeout-withtimeoutornull` | `timeout-external-calls`, `swallowed-cancellation`, `loop-without-cancel-check`, `suspend-call-in-finally` |
| 7. Исключения | `exception-propagation`, `supervisorjob-supervisorscope`, `coroutineexceptionhandler` | `try-catch-around-launch`, `try-around-await`, `job-in-launch` |
| 8. Параллельные задачи | `semaphore` | — (мало теории — проверить, нужен ли урок отдельно от 2) |
| 9. Общее состояние | `coroutines-not-thread-safe`, `lock-critical-section`, `mutex`, `atomic`, `thread-confinement` | `single-flight`, `lock-across-suspension`, `mutex-reentry` |
| 10. Channels | `channel` | `channel-types` |
| 11. Холодный Flow | `why-flow`, `flow`, `cold-flow`, `intermediate-terminal-operators`, `flowon`, `flow-is-one-function`, `context-preservation` | `context-via-flowon`, `how-first-and-take-stop-source`, `operator-is-wrapper` |
| 12. Backpressure | `flow-is-sequential`, `backpressure`, `buffer-and-flowon-inside`, `conflation`, `debounce` | `process-only-latest` |
| 13. Комбинирование | `flatmapconcat-flatmapmerge`, `flatmaplatest`, `combine`, `zip` | — |
| 14. Ошибки Flow | `exception-transparency`, `retry-retrywhen` | `retry-with-backoff`, `debugging-flow`, `catch-in-wrong-place`, `try-catch-around-emit` |
| 15. StateFlow / SharedFlow | `hot-flow`, `stateflow`, `sharedflow`, `statein-sharein`, `coldness-not-visible`, `immutable-data` | `expose-read-only`, `one-hot-flow-for-all`, `code-after-collect`, `mutated-object-in-stateflow`, `cold-flow-collected-twice`, `sharedflow-buffer` |
| 16. callbackFlow | `callbackflow` | `callbackflow-inside` |
| 17. Жизненный цикл | `viewmodelscope`, `lifecyclescope`, `configuration-change`, `lifecycle-aware-collection`, `statein-whilesubscribed-5000`, `one-off-events` | `collect-without-repeatonlifecycle`, `view-reference-in-long-coroutine`, `launch-when-started`, `whilesubscribed-5000`, `collect-as-state-with-lifecycle` |
| 18. Поиск | `ui-state-udf`, `search-as-you-type`, `state-from-many-sources` | `error-completes-flow` |
| 19. WorkManager | `workmanager-coroutineworker`, `applicationscope`, `progress-via-flow` | `important-work-in-viewmodelscope` |
| 20. Тестирование | `runtest`, `virtual-time`, `standardtestdispatcher-unconfinedtestdispatcher`, `dispatchers-setmain`, `backgroundscope`, `turbine`, `test-stateflow` | `one-testscheduler-per-test` |
| 21. Без многопоточности | — (карточек нет: про sequence и suspend-автоматы — написать 1–2) | — |

Не вошли никуда — решить при сборке: `who-launches-coroutines`, `stateflow-vs-livedata`, `logs-with-thread`.

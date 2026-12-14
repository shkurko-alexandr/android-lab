# suspend и Continuation

**Цель:** понять, что такое приостановка, чем она отличается от блокировки и как корутина «продолжается» с того же места.
**Время:** ~1–1.5 ч.

## Ключевые идеи

- **Приостановка ≠ блокировка.** `delay` отпускает поток, `Thread.sleep` держит его.
- **`suspend` не делает код фоновым.** Он только разрешает функции приостанавливаться. Тяжёлый код в suspend-функции на main всё равно заморозит UI.
- **Continuation** — объект «что делать дальше»: номер шага + локальные переменные. Тот, у кого она есть, может разбудить корутину вызовом `resume(value)`.
- Компилятор превращает suspend-функцию в **машину состояний** (state machine) и добавляет скрытый параметр `Continuation` (CPS — continuation-passing style). JVM ничего не знает о корутинах.
- Любой callback-API можно превратить в suspend-функцию через **`suspendCancellableCoroutine`**.

## Как изучать

1. **Теория** в приложении: раздел «Основы» — темы «Введение» и «Потоки» (Thread, Main Thread, Sync / Async и Blocking, Concurrency / Parallelism); раздел «Корутины» — тема «Основы» (Coroutine, suspend function) и «Под капотом» (Suspension Point, Continuation / State Machine, «Почему корутина дешёвая»).
2. Открой `Suspend.kt` — что изучаем: `Doorbell`, `SaveDialog`, мост `loadPhoto(cloud, id)` к SDK облака `Cloud`. Опыты экрана —
   в `SuspendExperiments.kt`, подставки (SDK облака на потоке `cloud-sdk`, замеры памяти) — в `SuspendSupport.kt`, их
   смотреть не обязательно.
3. В приложении по каждому опыту: прочитай описание → **предскажи**, что будет на таймлайне → запусти → сравни.
   - «delay не блокирует» и «sleep держит поток»: оба на одном потоке `worker` — сравни общее время и вид полос.
   - «Thread.sleep на main»: тот же `Thread.sleep`, но на main — пульс над таймлайном стоит.
   - «Фильтр в корутине»: расчёт идёт на main и фризит UI, хотя функция помечена `suspend`.
   - «Два альбома»: две корутины на одном главном потоке, у каждой свой счёт `sent` — его хранит `Continuation`.
   - «Звонок: Continuation» и «Сохранить черновик?»: Continuation руками — `suspendCoroutine` кладёт его в поле, `resume` будит корутину. Порядок строк в логе после «Позвонить» — вопрос 3 ниже.
   - «Колбэк → suspend»: мост из колбэка в suspend — на каком потоке колбэк, а на каком корутина.
   - «Фото удалили»: колбэк ошибки через `resumeWithException` стал `catch`.
   - «Закрыли экран»: мост на `suspendCancellableCoroutine` — корутина отменена сразу, `invokeOnCancellation` прерывает загрузку.
   - «Потоки и корутины»: цена потока и цена корутины в одном запуске — 1000 потоков, потом 1000 корутин. Сравни в логе строки «+ N потоков» и «+ M МБ памяти». `measureCost` — замер, его код в `SuspendSupport.kt`. Время в debug-сборке на эмуляторе не показательно.
4. **Playground** `playground/.../suspension/Continuation.kt` — запусти `main()`. Раздел 2 — машина состояний, написанная руками. Сравни её с `sumAB()`: это то же самое.
5. **Тесты** `SuspendTest.kt` — первое знакомство с `runTest`, `runCurrent`, `currentTime`. Последние два теста — потоки против корутин: 10 000 корутин с `delay(1000)` укладываются в 1 с виртуального времени.

## Под капотом

```kotlin
suspend fun sumAB(): Int {
    val a = fetchA()   // точка приостановки 1
    val b = fetchB(a)  // точка приостановки 2
    return a + b
}
```
превращается примерно в:
```kotlin
fun sumAB(completion: Continuation<Int>): Any? {   // Any? = результат ИЛИ COROUTINE_SUSPENDED
    val sm = completion as? SumABSM ?: SumABSM(completion)
    when (sm.label) {
        0 -> { sm.label = 1; val r = fetchA(sm); if (r == COROUTINE_SUSPENDED) return r; ... }
        1 -> { sm.a = result; sm.label = 2; val r = fetchB(sm.a, sm); ... }
        2 -> return sm.a + result
    }
}
```
- Значок ⤵ на полях в Android Studio отмечает **точки приостановки**.
- Посмотреть настоящий байткод: *Tools → Kotlin → Show Kotlin Bytecode → Decompile*.

## Идиомы и лайфхаки

- Обёртка callback-API — всегда `suspendCancellableCoroutine` + `resumeWithException` для ошибки + `invokeOnCancellation { call.cancel() }`.
- Функция, которая может тормозить, должна сама уйти с main: `withContext(Dispatchers.Default/IO)` **внутри** неё (main-safety, тема `dispatchers`).
- `delay` в тестах бесплатный (виртуальное время), `Thread.sleep` — нет. Ещё одна причина не использовать `Thread.sleep`.

## Частые ошибки

- Считать, что `suspend fun` выполняется в фоне.
- Использовать `suspendCoroutine` для колбэков: корутина не сможет отмениться, пока колбэк не придёт.
- Вызывать `continuation.resume` дважды: `IllegalStateException: Already resumed`.

## Задания

1. В опыте «delay не блокирует» поменяй количество корутин на 1000. Как изменится время? А для `Thread.sleep`?
2. В «1000 корутин» убери `withContext(Dispatchers.Default)` — корутины поедут на main. Сколько теперь потоков в процессе? Замирает ли пульс main, если корутин 10 000?
3. Добавь в «Звонок» действие с `cancel()` до звонка. Почему дорожка ждёт в ⊘ до «Позвонить»? Перепиши `Doorbell` на `suspendCancellableCoroutine` — что изменилось?
4. Оберни `loadPhoto` в опыте «Закрыли экран» в `withTimeout(500)`: что придёт в `catch` и прервётся ли загрузка на `cloud-sdk`?
5. В playground добавь в `sumAB` третий вызов и допиши ручную машину состояний (`label = 3`).

## Вопросы для самопроверки

<details><summary>1. Почему 3 × delay(1000) на одном потоке занимают ~1 с?</summary>
Пока корутина приостановлена, она не занимает поток. Все три «спят» одновременно, а поток в это время свободен.
</details>

<details><summary>2. Почему мост на suspendCoroutine после отмены всё равно ждёт колбэк и выполняет код после него?</summary>
Отмена кооперативная: корутина должна сама заметить её в точке приостановки. `suspendCoroutine` не умеет реагировать на отмену и ждёт resume — а после resume код идёт дальше до следующей проверки. `suspendCancellableCoroutine` сразу продолжает корутину с CancellationException, а `invokeOnCancellation` прерывает сам запрос.
</details>

<details><summary>3. Почему «пришёл: Соседка» в логе появляется ДО «ring(): после resume»?</summary>
Мы уже на main, а scope использует Main.immediate. Диспетчер не откладывает продолжение, и корутина выполняется прямо внутри вызова resume() до следующей точки приостановки (pause). Только потом resume() возвращает управление.
</details>

<details><summary>4. На каком потоке продолжится корутина после колбэка с потока «cloud-sdk»?</summary>
На потоке своего диспетчера (main). Continuation, которую даёт suspendCancellableCoroutine, «перехвачена» диспетчером: resume() отправляет продолжение в очередь main.
</details>

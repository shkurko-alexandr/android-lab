# Урок 2. Coroutine builders

**Цель:** знать, чем запускать корутину в каждой ситуации и как сделать работу параллельной.
**Время:** ~1 ч.

## Ключевые идеи

| Builder | Что возвращает | Когда использовать |
|---|---|---|
| `launch` | `Job` | «Сделай и не возвращай результат»: сохранить, отправить, обновить UI |
| `async` | `Deferred<T>` | Нужен результат, и ты хочешь параллельности: `async` + `await` |
| `coroutineScope { }` | результат блока | Внутри suspend-функции запустить несколько параллельных задач и дождаться всех |
| `withContext(ctx) { }` | результат блока | Выполнить кусок в другом контексте (на другом потоке) и вернуться |
| `runBlocking { }` | результат блока | Мост из обычного кода в корутины **с блокировкой потока**: `main()`, редкие случаи. Не в Android UI |

- Код внутри корутины **последовательный** по умолчанию. Параллельность включается явно (`async`, `launch`).
- `launch` и `async` — расширения `CoroutineScope`: корутину всегда запускают «в чём-то» (scope), а не «в воздухе».
- `coroutineScope` и `withContext` — suspend-функции, а не builder'ы новой «фоновой» задачи: вызывающий ждёт.

## Как изучать

1. Теория, «Корутины › Основы»: launch vs async, Job, CoroutineScope, withContext.
2. `Builders.kt`: функции `loadDashboardSequential` / `loadDashboardParallel` — главный пример урока.
3. Приложение:
   - «По очереди и async»: «Последовательно», потом «Параллельно» — сравни длину полос и вложенность дорожек.
   - «async(start = LAZY)» — когда начинается запрос?
   - «coroutineScope ждёт» — пунктир «ждёт детей».
   - «Старт: UNDISPATCHED» — разберись, почему строки в логе идут в порядке 1, 2, 3, 4.
   - runBlocking на main морозит экран так же, как «Thread.sleep на main» из темы 1.
4. Playground `l02/L02_Builders.kt` — `awaitAll` и режимы `CoroutineStart`.
5. Тесты `BuildersLessonTest.kt`: время проверяется через `currentTime`, без реального ожидания.

## Идиомы и лайфхаки

```kotlin
// Параллельно несколько независимых запросов
suspend fun loadScreen() = coroutineScope {
    val user = async { api.user() }
    val feed = async { api.feed() }
    Screen(user.await(), feed.await())
}

// Список → параллельно → список
val pages = ids.map { id -> async { api.page(id) } }.awaitAll()

// Дождаться набора launch'ей
listOf(job1, job2).joinAll()
```
- `async { }.await()` сразу же — бессмысленно. Это то же самое, что просто вызвать функцию (или `withContext`).
- Называй корутины: `launch(CoroutineName("sync"))` — видно в логах и в отладчике.
- `CoroutineStart.UNDISPATCHED` полезен, когда нужно гарантированно начать подписку/регистрацию **до** того, как код пойдёт дальше.

## Частые ошибки

- `async` без `await`. Результат потерян, а ошибка всё равно уронит родителя (урок 7).
- `runBlocking` внутри корутины или на main: блокировка, а иногда deadlock.
- Ожидание, что `launch` выполнит тело сразу. С обычным диспетчером оно встанет в очередь.

## Задания

1. Добавь в `FakeShopApi` метод `recommendations()` (он уже есть, 1.5 с) в `loadDashboardParallel`. Сколько теперь займёт загрузка? Проверь тестом.
2. Сделай версию `loadDashboardParallel`, где `orders` грузятся, **только если** user != "гость", но всё равно параллельно с чем-то ещё.
3. Напиши тест: 10 запросов через `map { async }.awaitAll()` занимают 1000 мс виртуального времени.

## Вопросы для самопроверки

<details><summary>1. Чем withContext отличается от async { }.await()?</summary>
По результату почти ничем, но withContext не создаёт лишнюю дочернюю корутину и явно показывает намерение «переключить контекст». async нужен для параллельности.
</details>

<details><summary>2. Почему coroutineScope — suspend-функция, а не builder?</summary>
Он не запускает работу «в фоне». Он приостанавливает вызывающего, пока не закончатся все дети. Это рамка для structured concurrency внутри suspend-функции.
</details>

<details><summary>3. Почему runBlocking на main опасен?</summary>
Он блокирует main-поток: UI замирает. Если корутине внутри понадобится main (например, Dispatchers.Main), получится deadlock: main ждёт корутину, корутина ждёт main.
</details>

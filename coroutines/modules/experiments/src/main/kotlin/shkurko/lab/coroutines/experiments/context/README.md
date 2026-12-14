# CoroutineContext

**Цель:** понимать, из чего состоит контекст корутины, как он складывается и наследуется.
**Время:** ~45 мин.

## Ключевые идеи

- Контекст — это **неизменяемая Map по ключам**. Основные элементы:
  - `Job` — сама корутина (состояние, отмена, дети);
  - `ContinuationInterceptor` / `CoroutineDispatcher` — на каком потоке выполнять;
  - `CoroutineName` — имя для отладки;
  - `CoroutineExceptionHandler` — последний рубеж для ошибок (тема `exceptions`);
  - ваши элементы (`RequestId`, `ThreadContextElement`).
- `a + b` — новый контекст; элемент **справа** заменяет элемент с тем же ключом.
- Ребёнок получает контекст родителя + то, что передали в `launch(...)` + **новый Job** (его родитель — Job родителя).
- `withContext(x)` меняет контекст только на время блока.
- `ThreadLocal` не работает с корутинами «как есть»: корутина меняет потоки. Решение — `threadLocal.asContextElement(value)`.

## Как изучать

1. Пройди уроки, где стоят эти опыты, — список в `coroutines/docs/EXPERIMENT_TOPICS.md`. Часть опытов в уроки не вошла:
   их смотри в коде и тестах.
2. `Context.kt`: класс `RequestId` — шаблон собственного элемента контекста.
3. Приложение: по порядку все опыты. В «Дети корутины feed» обрати внимание, что первый ребёнок тоже называется «feed»: имя унаследовано, а Job — свой. «Свой элемент» — RequestId доходит до внука без параметров. «ThreadLocal теряется» и «asContextElement» — проблема и её решение.
4. Playground `context/Context.kt`: печатает «сырое» содержимое контекста, в том числе служебный `CoroutineId` из debug-режима.
5. Тесты `ContextTest.kt`.

## Под капотом

```kotlin
public interface CoroutineContext {
    operator fun <E : Element> get(key: Key<E>): E?
    fun <R> fold(initial: R, operation: (R, Element) -> R): R
    operator fun plus(context: CoroutineContext): CoroutineContext
    fun minusKey(key: Key<*>): CoroutineContext
}
// Каждый Element — сам по себе контекст из одного элемента. Поэтому их можно складывать.
```
- `coroutineContext` (свойство внутри `CoroutineScope`) и `currentCoroutineContext()` (функция) обычно совпадают. В лямбдах, где `this` — чужой scope, `currentCoroutineContext()` надёжнее: он всегда возвращает контекст **текущей** корутины.

## Идиомы и лайфхаки

- `CoroutineName` + debug-режим: имя корутины появляется в имени потока (`main @screen#3`). Debug-режим включён в `CoroutineLabApp`.
- Свой элемент контекста — удобный способ протащить trace-id / locale / пользователя без параметров.
- Для MDC (логи на бэкенде) есть готовый `kotlinx-coroutines-slf4j` (`MDCContext`).

## Частые ошибки

- Передать `Job()` в `launch(...)`. Это тоже элемент контекста, и он **заменит** родительский Job: связь с родителем порвётся (тема `structured`).
- Ждать, что `ThreadLocal` «доедет» до другого потока.
- Хранить в контексте изменяемые данные. Элементы должны быть неизменяемыми.

## Задания

1. Создай элемент `Locale`/`UserId` и прочитай его во внуке (`launch { launch { … } }`).
2. Добавь опыт: в `launch` передай `CoroutineName("x") + Dispatchers.IO`, а внутри `withContext(Dispatchers.Default)`. Какое имя будет внутри withContext?
3. Распечатай `currentCoroutineContext()[Job]?.parent` (подсказка: `@OptIn(ExperimentalCoroutinesApi::class)`).

## Вопросы для самопроверки

<details><summary>1. Наследует ли ребёнок Job родителя?</summary>
Нет. У ребёнка всегда свой Job, а родительский Job становится его parent. Всё остальное (диспетчер, имя, handler, свои элементы) наследуется как есть, если не переопределено.
</details>

<details><summary>2. Что будет в context[CoroutineName] для CoroutineName("a") + CoroutineName("b")?</summary>
"b": элемент справа заменяет элемент с тем же ключом.
</details>

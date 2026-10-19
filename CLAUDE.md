# Coroutine Lab — инструкции для Claude

Учебный Android-проект: владелец изучает Kotlin Coroutines и Flow на практике.
Цель кода — понятность для изучающего, а не production-архитектура. План уроков и статус — `docs/ROADMAP.md`.

## Язык и стиль
- Тексты в UI, README, комментарии, сообщения коммитов — **на русском**, простым и лаконичным языком.
- Идентификаторы в коде — на английском.
- Термины — **по-английски** (Race condition, Job, Suspension point), рядом можно дать принятый перевод.
- Compose используется минимально, как UI-обвязка: без сложных Compose-тем (владелец изучает Compose отдельно).
- Цвета, шрифты, отступы — только из темы (`MaterialTheme`, `LabTheme`), без захардкоженных `sp` и `Color(...)` в экранах.

## Структура
```
app/                               :app — Application, MainActivity (навигация-стек), главный экран
modules/lessons/                   :lessons — уроки (главное, что изучается)
modules/theory/                    :theory — Теория (карточки) и Best practices; НЕ зависит от :lessons
modules/core/core-engine/          :core-engine — Tracer, Lesson/LessonRunner, таймлайн, лог, экран урока
modules/core/core-design-system/   :core-design-system — тема Material 3, компоненты, иконки, подсветка кода
playground/                        консольные примеры к урокам (обычная JVM), свой пакет playground.*
```
- Корневой пакет и `applicationId` — `shkurko.lab.coroutines`. Исходники в `src/main/kotlin`, `src/test/kotlin`.
- Зависимости: `app → lessons → core-engine → core-design-system`, `app → theory → core-design-system`.

## Урок = 4 части
1. `modules/lessons/.../lessons/lNN_*/XxxLesson.kt` — сверху ЛОГИКА (её проверяют тесты), снизу СЦЕНАРИИ для экрана.
2. `README.md` рядом: цель, как изучать, под капотом, идиомы, частые ошибки, задания, вопросы для самопроверки в `<details>`.
3. Тесты в `modules/lessons/src/test/...` — JUnit 5 + `runTest`; `MainDispatcherExtension` в `testutil`.
4. Консольный пример `playground/.../lNN/` — свой пакет, `fun main(): Unit = runBlocking { … }`.

После урока: добавить его в `allLessons` (убрать из `plannedLessons`), отметить в `docs/ROADMAP.md`,
пополнить карточки теории и Best practices.

## Теория
План и статус — `docs/THEORY_PLAN.md` (согласован, менять только с владельцем).
- Структура: одна «Теория» = 7 частей → темы → карточки. Части по порядку: Основы · Под капотом · Лучшие практики ·
  Подводные камни · Тестирование и отладка · Миграция · Для любопытных (необязательная).
- Баланс: в части 2–5 тем. Узкие детали реализации — только в «Для любопытных»; совсем редкое не берём вовсе.
- Android — отдельно: своя тема в «Лучших практиках» и «Подводных камнях»; в смешанных темах Android-карточки
  идут последними, `subtitle` начинается с «Android ·».
- Карточки ошибок — с парой `bad` / `good` («Плохо» / «Так лучше»).
- Заголовок карточки — её id для прогресса чтения: при переносе между темами не менять.
- Карточки — `modules/theory/.../theory/content/*Topic.kt`. Заголовок — англ. термин (если это термин) или русская
  фраза (если карточка про идею); `subtitle` — перевод или пояснение. Аналогия обязательна у каждой.
  Текст — абзацы и списки (`• `, `1. `), не сплошным потоком.
- Карточка должна влезать в экран без прокрутки — это проверяет `TheoryContentTest`.
- Ссылки `lesson(N, focus)` на будущие уроки обещают конкретные сценарии: делая урок N, сверить их
  (`grep "lesson(N," modules/theory`).

## Сборка и проверка
JDK — из Android Studio (системной Java нет):
```bash
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew testDebugUnitTest              # все тесты
./gradlew spotlessApply                  # отформатировать код (ktlint, правила — .editorconfig)
./gradlew spotlessCheck                  # проверить формат — перед каждым коммитом
./gradlew :app:assembleDebug
ANDROID_SERIAL=<id> ./gradlew :app:installDebug
./gradlew :playground:run -Pmain=playground.l01.L01_ContinuationKt
```
- Устройства: эмулятор `Medium_Phone_API_37.0` (1 ядро — не показателен для параллелизма) и телефон Xiaomi.
- На Xiaomi установка требует подтверждения на экране телефона (таймер). При ошибке `INSTALL_FAILED_USER_RESTRICTED`
  попросить владельца нажать «Установить». Не удалять старую версию приложения, пока новая не установлена.
- UI-изменения проверять скриншотом на эмуляторе; при «быстрых» замерах помнить, что debug-сборка на эмуляторе медленная.

## Git
- Каждый логический шаг — отдельный коммит с понятным русским сообщением.
- Пушить в `origin` (github.com/shkurko-alexandr/coroutine-lab, приватный) **только когда владелец попросит**.
- Перед крупной переделкой (структура, модули, массовые переименования) — коротко показать план.
- Комитить только с подтверждением для возможности провести ревью изменений.

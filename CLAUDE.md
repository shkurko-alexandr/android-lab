# Coroutines Lab — инструкции для Claude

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
modules/theory/                    :theory — Теория: разделы → темы → карточки; НЕ зависит от :lessons
modules/feedback/                  :feedback — отзывы: очередь (CSV в файлах), отправка в Google Sheets, экспорт
modules/core/core-engine/          :core-engine — Tracer, Lesson/LessonRunner, таймлайн, лог, экран урока
modules/core/core-design-system/   :core-design-system — тема Material 3, компоненты, иконки, подсветка кода
playground/                        консольные примеры к урокам (обычная JVM), свой пакет playground.*
```
- Корневой пакет и `applicationId` — `shkurko.lab.coroutines`. Исходники в `src/main/kotlin`, `src/test/kotlin`.
- Зависимости: `app → lessons → core-engine → core-design-system`, `app → theory → core-design-system`,
  `app → feedback → core-design-system`. Адрес таблицы отзывов — `feedback.url` в `local.properties` (docs/FEEDBACK.md).

## Урок = 4 части
1. `modules/lessons/.../lessons/lNN_*/XxxLesson.kt` — сверху ЛОГИКА (её проверяют тесты), снизу СЦЕНАРИИ для экрана.
2. `README.md` рядом: цель, как изучать, под капотом, идиомы, частые ошибки, задания, вопросы для самопроверки в `<details>`.
3. Тесты в `modules/lessons/src/test/...` — JUnit 5 + `runTest`; `MainDispatcherExtension` в `testutil`.
4. Консольный пример `playground/.../lNN/` — свой пакет, `fun main(): Unit = runBlocking { … }`.

После урока: добавить его в `allLessons` (убрать из `plannedLessons`), отметить в `docs/ROADMAP.md`,
пополнить карточки теории (в т.ч. «Лучшие практики» и «Подводные камни»).

## Теория
План и статус — `docs/THEORY_PLAN.md` (согласован, менять только с владельцем).
- Структура: одна «Теория» = 8 разделов → темы → карточки. Разделы по порядку: Основы · Под капотом ·
  Лучшие практики · Подводные камни · Тестирование · Решение проблем (синхронизация, лимиты, отладка) ·
  Миграция · Для любознательных (необязательный). Разделы не пересекаются: одна карточка — одно место.
  Раздел = `TheoryPart` в `TheoryModel.kt`, файлы тем — в `content/<папка раздела>/`.
- UI: экран разделов (акцент tertiary, счётчики «Разделы» и «Темы», 🔍 поиск), экран тем раздела, карточки.
  Поиск — `TheorySearch.kt` (логика + `TheorySearchTest`) и `SearchScreen.kt` (M3 SearchBar, выдача по разделам).
- Названия коротко: раздел ≤ 18 символов, тема ≤ 16 (контекст даёт раздел: «Подводные камни › Flow»).
  Проверяет `TheoryContentTest`.
- Баланс: в разделе 2–5 тем. Узкие детали реализации — только в «Для любознательных»; совсем редкое не берём вовсе.
- Android — отдельно: своя тема в «Лучших практиках» и «Подводных камнях»; в смешанных темах Android-карточки
  идут последними, `subtitle` начинается с «Android ·».
- Карточки ошибок — с парой `bad` / `good` («Плохо» / «Так лучше»), по 5 строк. Одну ошибку не повторять
  в «Лучших практиках» и «Подводных камнях».
- В строках кода карточек нет `$` (Kotlin подставит переменную) — пиши без шаблонов.
- Заголовок карточки — её id для прогресса чтения и отзывов: при переносе между темами не менять.
- У раздела и темы есть постоянный код `id` латиницей (`basics`, `cancellation`) — он уходит в отзывы; не менять.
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
- **На устройства сам не ставить**: владелец вызывает `/to-device` (телефон) или `/to-device emulator`, когда нужно.
  Для проверки UI скриншотом — ставить только на эмулятор.
- Устройства: эмулятор `Medium_Phone_API_37.0` (1 ядро — не показателен для параллелизма) и телефон Xiaomi.
- На Xiaomi установка требует подтверждения на экране телефона (таймер). При ошибке `INSTALL_FAILED_USER_RESTRICTED`
  попросить владельца нажать «Установить». Не удалять старую версию приложения, пока новая не установлена.
- UI-изменения проверять скриншотом на эмуляторе; при «быстрых» замерах помнить, что debug-сборка на эмуляторе медленная.

## Версия
- semver `0.MINOR.PATCH` в `app/build.gradle.kts` (`appVersion`), видна на главном экране.
- MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
- Каждое заметное для пользователя изменение — поднять версию и добавить строку в `CHANGELOG.md`.

## Отзывы и тестовая раздача
- Skill `read-feedback` — читать отзывы из Google-таблицы (docs/FEEDBACK.md).
- Skill `test-deploy` — release APK + описание версии в папку Google Диска (docs/DEPLOY.md).
  Деплой только по явной просьбе владельца, после поднятия версии и записи в CHANGELOG.
- Секреты — только в `local.properties` (не в git): `feedback.url`, `feedback.sheetUrl`, `deploy.url`, `release.*`.
  Ключ подписи — `~/.android/coroutines-lab-release.jks`, вне репозитория.

## Git
- Каждый логический шаг — отдельный коммит с понятным русским сообщением.
- Пушить в `origin` (github.com/shkurko-alexandr/coroutines-lab, приватный) **только когда владелец попросит**.
- Перед крупной переделкой (структура, модули, массовые переименования) — коротко показать план.
- Комитить только с подтверждением для возможности провести ревью изменений.

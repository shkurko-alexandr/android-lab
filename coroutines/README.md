# Coroutines Lab

Учебный проект для практического изучения **Kotlin Coroutines** и **Flow** в Android.
Каждый урок — экран с кнопками-сценариями и **живой визуализацией**: видно, какие корутины работают, на каких потоках, когда они приостановлены, отменены или упали.

## Быстрый старт

1. Открой папку проекта в Android Studio и дождись Gradle Sync.
2. Запусти конфигурацию `app` на эмуляторе или телефоне (minSdk 26).
3. Начни с раздела **Уроки** — урок 1 «Почему экран зависает». Потом — **На практике** (как применять, чинить и
   переводить проект) и **Справочник** (понятия и опыты со ссылкой на урок). Чек-лист тем — в [docs/ROADMAP.md](docs/ROADMAP.md).

Из терминала (используется JDK из Android Studio):
```bash
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:installDebug                 # собрать и установить приложение
./gradlew :experiments:testDebugUnitTest    # тесты к урокам (опыты lNN_*)
./gradlew testDebugUnitTest                 # все тесты проекта
./gradlew :playground:run -Pmain=playground.l02.L02_BuildersKt   # консольный пример урока 2
```

## Как устроен урок

```
modules/experiments/src/main/kotlin/shkurko/lab/coroutines/experiments/l02_builders/
    Builders.kt              ← что изучаем: логика, её проверяют тесты
    BuildersExperiments.kt   ← опыты для экрана
    BuildersSupport.kt       ← подставки (фейковый API) — смотреть не обязательно
    README.md           ← теория, порядок изучения, задания, вопросы для самопроверки
modules/experiments/src/test/kotlin/shkurko/lab/coroutines/experiments/l02_builders/
    BuildersLessonTest.kt
playground/src/main/kotlin/playground/l02/
    L02_Builders.kt     ← то же самое в консоли, без эмулятора (fun main)
```

Рекомендуемый цикл на каждый урок:
1. **Пройди** урок в приложении и прочитай README папки `lNN_*`, из которой его опыты.
2. **Предскажи**, что будет, по описанию сценария → **запусти** → **сравни** с таймлайном и логом.
3. **Прочитай код** сценария (он короткий) и логику.
4. **Запусти тесты** урока, поменяй ожидания и посмотри, как они падают.
5. **Сделай задания** из README и ответь на вопросы для самопроверки.

## Как читать экран урока

- **Таймлайн**: одна строка — одна корутина. Вложенность (`└`) повторяет дерево Job'ов.
  - толстая зелёная полоса — корутина выполняется и занимает поток;
  - тонкая серая — приостановлена (`delay`, `await`…), **поток свободен**;
  - оранжевая — поток **заблокирован** (`Thread.sleep`);
  - переключатель «Цвет по потокам» — полоса красится в цвет потока, видно переключения.
  - значки: `●` работает, `⊘` отменяется, `✓` завершилась, `✕` отменена, `💥` упала.
- **Лог** — выдвижная панель снизу: в свёрнутом виде видна последняя строка, потяни вверх — весь лог.
  Формат: `время_мс [поток] корутина: сообщение`.
- **Индикатор «main»** в углу — анимация на главном потоке. Замерла — main заблокирован.

Всё это рисует движок из модуля `:core-engine` (`Tracer` и экраны). Его изучать не обязательно: в коде уроков он выглядит как
`tracer.watch()` (показать корутину на таймлайне), `tracer.log(...)`, `tracer.pause(ms)` (это просто `delay`).

## Структура проекта

```
modules/
  experiments/             :experiments — опыты по темам (папки lNN_*), главное, что здесь изучать
    experiments/lNN_*/       код урока + README;  src/test — тесты к урокам
  theory/                  :theory-content — тексты карточек (content/*Topic.kt, по папке на раздел: basics,
                             coroutines, flow, practices, problems, testing, migration, tricky)
                             и список разделов CoroutinesTheory.kt
  core/
    core-engine/           :core-engine — «лабораторное оборудование», изучать не обязательно:
                             trace/ (Tracer), lesson/ (ExperimentTopic, ExperimentRunner), ui/ (таймлайн, лог,
                             экран урока), demo/ (фейковые API с задержками)
../lab-kit/                общие библиотеки всех курсов: design-system (тема M3), theory (экраны, поиск,
                             прогресс), theory-testing, feedback (отзывы, docs/setup/FEEDBACK.md),
                             shell (каркас приложения), updater (автообновление)
app/                       :app — Application, MainActivity (навигация), главный экран
playground/                консольные примеры к урокам (обычная JVM, без эмулятора)
docs/ROADMAP.md            план уроков, порядок изучения, чек-лист
docs/THEORY_PLAN.md        план раздела «На практике» (бывшая «Теория»)
```

Зависимости: `app → lessons → core-engine → design-system`, `app → theory-content → theory → design-system`,
`app → shell → theory, feedback, updater`.
«На практике» не зависит от уроков: названия уроков для ссылок «Урок N» передаёт ей `app` (`LessonCatalog`).

## Стек

Kotlin 2.2, kotlinx-coroutines 1.11, Jetpack Compose + Material 3 (используется минимально, только для UI-обвязки),
Lifecycle 2.11, WorkManager 2.11, тесты: JUnit 5 + kotlinx-coroutines-test + [Turbine](https://github.com/cashapp/turbine) 1.2.
Содержимое курса сверено с этими версиями — в приложении это карточка «Версии» в теме «О приложении»; меняешь
версию в `gradle/libs.versions.toml` — поправь обе.

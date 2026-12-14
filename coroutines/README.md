# Coroutines Lab

Учебный проект для практического изучения **Kotlin Coroutines** и **Flow** в Android.
Урок — лента из карточек и опытов: прочитал, предсказал, запустил. Опыт показывает **живой таймлайн**: какие корутины
работают, на каких потоках, когда они приостановлены, отменены или упали.

## Быстрый старт

1. Открой эту папку (`coroutines/`) в Android Studio и дождись Gradle Sync.
2. Запусти конфигурацию `app` на эмуляторе или телефоне (minSdk 26).
3. Начни с раздела **Уроки** — урок 1 «Почему экран зависает». Потом — **На практике** (как применять, чинить и
   переводить проект) и **Справочник** (понятия и опыты со ссылкой на урок).

Из терминала (используется JDK из Android Studio):
```bash
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:installDebug                 # собрать и установить приложение
./gradlew :experiments:testDebugUnitTest    # тесты опытов
./gradlew testDebugUnitTest                 # все тесты проекта
./gradlew :playground:run -Pmain=playground.builders.BuildersKt   # консольный пример темы
```

## Как устроены уроки и опыты

**Урок** — то, что видно в приложении: `modules/lessons/.../content/ModuleNLessons.kt`. Опыты он берёт из **тем** — папок
модуля `:experiments`. Какая тема в каких уроках — [docs/EXPERIMENT_TOPICS.md](docs/EXPERIMENT_TOPICS.md).

```
modules/experiments/src/main/kotlin/shkurko/lab/coroutines/experiments/builders/
    Builders.kt              ← что изучаем: логика, её проверяют тесты
    BuildersExperiments.kt   ← опыты для экрана
    BuildersSupport.kt       ← подставки (фейковый API) — смотреть не обязательно
    README.md                ← ключевые идеи, порядок изучения, задания, вопросы для самопроверки
modules/experiments/src/test/kotlin/shkurko/lab/coroutines/experiments/builders/
    BuildersTest.kt
playground/src/main/kotlin/playground/builders/
    Builders.kt              ← то же самое в консоли, без эмулятора (fun main)
```

Как заниматься:
1. **Пройди** урок в приложении: по описанию опыта **предскажи**, что будет, → **запусти** → **сравни** с таймлайном и логом.
2. **Прочитай** README темы, откуда его опыты, и код — он короткий.
3. **Запусти тесты** темы, поменяй ожидания и посмотри, как они падают.
4. **Сделай задания** из README и ответь на вопросы для самопроверки.

## Как читать экран урока

- **Код** — тело опыта из исходника: ровно то, что запустится по кнопке.
- **Таймлайн**: дорожка — корутина (в опытах про потоки — поток), вложенность повторяет дерево Job'ов.
  - сплошная полоса цвета потока — корутина работает на нём;
  - штриховка — **блокирует** поток (`Thread.sleep`);
  - пунктир — приостановлена (`delay`, `await`…), **поток свободен**;
  - точки — своё тело кончилось, ждёт детей;
  - значки: `✓` завершилась, `⊘` попросили отмениться, `✕` отменена, `💥` упала.
- **Лог** — строки опыта: `время_мс корутина: сообщение`; поток — только в опытах про потоки.
- **Пульс main** над таймлайном — точка бежит, пока главный поток рисует кадры. Замерла — main заблокирован.

Всё это рисует движок из модуля `:core-engine` (`Tracer` и экраны). Его изучать не обязательно: в коде опытов он выглядит как
`tracer.watch()` (показать корутину на таймлайне), `tracer.log(...)`, `tracer.pause(ms)` (это просто `delay`).

## Структура проекта

```
modules/
  experiments/             :experiments — опыты по темам, главное, что здесь изучать:
                             папка на тему — код, опыты, README; src/test — тесты
  lessons/                 :lessons — уроки (content/ModuleNLessons.kt) и справочник
  theory/                  :theory-content — карточки «На практике» (content/, папка на раздел)
  core/
    core-engine/           :core-engine — «лабораторное оборудование», изучать не обязательно:
                             запись событий корутин (trace/), запуск (run/), таймлайн и экраны (timeline/, ui/)
    code-extractor/        :code-extractor — при сборке вырезает код опытов для вкладки «Код»
app/                       :app — Application, MainActivity (маршруты курса), главный экран
playground/                консольные примеры к темам опытов (обычная JVM, без эмулятора)
../lab-kit/                общие библиотеки всех курсов: дизайн-система, теория, отзывы, каркас приложения, обновление
docs/EXPERIMENT_TOPICS.md  темы опытов и уроки, где они стоят
docs/LESSONS_PLAN.md       план уроков по модулям
docs/THEORY_PLAN.md        план раздела «На практике»
```

Зависимости: `app → lessons → experiments → core-engine → design-system`, `app → theory-content → theory → design-system`,
`app → shell → theory, feedback, updater`.
«На практике» не зависит от уроков: названия уроков для ссылок «Урок N» передаёт ей `app` (`LessonCatalog`).

## Стек

Kotlin 2.4, kotlinx-coroutines 1.11, Jetpack Compose + Material 3 (используется минимально, только для UI-обвязки),
Lifecycle 2.11, WorkManager 2.11, тесты: JUnit 5 + kotlinx-coroutines-test + [Turbine](https://github.com/cashapp/turbine) 1.2.
Содержимое курса сверено с этими версиями — в приложении это карточка «Версии» в теме «О приложении»; меняешь
версию в `gradle/libs.versions.toml` — поправь и карточку, и этот список.

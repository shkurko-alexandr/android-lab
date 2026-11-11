# Спеки: что задумано

Здесь — **намерения**: как должна вести себя каждая возможность приложения, нумерованными правилами.
Код отвечает на «как», спека — на «что и зачем», тесты — доказательство, что одно совпадает с другим.

- Правило — одна строка поведения, которое видит человек: «Продолжить ведёт на дальнюю открытую карточку».
- У правила — где оно проверяется: тест (`TheoryTopicReaderTest`) или «вручную» (скриншот, жест).
- «Решения» — что пробовали и почему отказались. Такие истории не пишем в комментарии кода:
  код меняется, а комментарий-история остаётся и вводит в заблуждение.
- Меняешь поведение — правишь спеку **в том же коммите**. Нашёл расхождение — это баг кода или спеки, не оставляй.

| Спека | О чём |
|---|---|
| [theory-reading.md](theory-reading.md) | Чтение темы: страницы, тапы, «прочитано», «Продолжить», следующая тема |
| [feedback.md](feedback.md) | Отзывы о карточках: шторка, черновики, отправка, очередь |
| [updates.md](updates.md) | Автообновление с сервера обновлений |
| [home.md](home.md) | Главный экран и навигация |
| [experiments.md](experiments.md) | Опыты CRL: темы, страницы опытов, вкладки, пульс main |
| [lessons.md](lessons.md) | Уроки CRL: лента из карточек и опытов — главный раздел курса |
| [reference.md](reference.md) | Справочник CRL: понятия и опыты из уроков, каверзные вопросы, «О приложении» |

## Термины
Одно понятие — одно имя в UI, спеках и коде. Новое понятие — сначала строка здесь. Имена не отличаются одной
буквой (`…TopicScreen` / `…TopicsScreen`): экран называется по тому, что перечисляет.

| В приложении | В коде | Что это | Прежнее имя |
|---|---|---|---|
| Теория | `kit.theory`, префикс `Theory…`; имя раздела — `Theory.title` | каркас: идеи и устройство | — |
| На практике | `coroutinesTheory` (`Theory(title = "На практике")`) | теория CRL: практики, ошибки, отладка, миграция, каверзные вопросы | «Теория» CRL |
| Справочник | `ReferenceScreen`, `ReferenceRoutes`, `conceptIndex`, `experimentEntries` (`:lessons`) | понятия и опыты уроков со ссылкой на урок ([reference.md](reference.md)) | — |
| раздел теории | `TheoryPart`, `TheoryPartsScreen` | группа тем («Корутины», «Flow») | `PartsScreen` |
| тема теории | `TheoryTopic`, `TheoryTopicsScreen` (темы раздела), `TheoryTopicReader` | карточки одной темы | `TopicsScreen`, `TopicReader` |
| карточка | `Card`, `TheoryCardsScreen` (карточки темы) | экран теории | `CardsScreen` |
| Опыты | `core.engine` (движок), модуль `:experiments` (опыты курса), префикс `Experiment…` | закрепление: код и его работа на таймлайне | Practice |
| тема опытов | `ExperimentTopic`, `ExperimentTopicsScreen` (список тем), `ExperimentTopicReader` | опыты одной темы; номер = номер урока | `Lesson`, `LessonsScreen`, `PracticeReader` |
| опыт | `Experiment`, `ExperimentsScreen` (опыты темы) | страница: код, таймлайн, лог | `Scenario`, `LessonScreen` |
| шаг | `ExperimentStep`, `steps`, `Experiment.STEPS_MAX` | одно нажатие кнопки опыта | `ExperimentAction`, «действие» |
| «Где посмотреть вживую» | `ExperimentTopicLink`, `experimentTopic(N, focus)` / `lessonLink(N, focus)`, поле карточки `experiments`, `TheoryLinks` | ссылка с карточки на тему опытов N или урок N | `experimentTopic(N, focus)` |
| — | урок: папка `experiments/lNN_*` (модуль `:experiments`) | единица репозитория: README, логика, тесты, playground, опыты | — |
| Уроки | модуль `:lessons` (`model`, `content`, `ui`): `Lesson`, `LessonStep`, `LessonFeedScreen`; `LessonFeed`, `TopicKind.Lesson` | лента урока N: свои карточки, карточки теории и опыты любых тем ([lessons.md](lessons.md)) | — |
| утверждение | `Claim`, `Lesson.claims`, `LessonStep.serves`, `StepRole` | проверяемая мысль урока и роль шага для неё: объяснение, показ, перенос ([METHOD.md](../content/METHOD.md)) | — |
| конфиг курса | `CourseConfig`, `RemoteConfig` (`lab-kit/config`), `config.json` | параметры на Диске, которые читают и раздаваемые версии ([updates.md](updates.md)) | — |
| модуль (уроков) | `LessonModule`, `lessonModules`, `LessonModulesScreen`, `LessonModuleScreen`, `Route.LessonModule` | уроки на одну большую тему, как раздел теории; номер с 0 | — |

«Урок» в UI — урок раздела «Уроки» (и ссылки «Урок N» на него с карточек «На практике»). В остальном коде
«урок» — про папку `lNN_*`, её опыты — тема опытов N. Прежние имена `Lesson…` у темы опытов не возвращаем. «Практикой» опыты не называем:
слово обещает писать код руками. «На практике» — другое: раздел о применении в проекте (решение владельца, 2026-11-05). Колонки таблицы отзывов (`part`, `topic`) — данные, их имена не меняются.

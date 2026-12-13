---
name: test-deploy
description: Тестовый деплой курса (Coroutines Lab или Compose Lab) — собрать подписанный release APK и выложить на сервер обновлений (папка Google Диска) как <курс>-lab-latest.apk с описанием версии из CHANGELOG и метаданными автообновления (debug-сборка — по флагу). Использовать, когда владелец просит «задеплой», «выложи apk», «тестовый деплой», «раздай новую версию».
---

# Тестовый деплой

Скрипт собирает `:app:assembleRelease` (подпись — `release.*` в `<курс>/local.properties`) и через Apps Script
(`deploy.url` в `<курс>/local.properties`, настройка и раскладка папок — `docs/setup/DEPLOY.md`) кладёт на Диск:
- в `courses/<курс>` (`config.updates.release`): `<курс>-lab-latest.apk`, `.md` — версия, дата, коммит,
  «что нового» из `CHANGELOG.md` и вся история, `.update` — для автообновления (`docs/product/specs/updates.md`);
- в `data/<курс>/debug` (`config.updates.debug`): `<курс>-lab-latest-debug.apk` и его `.update` — только с `--with-debug`
  или `--debug-only`, когда владелец просит debug: лишний APK удлиняет деплой вдвое. Без флага там остаётся прежняя сборка.

После выкладки скрипт ставит git-тег `<курс>/vX.Y.Z` на текущий коммит и пушит его вместе с веткой. Если такой тег уже стоит
на другом коммите — откажется: значит, версию забыли поднять.

## Перед деплоем — проверить

1. **Версия поднята**: `appVersion` в `<курс>/app/build.gradle.kts` новее выложенной, а в `<курс>/CHANGELOG.md` есть раздел `## <версия>`.
   Нет — предложить владельцу номер (PATCH — мелочи, MINOR — новые возможности) и текст для CHANGELOG, дождаться ответа.
2. **Всё закоммичено** (скрипт без `--allow-dirty` откажется), тесты зелёные:
   `./gradlew spotlessCheck testDebugUnitTest` (JAVA_HOME — см. CLAUDE.md).
3. Деплой — действие наружу (знакомые получат файл): запускать, только когда владелец явно попросил.

## Запуск

```bash
python3 .claude/skills/test-deploy/deploy.py            # собрать и выложить Coroutines Lab
python3 .claude/skills/test-deploy/deploy.py --course compose   # то же для Compose Lab
python3 .claude/skills/test-deploy/deploy.py --with-debug  # ещё и debug для телефона владельца
python3 .claude/skills/test-deploy/deploy.py --dry-run  # только собрать в build/deploy/, посмотреть .md
python3 .claude/skills/test-deploy/deploy.py --course compose --debug-only  # только debug для телефона владельца
python3 .claude/skills/test-deploy/deploy.py --config  # только config.json курса (без сборки), --dry-run — показать
```

После — сообщить владельцу версию, коммит, ссылки на файлы и время загрузки из вывода.

## Если что-то не так
- «нет deploy.url» / «не JSON» / «не знает folderId» — шаги из `docs/setup/DEPLOY.md` (доступ «Все», новая версия
  развёртывания).
- APK не ставится поверх старого — у старого другая подпись (debug-сборка). Удаление стирает прогресс и очередь
  отзывов: только с согласия владельца, а на его телефоне — только debug-сборки (`--debug-only`).
- Ключ подписи — `~/.android/android-lab-release.jks`; потерять его нельзя (см. `docs/setup/DEPLOY.md`).

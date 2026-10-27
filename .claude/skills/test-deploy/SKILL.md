---
name: test-deploy
description: Тестовый деплой курса (Coroutines Lab или Compose Lab) — собрать подписанный release APK и выложить на сервер обновлений (папка Google Диска) как <курс>-lab-latest.apk с описанием версии из CHANGELOG, debug-сборкой и метаданными автообновления. Использовать, когда владелец просит «задеплой», «выложи apk», «тестовый деплой», «раздай новую версию».
---

# Тестовый деплой

Скрипт собирает `:app:assembleRelease` (подпись — `release.*` в `<курс>/local.properties`) и через Apps Script
(`deploy.url` в `<курс>/local.properties`, настройка — `docs/DEPLOY.md`) кладёт в общую папку Диска:
- `<курс>-lab-latest.apk` (`coroutines-lab-latest.apk`, `compose-lab-latest.apk`);
- `<курс>-lab-latest.md` — версия, дата, коммит, «что нового» из `CHANGELOG.md` и вся история;
- `<курс>-lab-latest-debug.apk` и файлы `.update` — для автообновления (`docs/specs/updates.md`).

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
python3 .claude/skills/test-deploy/deploy.py --dry-run  # только собрать в build/deploy/, посмотреть .md
python3 .claude/skills/test-deploy/deploy.py --course compose --debug-only  # только debug для телефона владельца
```

После — сообщить владельцу версию, коммит и ссылки на файлы из вывода.

## Если что-то не так
- «нет deploy.url» / «не JSON» — шаги из `docs/DEPLOY.md` (доступ «Все», новая версия развёртывания).
- APK не ставится поверх старого — у старого другая подпись (debug-сборка). Удаление стирает прогресс и очередь
  отзывов: только с согласия владельца, а на его телефоне — только debug-сборки (`--debug-only`).
- Ключ подписи — `~/.android/android-lab-release.jks`; потерять его нельзя (см. `docs/DEPLOY.md`).

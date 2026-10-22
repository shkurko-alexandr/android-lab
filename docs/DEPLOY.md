# Тестовая раздача: APK в Google Диск

Релизный APK и файл с описанием версии кладутся в общую папку Google Диска — знакомые скачивают оттуда.
Загружает отдельный маленький Apps Script: он работает от имени владельца, поэтому входить в Google из терминала
не нужно. Запускает всё skill `test-deploy` (`.claude/skills/test-deploy/deploy.py`).

В папке после деплоя:
- `<курс>-lab-latest.apk` (`coroutines-lab-latest.apk`, `compose-lab-latest.apk`) — последняя версия курса
  (прежняя уходит в корзину Диска);
- `<курс>-lab-latest.md` — версия, дата, коммит и изменения из `<курс>/CHANGELOG.md`;
- `<курс>-lab-latest-debug.apk` — та же версия в debug-сборке, для телефона владельца (подпись debug-ключом
  этого Mac: release поверх debug не встанет, и наоборот);
- `<курс>-lab-latest.update` и `<курс>-lab-latest-debug.update` — метаданные для автообновления.

## Автообновление
Приложение само проверяет папку курса (модуль `lab-kit/updater`): при старте — не чаще раза в час,
вручную — тап по версии на главном экране. Release-сборка следит за `.update` release, debug — за debug.
- `.update` — строки `version`, `buildTime` (секунды), `buildNumber` (число коммитов — номер сборки на главном
  экране), `commit`, `sha256`, `apk`. Обновление есть, если
  `buildTime` в файле больше, чем в установленной сборке (`BuildConfig.BUILD_TIME`, его передают
  `deploy.py` и `install.sh` через `-Plab.buildTime`).
- Папку приложение читает без ключей: список — `drive.google.com/embeddedfolderview?id=<папка>`, файл —
  `drive.usercontent.google.com/download?id=<файл>&export=download&confirm=t` (`confirm=t` пропускает
  предупреждение «не удалось проверить на вирусы», которое Диск показывает для APK). Папка должна быть открыта
  «всем, у кого есть ссылка» на чтение.
- id папки — `update.folder` в `<курс>/local.properties`; нет — автообновление выключено.
- Скачанный APK сверяется с `sha256`, затем система спрашивает установку; при первом обновлении Android
  попросит разрешить «Установку из этого источника».
- Play Protect может показать «App scan recommended» (приложения нет в Play): «More details» →
  «Install without scanning». Если закрыть этот диалог, установка отменится (`INSTALL_FAILED_VERIFICATION_FAILURE`).

`deploy.py --debug-only` выкладывает только debug-сборку и её `.update` — без CHANGELOG, новой версии и тега.
Это для работы «без кабеля»: телефон владельца подхватит сборку при старте или по тапу на версию.

В git после деплоя появляется тег `<курс>/vX.Y.Z` на выложенном коммите:
`git log coroutines/v0.14.0..coroutines/v0.15.0` — что вошло в версию (до 0.13.0 включительно теги — `vX.Y.Z`).
У каждого курса своя папка Диска и свой скрипт (код один, разный только `FOLDER_ID`):
`deploy.url` — в `local.properties` курса, `deploy.py --course <курс>` берёт его оттуда.

## Настройка (один раз)

1. Открой https://script.google.com → **Новый проект**, назови «<Курс> Lab — deploy» (на каждый курс — свой).
2. Вставь код ниже, в `FOLDER_ID` — id папки курса (часть ссылки после `/folders/`), сохрани.
3. **Начать развёртывание → Новое развёртывание → Веб-приложение**: выполнять от имени **меня**, доступ — **Все**.
   Разреши доступ к Диску («непроверенное приложение» → «Дополнительно» → «Перейти»).
4. URL `…/exec` добавь в `<курс>/local.properties`: `deploy.url=https://script.google.com/macros/s/…/exec`.

Адрес этого скрипта знает только этот Mac (`local.properties` не в git, в приложение он не попадает),
поэтому подменить APK в папке никто другой не сможет. Не путать со скриптом отзывов — у того адрес зашит в APK.

```js
const FOLDER_ID = 'ID_ПАПКИ';

// POST {files: [{name, mimeType, base64}]} → файлы в папке; одноимённые прежние — в корзину
function doPost(e) {
  const files = JSON.parse(e.postData.contents).files;
  const folder = DriveApp.getFolderById(FOLDER_ID);
  const saved = files.map(f => {
    const old = folder.getFilesByName(f.name);
    while (old.hasNext()) old.next().setTrashed(true);
    const blob = Utilities.newBlob(Utilities.base64Decode(f.base64), f.mimeType, f.name);
    return { name: f.name, url: folder.createFile(blob).getUrl() };
  });
  return ContentService.createTextOutput(JSON.stringify({ ok: true, files: saved }))
    .setMimeType(ContentService.MimeType.JSON);
}
```

## Подпись

Release-сборка подписана ключом `~/.android/android-lab-release.jks` (пароли — `release.*` в `local.properties`), один на все курсы.
До CRL 0.14.0 был другой ключ (`coroutines-lab-release-old.jks`): старую версию CRL перед 0.14.0 нужно удалить.
**Сохрани копию ключа и паролей**: без них новые версии не встанут поверх уже установленных у знакомых.

APK с другой подписью (например, debug-сборка из Android Studio) поверх релизной не установится —
сначала удалить приложение (прогресс чтения при этом пропадёт).

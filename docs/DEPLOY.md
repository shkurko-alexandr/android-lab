# Тестовая раздача: APK в Google Диск

Релизный APK и файл с описанием версии кладутся в общую папку Google Диска — знакомые скачивают оттуда.
Загружает отдельный маленький Apps Script: он работает от имени владельца, поэтому входить в Google из терминала
не нужно. Запускает всё skill `test-deploy` (`.claude/skills/test-deploy/deploy.py`).

Раскладка Диска (папки открыты «всем, у кого есть ссылка» на чтение):
```
courses/<курс>/   для знакомых — ссылка из README
  <курс>-lab-latest.apk       последняя версия (coroutines-lab-latest.apk; прежняя уходит в корзину Диска)
  <курс>-lab-latest.md        версия, дата, коммит и изменения из <курс>/CHANGELOG.md
  <курс>-lab-latest.update    метаданные автообновления release-сборки
data/<курс>/config/config.json   конфиг курса: откуда приложение берёт обновления
data/<курс>/debug/            та же версия в debug-сборке, для телефона владельца (подпись debug-ключом
  <курс>-lab-latest-debug.apk этого Mac: release поверх debug не встанет, и наоборот)
  <курс>-lab-latest-debug.update
data/<курс>/feedback/         таблица отзывов (docs/FEEDBACK.md; перенос в папку адрес скрипта не меняет)
```
Id папок — в `<курс>/local.properties`: `config.folder` (зашит в APK), `config.updates.release` → `courses/<курс>`,
`config.updates.debug` → `data/<курс>/debug`. Без `config.updates.*` обе сборки уходят в `update.folder`.

## Конфиг курса
`config.json` читают и уже раздаваемые версии — так их можно перенаправить, не выпуская новую сборку.
Что в нём и как приложение его ищет — [specs/updates.md](specs/updates.md), «Конфиг курса».
Поменять: поправить `config.*` в `local.properties` и `deploy.py --course <курс> --config` (`--dry-run` — только
показать JSON). Приложения подхватят его при следующей проверке обновлений.

Переезд версий без конфига (они знают только `update.folder`): первый деплой версии с конфигом —
`deploy.py --legacy-folder`, он дублирует сборки в `update.folder`. Когда все обновились, старую папку можно удалить.

## Автообновление
Как приложение находит и ставит обновление — [specs/updates.md](specs/updates.md).

`deploy.py --debug-only` выкладывает только debug-сборку и её `.update` — без CHANGELOG, новой версии и тега.
Это для работы «без кабеля»: телефон владельца подхватит сборку при старте или по тапу на версию.

В git после деплоя появляется тег `<курс>/vX.Y.Z` на выложенном коммите:
`git log coroutines/v0.14.0..coroutines/v0.15.0` — что вошло в версию (до 0.13.0 включительно теги — `vX.Y.Z`).
Скрипт кладёт файлы в папку, которую называет `deploy.py` (`folderId`), поэтому он один на все курсы:
`deploy.url` — в `local.properties` каждого курса, `deploy.py --course <курс>` берёт его оттуда.

## Настройка (один раз)

1. Открой https://script.google.com → **Новый проект**, назови «Android Lab — deploy» (один на все курсы).
2. Вставь код ниже, в `PERMISSIONS_FOLDER_ID` — id папки с `permissions.json` (часть ссылки после `/folders/`),
   сохрани.
3. **Начать развёртывание → Новое развёртывание → Веб-приложение**: выполнять от имени **меня**, доступ — **Все**.
   Разреши доступ к Диску («непроверенное приложение» → «Дополнительно» → «Перейти»).
4. URL `…/exec` добавь в `local.properties` каждого курса: `deploy.url=https://script.google.com/macros/s/…/exec`.

**Правишь код — разверни новую версию**: «Управление развёртываниями» → карандаш → «Версия: **Новая версия**» →
«Развернуть». Без этого по `…/exec` отвечает прежний код, адрес не меняется. Проверить:
`curl -sL -H 'Content-Type: application/json' -d '{"folderId":"probe","files":[]}' <deploy.url>` —
ответ `{"ok":false,"error":"Папка probe …"}`.

Адрес скрипта знает только этот Mac (`local.properties` не в git, в приложение он не попадает).
Не путать со скриптом отзывов — у того адрес зашит в APK.

### Что скрипту разрешено — `permissions.json`
Скрипт работает от имени владельца и мог бы писать в любую папку Диска. Поэтому кладёт файлы только в папки из
`folders` (id → примечание, какая это папка; скрипт смотрит только на id) и только с именами по маскам из `files` (`*` — любые символы); одноимённые прежние файлы уходят в корзину —
значит, удалить он может тоже только такие. Не прошла проверку хоть одна часть запроса — не пишет ничего.
```json
{
  "folders": {
    "<id>": "courses/coroutines",
    "<id>": "data/coroutines/debug",
    "<id>": "data/coroutines/config"
  },
  "files": ["*-lab-latest.apk", "*-lab-latest.md", "*-lab-latest.update",
            "*-lab-latest-debug.apk", "*-lab-latest-debug.update", "config.json"]
}
```
- Лежит в своей папке, **закрытой** (скрипт читает её от имени владельца) и **не из `folders`**: иначе тот, кто
  узнал адрес, переписал бы правила. В git его нет.
- Новая папка курса — дописать её id с примечанием в `folders`, перезагрузить файл (в папке должен остаться один `permissions.json`).
  Код скрипта при этом не меняется.

```js
const PERMISSIONS_FOLDER_ID = 'ID_ПАПКИ_С_PERMISSIONS';

// POST {folderId, files: [{name, mimeType, base64}]} → файлы в папке; одноимённые прежние — в корзину.
// folderId в ответе: deploy.py по нему видит, что развёрнута эта версия, а не старая с одной папкой.
function doPost(e) {
  try {
    const body = JSON.parse(e.postData.contents);
    const denied = check(permissions(), body);
    if (denied) return reply({ ok: false, error: denied });
    const folder = DriveApp.getFolderById(body.folderId);
    const saved = body.files.map(f => {
      const old = folder.getFilesByName(f.name);
      while (old.hasNext()) old.next().setTrashed(true);
      const blob = Utilities.newBlob(Utilities.base64Decode(f.base64), f.mimeType, f.name);
      return { name: f.name, url: folder.createFile(blob).getUrl() };
    });
    return reply({ ok: true, folderId: body.folderId, files: saved });
  } catch (err) {
    return reply({ ok: false, error: String(err) });
  }
}

// правила — permissions.json в закрытой папке PERMISSIONS_FOLDER_ID
function permissions() {
  const files = DriveApp.getFolderById(PERMISSIONS_FOLDER_ID).getFilesByName('permissions.json');
  if (!files.hasNext()) throw new Error('Нет permissions.json в папке правил');
  return JSON.parse(files.next().getBlob().getDataAsString());
}

// весь запрос проверяется до записи: null — можно, иначе — что нельзя
function check(rules, body) {
  // folders — {id: примечание}: решает только id
  if (!Object.prototype.hasOwnProperty.call(rules.folders || {}, body.folderId)) {
    return 'Папка ' + body.folderId + ' не разрешена в permissions.json';
  }
  const names = (body.files || []).map(f => String(f.name));
  const bad = names.filter(name => !(rules.files || []).some(mask => matches(mask, name)));
  return bad.length ? 'Имена не разрешены в permissions.json: ' + bad.join(', ') : null;
}

// маска с * — как в шелле: «*-lab-latest.apk»; остальные символы — буквально
function matches(mask, name) {
  const pattern = mask.split('*').map(part => part.replace(/[.+?^${}()|[\]\\\/]/g, '\\$&')).join('.*');
  return new RegExp('^' + pattern + '$').test(name);
}

function reply(value) {
  return ContentService.createTextOutput(JSON.stringify(value)).setMimeType(ContentService.MimeType.JSON);
}
```

## Секреты
Только в `<курс>/local.properties` (не в git): `feedback.url`, `feedback.sheetUrl`, `deploy.url`, `config.*`,
`update.folder`, `release.*`. Ключи — группами по первой части имени (`sdk`, `feedback`, `deploy`, `config`, `update`,
`release`), группы разделены пустой строкой. У каждого курса свои `feedback.*`, `deploy.*` и `config.*`, `release.*` — общий.

## Подпись

Release-сборка подписана ключом `~/.android/android-lab-release.jks` (с 2026-10-21, «Android Lab»; пароли — `release.*`
в `local.properties`), один на все курсы.
До Coroutines Lab 0.14.0 был другой ключ (`coroutines-lab-release-old.jks`): старую версию перед 0.14.0 нужно удалить.
**Сохрани копию ключа и паролей**: без них новые версии не встанут поверх уже установленных у знакомых.

APK с другой подписью (например, debug-сборка из Android Studio) поверх релизной не установится —
сначала удалить приложение (прогресс чтения при этом пропадёт).

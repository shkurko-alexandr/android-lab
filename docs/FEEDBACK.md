# Отзывы по карточкам → Google-таблица

Приложение сохраняет отзывы в телефоне и отправляет их в Google-таблицу через веб-приложение Apps Script.
Сервер не нужен. Если Google недоступен, отзывы ждут в очереди; их можно выгрузить файлом
(«Теория» → «Отправить отзывы файлом») — формат тот же.


У каждого курса своя таблица и свой скрипт (шаги ниже — на курс): адреса — в `<курс>/local.properties`,
читать — `read_feedback.py --course <курс>`. Так отзывы курсов не смешиваются, а колонки и скрипт одинаковые.

## Настройка (один раз, ~5 минут)

1. Создай Google-таблицу, например «Coroutines Lab — отзывы».
2. В таблице: **Расширения → Apps Script**. Удали пример и вставь код ниже, сохрани.
3. **Начать развёртывание → Новое развёртывание**, тип — **Веб-приложение**:
   - «Выполнять от имени» — **меня**;
   - «Кто имеет доступ» — **Все** (иначе телефоны знакомых без входа в твой аккаунт не смогут писать).
4. Разреши доступ к таблице. Google предупредит про «непроверенное приложение» →
   «Дополнительно» → «Перейти» — это твой собственный скрипт.
5. Скопируй URL вида `https://script.google.com/macros/s/…/exec` и добавь в `<курс>/local.properties` (`coroutines/` или `compose/`):
   ```
   feedback.url=https://script.google.com/macros/s/…/exec
   ```
   `local.properties` не попадает в git. Пересобери и установи приложение.

Изменил код скрипта — сделай **Управление развёртываниями → Изменить → Новая версия**, иначе работает старая.

## Код Apps Script

Отзывы пишутся **на лист минорной версии**: `0.14.0`, `0.14.1`… → лист `0.14.X`. Листа нет — скрипт создаёт его
с заголовками из полей отзыва. Новая версия приложения с другим набором колонок начинает новый лист и не портит
старые данные. Внутри листа значения пишутся по заголовкам, а не по порядку; поле без столбца скрипт добавит справа.

```js
function doPost(e) {
  const lock = LockService.getScriptLock(); // два отзыва одновременно не перепишут одну строку
  lock.waitLock(10000);
  try {
    const p = e.parameter;
    // 0.14.2 → лист «0.14.X»: все патчи минорной версии — вместе
    const version = String(p.appVersion || '').split('.');
    const name = version.length >= 2 ? version[0] + '.' + version[1] + '.X' : 'без версии';
    const book = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = book.getSheetByName(name) || book.insertSheet(name, 0);

    let header = sheet.getLastColumn() > 0
      ? sheet.getRange(1, 1, 1, sheet.getLastColumn()).getValues()[0].map(String)
      : [];
    // порядок колонок присылает приложение (_columns): в e.parameter порядок полей теряется
    const order = String(p._columns || '').split(',').filter(k => k);
    const fields = order.concat(Object.keys(p).filter(k => order.indexOf(k) < 0 && k !== '_columns'));
    // полей, которых нет в заголовке (новый лист или новая колонка), — дописать справа
    const missing = fields.filter(k => header.indexOf(k) < 0);
    if (missing.length) {
      sheet.getRange(1, header.length + 1, 1, missing.length).setValues([missing]);
      header = header.concat(missing);
    }
    // «'» в начале — всё как обычный текст: версия «0.11.1» не станет датой, «=СУММ(…)» — формулой
    sheet.appendRow(header.map(h => p[h] === undefined ? '' : "'" + String(p[h])));
    return ContentService.createTextOutput('ok');
  } finally {
    lock.releaseLock();
  }
}
```

Новый лист ставится первым (`insertSheet(name, 0)`) — свежие отзывы видны сразу при открытии таблицы.
Порядок колонок на новом листе — `Feedback.COLUMNS`: приложение присылает его служебным полем `_columns`.

## Чтение отзывов (для Claude, skill `read-feedback`)

Таблица открыта по ссылке на чтение — так Claude скачивает её CSV-выгрузкой, без изменений в скрипте.

1. В таблице: **Настройки доступа → Все, у кого есть ссылка → Читатель**.
2. Ссылку на таблицу добавь в `<курс>/local.properties`:
   ```
   feedback.sheetUrl=https://docs.google.com/spreadsheets/d/…/edit
   ```
3. Проверить: `python3 .claude/skills/read-feedback/read_feedback.py` — читает лист текущей версии курса,
   другой лист — `--sheet 0.13.X`.

Ссылку на таблицу знает только тот, кому ты её дал: в приложении зашит адрес скрипта, а не таблицы.

## Что в таблице

| Колонка | Что это |
|---|---|
| timestamp | время отзыва (UTC) |
| appVersion | версия приложения |
| user, installId | имя (если ввели) и случайный id установки |
| device, android | модель телефона и версия Android |
| part, topic, cardId | коды раздела (`basics`), темы (`cancellation`) и карточки (`launch-vs-async`); раньше — названия |
| comment | комментарий |
| cardText | текст карточки в момент отзыва (с 0.12.0): карточку могли переписать, а отзыв о старом тексте |
| textRating, analogyRating, codeRating | оценки 1–5 текста, аналогии и кода, каждая по желанию; пусто — не оценили или кода нет |

Строка с `user = review` и `comment = last review` — не отзыв, а отметка Claude «разобрано до сюда»
(`read_feedback.py --mark`). Следующий разбор берёт только строки ниже неё.

Проверить без приложения:
```bash
curl -L -d "user=Claude&cardId=test&textRating=5&comment=hello" "https://script.google.com/macros/s/…/exec"
```

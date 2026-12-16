# Отзывы по карточкам → Google-таблица

Приложение сохраняет отзывы в телефоне и отправляет их в Google-таблицу через веб-приложение Apps Script.
Сервер не нужен. Если Google недоступен, отзывы ждут в очереди
и уходят, когда появится связь. Адрес таблицы не задан — очередь только копится; достать её можно лишь
через `run-as` (`files/feedback_outbox.csv`, все отзывы — `files/feedback_history.csv`), формат — как в таблице.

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

**Два листа: `inbox` и `archive`.** Скрипт пишет отзывы на `inbox` — там всегда только неразобранное.
Приложение шлёт очередь пачкой (`_action=batch`): `_rows` — JSON-массив строк, каждая — значения в порядке `_columns`.
Скрипт отвечает `batch:N` — сколько строк получил; другой ответ приложение считает неудачей и пачку оставляет в очереди.
Строку, которая уже есть на `inbox` (тот же `timestamp|installId`), скрипт пропускает: ответ мог потеряться после
записи, и повтор не даст дубля. Сборки до пачек шлют по отзыву без `_action` — скрипт принимает и их.
**Скрипт обновить в обеих таблицах до установки сборки с пачками**: старый скрипт на пачку пишет пустую строку
и отвечает `ok`, очередь не уходит.
Вид отзыва (`kind`) и версия — колонки, а не листы. После разбора `read_feedback.py --archive` переносит
показанные строки на `archive` (служебное поле `_action=archive`, ключи строк — `timestamp|installId`).
Значения пишутся по заголовкам, а не по порядку; поле без столбца скрипт добавит справа — новое поле отзыва
не требует правки скрипта. Порядок колонок нового листа присылает приложение (`_columns` = `Feedback.COLUMNS`).
Поля на `_` в таблицу не пишутся.

```js
const INBOX = 'inbox';
const ARCHIVE = 'archive';

function doPost(e) {
  const lock = LockService.getScriptLock(); // два запроса одновременно не перепишут одну строку
  lock.waitLock(10000);
  try {
    const p = e.parameter;
    // порядок колонок присылает приложение (_columns): в e.parameter порядок полей теряется
    const order = String(p._columns || '').split(',').filter(k => k);
    if (p._action === 'archive') return text(archive(JSON.parse(p.keys || '[]')));
    if (p._action === 'batch') return text(batch(order, JSON.parse(p._rows || '[]')));
    const fields = order.concat(Object.keys(p).filter(k => order.indexOf(k) < 0)).filter(k => k.charAt(0) !== '_');
    append(sheet(INBOX, 0), [p], fields);
    return text('ok');
  } finally {
    lock.releaseLock();
  }
}

/** Пачка отзывов: строки — массивы значений в порядке columns. Уже записанное пропускаем. Ответ — сколько получено. */
function batch(columns, rows) {
  const inbox = sheet(INBOX, 0);
  const seen = new Set(read(inbox).rows.map(key));
  const fresh = rows
    .map(v => columns.reduce((row, c, i) => { row[c] = v[i]; return row; }, {}))
    .filter(row => !seen.has(key(row)));
  append(inbox, fresh, columns);
  return 'batch:' + rows.length;
}

function key(row) {
  return row.timestamp + '|' + row.installId;
}

/** Перенести строки inbox с ключами keys («timestamp|installId») на archive. Ответ — сколько перенесено. */
function archive(keys) {
  const inbox = sheet(INBOX, 0);
  const table = read(inbox);
  const wanted = new Set(keys);
  const picked = [];
  table.rows.forEach((row, i) => { if (wanted.has(key(row))) picked.push(i); });
  // сначала копия, потом удаление: сбой посередине даст дубль в архиве, а не потерю отзыва
  append(sheet(ARCHIVE), picked.map(i => table.rows[i]), table.header);
  // удаляем снизу вверх подряд идущими кусками: номера строк выше не сдвигаются
  for (let j = picked.length - 1; j >= 0;) {
    let k = j;
    while (k > 0 && picked[k - 1] === picked[k] - 1) k--;
    inbox.deleteRows(picked[k] + 2, j - k + 1); // +2: строка 1 — заголовок, строки листа считаются с 1
    j = k - 1;
  }
  return String(picked.length);
}

/** Лист по имени; нет — создать: на месте index или последним. */
function sheet(name, index) {
  const book = SpreadsheetApp.getActiveSpreadsheet();
  return book.getSheetByName(name) || book.insertSheet(name, index === undefined ? book.getSheets().length : index);
}

/** Заголовок и строки листа объектами «колонка → значение». */
function read(s) {
  if (s.getLastRow() === 0) return { header: [], rows: [] };
  const values = s.getDataRange().getDisplayValues();
  const header = values[0].map(String);
  const rows = values.slice(1).map(v => header.reduce((row, h, i) => { row[h] = v[i]; return row; }, {}));
  return { header: header, rows: rows };
}

/** Дописать строки по заголовкам листа; полей, которых в заголовке нет, — добавить справа. */
function append(s, rows, fields) {
  let header = s.getLastColumn() > 0 ? s.getRange(1, 1, 1, s.getLastColumn()).getValues()[0].map(String) : [];
  const missing = fields.filter(k => k && header.indexOf(k) < 0);
  if (missing.length) {
    s.getRange(1, header.length + 1, 1, missing.length).setValues([missing]);
    header = header.concat(missing);
  }
  if (!rows.length) return;
  // «'» в начале — всё как обычный текст: версия «0.11.1» не станет датой, «=СУММ(…)» — формулой
  const values = rows.map(r => header.map(h => r[h] === undefined || r[h] === '' ? '' : "'" + String(r[h])));
  s.getRange(s.getLastRow() + 1, 1, values.length, header.length).setValues(values);
}

function text(s) {
  return ContentService.createTextOutput(s);
}
```

`inbox` стоит первым листом — свежие отзывы видны сразу при открытии таблицы.

## Чтение отзывов (для Claude, skill `read-feedback`)

Таблица открыта по ссылке на чтение — так Claude скачивает её CSV-выгрузкой, без изменений в скрипте.

1. В таблице: **Настройки доступа → Все, у кого есть ссылка → Читатель**.
2. Ссылку на таблицу добавь в `<курс>/local.properties`:
   ```
   feedback.sheetUrl=https://docs.google.com/spreadsheets/d/…/edit
   ```
3. Проверить: `python3 .claude/skills/read-feedback/read_feedback.py` — читает `inbox`, архив — `--sheet archive`.

Ссылку на таблицу знает только тот, кому ты её дал: в приложении зашит адрес скрипта, а не таблицы.

## Проверка на эмуляторе

С эмулятора отзывы в настоящую таблицу не отправляем: проверяем шторку до черновика («Сохранено»), отправку — unit-тестами.
- Черновик уходит, когда уходишь с карточки или опыта, и при пересоздании экрана: при открытой шторке или черновике
  не менять тему (`cmd uimode night`) и не поворачивать экран.
- Сеть эмулятора выключает `/to-device emulator` (авиарежим до установки). Ставишь иначе — выключить самому:
  `adb shell cmd connectivity airplane-mode enable`.
- После скриншота — `am force-stop` при открытой шторке: черновик живёт в памяти и пропадает.
- Что ушло: `adb shell "run-as <пакет> cat files/feedback_history.csv"`. Через `run-as … sh -c` с относительным
  путём файл «не находится» — проверка врёт.
- Новое поле отзыва — только в приложении (`Feedback.COLUMNS`): Apps Script сам добавит колонку.

## Что в таблице

| Колонка | Что это |
|---|---|
| timestamp | время отзыва (UTC) |
| appVersion | версия приложения |
| user, installId | имя (если ввели) и случайный id установки |
| device, android | модель телефона и версия Android |
| kind | о чём отзыв: `theory` — карточка «На практике», `lessons` — шаг урока |
| part, topic, cardId | коды раздела (`basics`), темы (`cancellation`) и карточки (`launch-vs-async`). У шага урока — `lessons`, код урока и ключ шага: `card:<код>`, код опыта (`doorbell`) или `intro` — стартовый экран |
| comment | комментарий |
| cardText | текст карточки в момент отзыва: карточку могли переписать, а отзыв о старом тексте. У опыта — заголовок и вкладка «Код» |
| textRating, analogyRating, codeRating | оценки 1–5 текста, аналогии и кода, каждая по желанию; пусто — не оценили или кода нет. У опыта текст — его описание, аналогии нет |
| traceRating | оценка 1–5 таймлайна и лога — только у опыта CRL |

На `inbox` — только неразобранное: после разбора `read_feedback.py --archive` переносит на `archive` строки,
которые показал последний запуск (skill `read-feedback`).

Проверить без приложения:
```bash
curl -L -d "user=Claude&cardId=test&textRating=5&comment=hello" "https://script.google.com/macros/s/…/exec"
```

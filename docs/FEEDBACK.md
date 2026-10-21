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

```js
// Колонки — в том же порядке, что Feedback.COLUMNS в приложении.
const COLUMNS = ['timestamp', 'appVersion', 'user', 'installId', 'device', 'android',
                 'part', 'topic', 'cardId', 'rating', 'comment', 'cardText'];

function doPost(e) {
  const lock = LockService.getScriptLock(); // два отзыва одновременно не перепишут одну строку
  lock.waitLock(10000);
  try {
    const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0];
    if (sheet.getLastRow() === 0) sheet.appendRow(COLUMNS);
    // «'» в начале — всё как обычный текст: иначе таблица превратит версию «0.11.1»
    // в дату, а комментарий «=СУММ(…)» — в формулу
    const row = COLUMNS.map(c => "'" + String(e.parameter[c] || ''));
    sheet.appendRow(row);
    return ContentService.createTextOutput('ok');
  } finally {
    lock.releaseLock();
  }
}
```

## Чтение отзывов (для Claude, skill `read-feedback`)

Таблица открыта по ссылке на чтение — так Claude скачивает её CSV-выгрузкой, без изменений в скрипте.

1. В таблице: **Настройки доступа → Все, у кого есть ссылка → Читатель**.
2. Ссылку на таблицу добавь в `<курс>/local.properties`:
   ```
   feedback.sheetUrl=https://docs.google.com/spreadsheets/d/…/edit
   ```
3. Проверить: `python3 .claude/skills/read-feedback/read_feedback.py`.

Ссылку на таблицу знает только тот, кому ты её дал: в приложении зашит адрес скрипта, а не таблицы.

## Что в таблице

| Колонка | Что это |
|---|---|
| timestamp | время отзыва (UTC) |
| appVersion | версия приложения |
| user, installId | имя (если ввели) и случайный id установки |
| device, android | модель телефона и версия Android |
| part, topic, cardId | коды раздела (`basics`), темы (`cancellation`) и карточки (`launch-vs-async`); раньше — названия |
| rating | 1 «непонятно» … 5 «отлично» |
| comment | комментарий |
| cardText | текст карточки в момент отзыва (с 0.12.0): карточку могли переписать, а отзыв о старом тексте |

Строка с `user = review` и `comment = last review` — не отзыв, а отметка Claude «разобрано до сюда»
(`read_feedback.py --mark`). Следующий разбор берёт только строки ниже неё.

Проверить без приложения:
```bash
curl -L -d "cardId=test&rating=5&comment=hello" "https://script.google.com/macros/s/…/exec"
```

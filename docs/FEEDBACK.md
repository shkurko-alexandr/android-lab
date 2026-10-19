# Отзывы по карточкам → Google-таблица

Приложение сохраняет отзывы в телефоне и отправляет их в Google-таблицу через веб-приложение Apps Script.
Сервер не нужен. Если Google недоступен, отзывы ждут в очереди; их можно выгрузить файлом
(«Теория» → «Отправить отзывы файлом») — формат тот же.

## Настройка (один раз, ~5 минут)

1. Создай Google-таблицу, например «Coroutines Lab — отзывы».
2. В таблице: **Расширения → Apps Script**. Удали пример и вставь код ниже, сохрани.
3. **Начать развёртывание → Новое развёртывание**, тип — **Веб-приложение**:
   - «Выполнять от имени» — **меня**;
   - «Кто имеет доступ» — **Все** (иначе телефоны знакомых без входа в твой аккаунт не смогут писать).
4. Разреши доступ к таблице. Google предупредит про «непроверенное приложение» →
   «Дополнительно» → «Перейти» — это твой собственный скрипт.
5. Скопируй URL вида `https://script.google.com/macros/s/…/exec` и добавь в `local.properties` в корне проекта:
   ```
   feedback.url=https://script.google.com/macros/s/…/exec
   ```
   `local.properties` не попадает в git. Пересобери и установи приложение.

Изменил код скрипта — сделай **Управление развёртываниями → Изменить → Новая версия**, иначе работает старая.

## Код Apps Script

```js
// Колонки — в том же порядке, что Feedback.COLUMNS в приложении.
const COLUMNS = ['timestamp', 'appVersion', 'user', 'installId', 'device', 'android',
                 'part', 'topic', 'cardId', 'rating', 'comment'];

function doPost(e) {
  const lock = LockService.getScriptLock(); // два отзыва одновременно не перепишут одну строку
  lock.waitLock(10000);
  try {
    const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0];
    if (sheet.getLastRow() === 0) sheet.appendRow(COLUMNS);
    // «'» в начале — чтобы текст вроде «=СУММ(…)» не стал формулой
    const row = COLUMNS.map(c => {
      const v = String(e.parameter[c] || '');
      return /^[=+\-@]/.test(v) ? "'" + v : v;
    });
    sheet.appendRow(row);
    return ContentService.createTextOutput('ok');
  } finally {
    lock.releaseLock();
  }
}
```

## Что в таблице

| Колонка | Что это |
|---|---|
| timestamp | время отзыва (UTC) |
| appVersion | версия приложения |
| user, installId | имя (если ввели) и случайный id установки |
| device, android | модель телефона и версия Android |
| part, topic, cardId | раздел, тема и заголовок карточки |
| rating | 1 «непонятно» … 5 «отлично» |
| comment | комментарий |

Проверить без приложения:
```bash
curl -L -d "cardId=test&rating=5&comment=hello" "https://script.google.com/macros/s/…/exec"
```

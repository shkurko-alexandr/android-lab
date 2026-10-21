---
name: to-device
description: Собрать debug-сборку курса (Coroutines Lab или Compose Lab) и установить на телефон или эмулятор. Вызывается только вручную командой /to-device.
disable-model-invocation: true
argument-hint: "[phone|emulator|<serial>] [coroutines|compose]"
---

# Установка на устройство

Запусти:

```bash
.claude/skills/to-device/install.sh $ARGUMENTS
```

Устройство: без аргумента — телефон владельца (Xiaomi `3964b9eb`), `emulator` — первый запущенный эмулятор, иначе — serial
из `adb devices`. Курс: `coroutines` (по умолчанию) или `compose`. Аргументы в любом порядке: `/to-device emulator compose`.

После — коротко сообщить версию и время установки из вывода скрипта.
Если скрипт попросил нажать «Установить» на телефоне — передать это владельцу и после его ответа запустить ещё раз.
Не удалять приложение с устройства без явного согласия владельца: пропадёт прогресс чтения и очередь отзывов.

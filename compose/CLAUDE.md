# Compose Lab — инструкции для Claude

Общие правила репозитория (язык, сборка, версии, отзывы, git, правила карточек) — в `../CLAUDE.md`.
Здесь — только этот курс.

Учебное Android-приложение: владелец освежает Jetpack Compose на практике — так же, как в Coroutines Lab:
карточки теории с практическим фокусом, потом уроки с живыми примерами.

## Стадия
- 0.1.0 — каркас: главный экран, теория с разделом «Введение», отзывы.
- Теория: план согласован (`docs/THEORY_PLAN.md`, 11 разделов, ~160 карточек), карточки пишутся по шагам — статус там же.
- Уроки — позже, своим движком (живые примеры, счётчик рекомпозиций); общее с Coroutines Lab выносить
  в `../lab-kit`, только когда оно реально общее.

## Структура
```
app/               :app — Application (LabServices), MainActivity (LabShell + главный экран)
modules/theory/    :theory-content — тексты карточек (content/<раздел>/*Topic.kt) и разделы (ComposeTheory.kt)
docs/              THEORY_PLAN.md — план теории
```
- Из `../lab-kit`: `shkurko.lab:shell` (навигация, экраны теории, отзывы, главный экран), `:theory-testing`.
- Пакет и `applicationId` — `shkurko.lab.compose`. Ставится рядом с Coroutines Lab, прогресс и отзывы свои.
- Адрес таблицы отзывов — `feedback.url` в `local.properties` (своя таблица, `../docs/FEEDBACK.md`).

## Теория
- Фокус курса: каждая карточка помогает писать, читать или чинить UI на Compose.
- Тест `TheoryContentTest` — общие правила карточек из lab-kit.

## Проверка
- `/to-device emulator compose` — поставить на эмулятор; скриншоты — `LAB_COURSE=compose ../tools/emulator/goto.sh …`.
- Отзывы — `read_feedback.py --course compose`, деплой — `deploy.py --course compose`.

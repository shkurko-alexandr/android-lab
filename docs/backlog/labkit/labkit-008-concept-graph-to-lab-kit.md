# Граф понятий уроков — в lab-kit

- Дата: 2026-11-03
- Источник: владелец
- Область: coroutines/modules/lessons → lab-kit
- Версия: CRL 0.41.0
- Влияние: 3 — нужно второму курсу для уроков (оценка Claude)
- Уверенность: 4 (оценка Claude)
- Сложность: M
- Группа: Техдолг
- Условие: когда Compose Lab начнёт уроки

## Детали
Когда Compose Lab начнёт уроки: вынести `Concept`, `Form` (`lessons/model`), проверки `LessonConceptsTest` и
генератор графа (`LessonGraphDoc`) из `coroutines/modules/lessons` в lab-kit; словарь понятий и уроки остаются
в курсе. Правила — `docs/product/content/LESSONS.md`.

**2026-11-11.** Если пилот `coroutines-034` переведёт таблицу утверждений в код — выносить вместе с графом. Уроки Compose Lab — `compose-002`.

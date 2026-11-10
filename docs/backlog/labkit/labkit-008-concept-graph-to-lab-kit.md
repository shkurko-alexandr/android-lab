# Граф понятий уроков — в lab-kit

- Дата: 2026-11-03
- Источник: владелец
- Область: coroutines/modules/lessons → lab-kit
- Версия: CRL 0.41.0
- Влияние: 3 — нужно второму курсу для уроков (оценка Claude)
- Уверенность: 4 (оценка Claude)
- Сложность: M
- Условие: когда Compose Lab начнёт уроки

## Детали
Когда Compose Lab начнёт уроки: вынести `Concept`, `Form` (`lessons/model`), проверки `LessonConceptsTest` и
генератор графа (`LessonGraphDoc`) из `coroutines/modules/lessons` в lab-kit; словарь понятий и уроки остаются
в курсе. Правила — `docs/product/content/LESSONS.md`.

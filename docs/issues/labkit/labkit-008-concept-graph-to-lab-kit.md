# Граф понятий уроков — в lab-kit

- Дата: 2026-11-03
- Источник: владелец
- Область: coroutines/modules/lessons → lab-kit
- Версия: CRL 0.41.0
- Сложность: M
- Уверенность: высокая
- Приоритет: низкий (когда CPL начнёт уроки)

## Детали
Когда Compose Lab начнёт уроки: вынести `Concept`, `Form` (`lessons/model`), проверки `LessonConceptsTest` и
генератор графа (`LessonGraphDoc`) из `coroutines/modules/lessons` в lab-kit; словарь понятий и уроки остаются
в курсе. Правила — `docs/LESSONS.md`.

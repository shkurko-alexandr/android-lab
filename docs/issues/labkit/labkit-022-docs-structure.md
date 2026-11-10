# Структура docs: разложить по смыслу

- Дата: 2026-11-10
- Источник: владелец
- Область: docs/, docs курсов, CLAUDE.md
- Версия: —
- Влияние: 3 — в docs/ всё подряд, нужное ищется дольше (оценка Claude)
- Уверенность: 4 — просьба владельца, вид структуры — решить с владельцем
- Сложность: M

## Детали
Сейчас в `docs/` вперемешку: продукт и контент (`CARDS.md`, `LESSONS.md`, `DESIGN.md`, `specs/`), технические
гайдлайны (`KOTLIN.md`, `DEPLOY.md`, `FEEDBACK.md`), разборы (`FUCKUPS.md`), отчёты (`reports/`), задачи (`issues/`).
В курсах — `coroutines/docs/` (ROADMAP, LESSONS_PLAN, LESSON_GRAPH, THEORY_PLAN), `compose/docs/THEORY_PLAN.md`.
Владелец хочет отдельно: бизнес-нюансы (что и для кого делаем, правила контента), технические гайдлайны, факапы,
отчёты. Например:
```
docs/product/     specs/, CARDS.md, LESSONS.md, DESIGN.md — что делаем и правила контента
docs/guides/      KOTLIN.md, TESTING.md (labkit-018), DEPLOY.md, FEEDBACK.md — как делаем
docs/fuckups/     разборы промахов (labkit-023)
docs/reports/     отчёты
docs/issues/      задачи
```
Сначала показать владельцу вариант раскладки; потом перенос одним шагом с правкой всех ссылок
(`grep -rn "docs/" --include='*.md' --include='*.kt' --include='*.py'`, CLAUDE.md, skills в `.claude/`, `tools/`).
Решить, остаются ли документы курсов в `<курс>/docs/` по той же схеме.

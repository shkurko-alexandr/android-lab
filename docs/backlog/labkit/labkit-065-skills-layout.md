# Skills по группам: ревью — с приставкой review-, skills Google — в отдельную папку

- Дата: 2026-12-15
- Источник: владелец
- Область: .claude/skills, CLAUDE.md, docs, ссылки в skills
- Версия: —
- Влияние: 2 — в списке skills свои теряются среди Google; ревью разбросаны по алфавиту (оценка Claude)
- Уверенность: 4 — владелец решил делать
- Сложность: S
- Группа: Техдолг

## Детали
Claude Code видит skills только на один уровень: `.claude/skills/<имя>/SKILL.md`. Вложенную папку
(`skills/review/tech-review/`) он не находит — проверено пробным skill 2026-12-15. Группировать — именем и местом.

1. Ревью — приставкой, чтобы шли подряд: `tech-review` → `review-tech`, `test-review` → `review-test`,
   `content-review` → `review-content`, `instructions-audit` → `review-instructions`; будущий `review-deps`
   (зависимости, labkit-063) — туда же. Поправить `name:` в `SKILL.md`, пути к скриптам внутри skills
   (`.claude/skills/tech-review/measure/…`, `instructions-audit/refs.py` — его зовёт `tools/check.sh`),
   ссылки в `CLAUDE.md`, `docs/`, `docs/history/reports/` (папки отчётов переименовывать не нужно — решить),
   разрешения в `.claude/settings*.json`, если там есть имена.
2. Skills Google, которые запрещены в настройках и читаются только файлом из `/tech-review` (adaptive,
   agp-9-upgrade, android-profiler, anr-audit-and-fix, edge-to-edge, jetpack-compose-performance, r8-analyzer,
   testing-setup), — в `.claude/vendor/android-skills/`; запреты `Skill(...)` для них из настроек убрать.
   Командами остаются `android-cli` и `navigation-3`. Обновить в `CLAUDE.md` строку про копию github.com/android/skills.
3. Проверка: `python3 .claude/skills/<review-instructions>/refs.py --check` — нет битых ссылок; список skills в новой
   сессии — наши подряд; `/review-tech` и `/review-test` запускаются.

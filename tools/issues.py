#!/usr/bin/env python3
"""Список задач docs/backlog по оценке ICE (правило — docs/backlog/README.md).

  python3 tools/issues.py          # пересобрать раздел «Список» в docs/backlog/README.md
  python3 tools/issues.py --check  # только проверить: поля задач и список актуален (tools/check.sh)
  python3 tools/issues.py --top 10 # общий топ всех папок таблицей, без «Ждут условия»; README не трогает;
                                   # «Решает владелец» — отдельной таблицей ниже, топ 5
  python3 tools/issues.py --group Отзывы  # задачи одной группы всех папок таблицей, с «Ждут условия»

Оценка = Влияние × Уверенность × Лёгкость (1–5); Лёгкость — из Сложности, приоритет — из оценки. Считаются здесь,
в задачах не хранятся: одно значение — одно место.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1] / "docs/backlog"
README = ROOT / "README.md"
FOLDERS = {"labkit": "lab-kit и общее для курсов", "coroutines": "Coroutines Lab", "compose": "Compose Lab"}
EASE = {"S": 5, "M": 3, "L": 1}
GROUPS = ("Уроки", "Опыты", "Отзывы", "UI", "Метрики", "Техдолг")  # что значит каждая — docs/backlog/README.md
LIST_START = "# Список"
DECISIONS_TOP = 5


def main():
    args = sys.argv[1:]
    check = "--check" in args
    issues, errors = read_issues()
    if errors:
        sys.exit("Задачи с ошибками в полях (шаблон и «Оценка — ICE» — docs/backlog/README.md):\n" + "\n".join(errors))
    if "--top" in args:
        print(render_top(issues, top_count(args)))
        return
    if "--group" in args:
        print(render_group(issues, arg_after(args, "--group")))
        return
    text = README.read_text()
    head = text.split(LIST_START)[0].rstrip() + "\n\n"
    fresh = head + render(issues)
    if check:
        if fresh != text:
            sys.exit("docs/backlog/README.md: список задач устарел — python3 tools/issues.py")
        return
    README.write_text(fresh)
    print(f"Задач: {len(issues)} — список в {README.relative_to(ROOT.parents[1])}")


def top_count(args):
    rest = args[args.index("--top") + 1 :]
    if not rest or not rest[0].isdigit():
        return 10
    return int(rest[0])


def arg_after(args, flag):
    rest = args[args.index(flag) + 1 :]
    if not rest or rest[0] not in GROUPS:
        sys.exit(f"{flag}: группа — одна из {', '.join(GROUPS)}")
    return rest[0]


def render_group(issues, group):
    """Задачи одной группы всех папок: по оценке, ждущие условия — в конце."""
    own = [i for i in issues if i["group"] == group]
    lines = [f"Группа «{group}»: {len(own)}", "", "| Задача | Метка | ICE | В·У·Л | Условие |", "|---|---|---|---|---|"]
    for i in by_score(i for i in own if not i["condition"]) + [i for i in own if i["condition"]]:
        lines.append(f"| {i['title']} | {label(i)} | **{score(i)}** | {parts(i)} | {i['condition'] or '—'} |")
    return "\n".join(lines)


def render_top(issues, count):
    """Топ всех папок: что можно делать — одной таблицей, что ждёт решения владельца — отдельной ниже."""
    ready = by_score(i for i in issues if not i["condition"] and not i["decision"])
    waiting = by_score(i for i in issues if not i["condition"] and i["decision"])
    lines = ["| # | Задача | Метка | Группа | ICE | В·У·Л | Приоритет |", "|---|---|---|---|---|---|---|"]
    for n, i in enumerate(ready[:count], 1):
        points = score(i)
        lines.append(
            f"| {n} | {i['title']} | {label(i)} | {i['group']} | **{points}** | {parts(i)} | {priority(points)} |"
        )
    if waiting:
        lines += ["", "Ждут решения владельца:", "", "| # | Задача | Метка | ICE | Что решить |", "|---|---|---|---|---|"]
        for n, i in enumerate(waiting[:DECISIONS_TOP], 1):
            lines.append(f"| {n} | {i['title']} | {label(i)} | **{score(i)}** | {i['decision']} |")
    return "\n".join(lines)


def by_score(issues):
    return sorted(issues, key=lambda i: (-score(i), i["file"]))


def label(issue):
    return "-".join(issue["file"].split("/")[1].split("-")[:2])


def parts(issue):
    return f"{issue['impact']}·{issue['confidence']}·{issue['ease']}"


def read_issues():
    """Задачи всех папок: поля и ошибки (нет поля, число вне 1–5, лишний файл)."""
    issues, errors = [], []
    for folder in FOLDERS:
        for path in sorted((ROOT / folder).glob("*.md")):
            name = f"{folder}/{path.name}"
            if not re.fullmatch(rf"{folder}-\d{{3}}-[a-z0-9-]+\.md", path.name):
                errors.append(f"{name}: имя не по шаблону {folder}-NNN-slug.md")
                continue
            text = path.read_text()
            fields = dict(re.findall(r"^- ([^:\n]+): (.*)$", text.split("\n## ")[0], re.M))
            issue = {"file": name, "folder": folder, "title": text.splitlines()[0].removeprefix("# ")}
            for key, field in (("impact", "Влияние"), ("confidence", "Уверенность")):
                value = re.match(r"([1-5])\b", fields.get(field, ""))
                if not value:
                    errors.append(f"{name}: «{field}» — число 1–5 в начале поля")
                issue[key] = int(value.group(1)) if value else 0
            size = fields.get("Сложность", "").strip()
            if size not in EASE:
                errors.append(f"{name}: «Сложность» — S, M или L")
            issue["ease"] = EASE.get(size, 0)
            issue["group"] = fields.get("Группа", "").strip()
            if issue["group"] not in GROUPS:
                errors.append(f"{name}: «Группа» — одна из {', '.join(GROUPS)}")
            issue["condition"] = fields.get("Условие", "").strip()
            issue["decision"] = fields.get("Решает владелец", "").strip()
            issues.append(issue)
    return issues, errors


def score(issue):
    return issue["impact"] * issue["confidence"] * issue["ease"]


def priority(points):
    """Порог — docs/backlog/README.md, «Оценка»."""
    return "высокий" if points >= 45 else "средний" if points >= 20 else "низкий"


def render(issues):
    lines = [LIST_START, "По убыванию оценки ICE: оценка (влияние·уверенность·лёгкость) — приоритет.", ""]
    for folder, title in FOLDERS.items():
        own = [i for i in issues if i["folder"] == folder]
        ready = sorted((i for i in own if not i["condition"]), key=lambda i: (-score(i), i["file"]))
        waiting = [i for i in own if i["condition"]]
        lines += [f"## {title} — `{folder}/`", ""]
        for i in ready:
            points = score(i)
            parts = f"{i['impact']}·{i['confidence']}·{i['ease']}"
            lines.append(f"- [{i['title']}]({i['file']}) — **{points}** ({parts}), {priority(points)} · {i['group']}")
        if waiting:
            lines += ["", "Ждут условия:"]
            lines += [f"- [{i['title']}]({i['file']}) — {i['condition']} · {i['group']}" for i in waiting]
        lines.append("")
    return "\n".join(lines).rstrip() + "\n"


if __name__ == "__main__":
    main()

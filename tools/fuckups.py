#!/usr/bin/env python3
"""Список разборов docs/history/fuckups (правило и шаблон — docs/history/fuckups/README.md).

  python3 tools/fuckups.py          # пересобрать раздел «Список» в README.md
  python3 tools/fuckups.py --check  # только проверить: поля и разделы разборов, список актуален (tools/check.sh)
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1] / "docs/history/fuckups"
README = ROOT / "README.md"
LIST_START = "# Список"
FIELDS = ("Дата", "Заметил", "Задача")
SECTIONS = ("Что случилось", "Почему", "Как починили", "Что поменяли, чтобы не повторилось")


def main():
    records, errors = read_records()
    if errors:
        sys.exit("Разборы с ошибками (шаблон — docs/history/fuckups/README.md):\n" + "\n".join(errors))
    text = README.read_text()
    fresh = text.split(LIST_START)[0].rstrip() + "\n\n" + render(records)
    if "--check" in sys.argv[1:]:
        if fresh != text:
            sys.exit("docs/history/fuckups/README.md: список разборов устарел — python3 tools/fuckups.py")
        return
    README.write_text(fresh)
    print(f"Разборов: {len(records)} — список в {README.relative_to(ROOT.parents[2])}")


def read_records():
    """Разборы, свежие сверху, и ошибки: имя не по шаблону, нет поля или раздела, дата не как в имени."""
    records, errors = [], []
    for path in sorted(ROOT.glob("*.md")):
        if path == README:
            continue
        name = re.fullmatch(r"(\d{4}-\d{2}-\d{2})-[a-z0-9-]+\.md", path.name)
        if not name:
            errors.append(f"{path.name}: имя не по шаблону ГГГГ-ММ-ДД-slug.md")
            continue
        text = path.read_text()
        fields = dict(re.findall(r"^- ([^:\n]+): (.*)$", text.split("\n## ")[0], re.M))
        errors += [f"{path.name}: нет поля «{f}»" for f in FIELDS if not fields.get(f, "").strip()]
        sections = re.findall(r"^## (.+)$", text, re.M)
        if tuple(sections) != SECTIONS:
            errors.append(f"{path.name}: разделы — {', '.join(SECTIONS)} (по порядку)")
        if fields.get("Дата", "").strip() != name.group(1):
            errors.append(f"{path.name}: «Дата» не совпадает с датой в имени файла")
        title = text.splitlines()[0].removeprefix("# ")
        records.append({"file": path.name, "date": name.group(1), "title": title, "task": fields.get("Задача", "")})
    records.sort(key=lambda r: (r["date"], r["file"]), reverse=True)
    return records, errors


def render(records):
    lines = [LIST_START, "Свежие сверху.", ""]
    for r in records:
        labels = re.findall(r"\b[a-z]+-\d{3}\b", r["task"])
        tail = f" — {', '.join(labels)}" if labels else ""
        lines.append(f"- {r['date']} — [{r['title']}]({r['file']}){tail}")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Механическая часть аудита инструкций: размеры, наборы чтения под задачу, битые ссылки, старая память.

    python3 .claude/skills/instructions-audit/refs.py           # отчёт
    python3 .claude/skills/instructions-audit/refs.py --check   # только битые ссылки, код возврата 1 (tools/check.sh)
"""
import pathlib
import re
import subprocess
import sys
import time

REPO = pathlib.Path(__file__).resolve().parents[3]
COURSES = ["coroutines", "compose"]
MEMORY_OLD_DAYS = 14

# Что Claude читает под задачу: по карте «Что читать под задачу» корневого CLAUDE.md.
READING_SETS = {
    "любая сессия": ["CLAUDE.md"],
    "урок CRL": [
        "CLAUDE.md", "coroutines/CLAUDE.md", "docs/product/content/METHOD.md", "docs/product/content/CARDS.md",
        "docs/product/content/LESSONS.md", ".claude/skills/content-review/author.md", "coroutines/docs/LEARNER.md",
    ],
    "карточки теории": ["CLAUDE.md", "docs/product/content/CARDS.md"],
    "код каркаса": ["CLAUDE.md", "docs/code/KOTLIN.md", "docs/code/TESTING.md"],
    "экран": ["CLAUDE.md", "docs/code/KOTLIN.md", "docs/product/DESIGN.md"],
}

# Имена не из репозитория: файлы на Диске, на телефоне, в сборке, память Claude.
OUTSIDE = {"config.json", "permissions.json", "local.properties", "feedback_outbox.csv", "feedback_history.csv", "MEMORY.md"}
PATH_END = re.compile(r"\.(md|py|sh|kt|kts|toml|json|yml|pftxt)$|/$")
PLACEHOLDER = re.compile(r"[<>*…$~ {}|]|\.\.\.|^-|^https?:|^[A-Z][a-z]*\.[a-z]|Xxx|NN|-N\.|^\.\w+$|^/")
TEST_NAME = re.compile(r"^[A-Z][A-Za-z0-9]+(Test|Rules|Debt)$")


def tracked():
    out = subprocess.run(["git", "ls-files"], cwd=REPO, capture_output=True, text=True, check=True).stdout
    return [line for line in out.splitlines() if line]


def instruction_files(files):
    """CLAUDE.md, правила в docs и свои skills (у чужих рядом лежит LICENSE.txt)."""
    own_skills = {
        p.parent.name for p in (REPO / ".claude/skills").glob("*/SKILL.md") if not (p.parent / "LICENSE.txt").exists()
    }
    result = []
    for f in files:
        if not f.endswith(".md"):
            continue
        parts = f.split("/")
        if parts[-1] == "CLAUDE.md" or f.startswith(("docs/product/content/", "docs/code/", "docs/setup/")):
            result.append(f)
        elif f in ("docs/product/DESIGN.md", "docs/product/specs/README.md"):
            result.append(f)
        elif f.startswith(".claude/skills/") and parts[2] in own_skills:
            result.append(f)
    return result


def broken_refs(files, instructions):
    names = {f.rsplit("/", 1)[-1] for f in files}
    dirs = {d for f in files for d in _parents(f)}
    kotlin = "\n".join((REPO / f).read_text(encoding="utf-8", errors="ignore") for f in files if f.endswith(".kt"))
    broken = []
    for doc in instructions:
        text = (REPO / doc).read_text(encoding="utf-8")
        for token in sorted(set(re.findall(r"`([^`\n]+)`", text))):
            if PLACEHOLDER.search(token):
                continue
            if TEST_NAME.match(token):
                if not re.search(rf"\b{token}\b", kotlin):
                    broken.append((doc, token, "нет такого класса или теста"))
            elif PATH_END.search(token) and not _exists(token, doc, names, dirs):
                broken.append((doc, token, "нет такого пути"))
    return broken


def _parents(path):
    parts = path.split("/")[:-1]
    return ["/".join(parts[:i]) for i in range(1, len(parts) + 1)]


def _exists(token, doc, names, dirs):
    plain = token.rstrip("/")
    while plain.startswith("../"):
        plain = plain[3:]
    base = plain.rsplit("/", 1)[-1]
    if base in OUTSIDE:
        return True
    roots = [REPO, (REPO / doc).parent, REPO / "docs/product/content"] + [REPO / c for c in COURSES]
    if any((root / plain).exists() for root in roots):
        return True
    if token.endswith("/"):
        return any(d == plain or d.endswith("/" + plain) for d in dirs)
    return "/" not in plain and base in names


def size_kb(path):
    return (REPO / path).stat().st_size / 1024 if (REPO / path).exists() else 0.0


def memory_dir():
    slug = re.sub(r"[^A-Za-z0-9]", "-", str(REPO))
    return pathlib.Path.home() / ".claude/projects" / slug / "memory"


def report(instructions, broken):
    print("== Наборы чтения под задачу, КБ")
    for task, paths in READING_SETS.items():
        missing = [p for p in paths if not (REPO / p).exists()]
        note = f"  нет: {', '.join(missing)}" if missing else ""
        print(f"{sum(size_kb(p) for p in paths):7.1f}  {task}{note}")
    print("\n== Файлы инструкций, КБ (большие — сверху)")
    for path in sorted(instructions, key=size_kb, reverse=True):
        print(f"{size_kb(path):7.1f}  {path}")
    print(f"{sum(size_kb(p) for p in instructions):7.1f}  всего")
    memory = memory_dir()
    if memory.exists():
        print(f"\n== Память: {memory}")
        now = time.time()
        for path in sorted(memory.glob("*.md"), key=lambda p: p.stat().st_size, reverse=True):
            days = int((now - path.stat().st_mtime) / 86400)
            old = f"  не менялся {days} дн." if days >= MEMORY_OLD_DAYS and path.name != "MEMORY.md" else ""
            print(f"{path.stat().st_size / 1024:7.1f}  {path.name}{old}")
    print("\n== Битые ссылки")
    print_broken(broken)


def print_broken(broken):
    for doc, token, why in broken:
        print(f"{doc}: `{token}` — {why}")
    if not broken:
        print("нет")


def main():
    files = tracked()
    instructions = instruction_files(files)
    broken = broken_refs(files, instructions)
    if "--check" in sys.argv:
        if broken:
            print("Инструкции ссылаются на то, чего нет (.claude/skills/instructions-audit/refs.py):", file=sys.stderr)
            print_broken(broken)
        return 1 if broken else 0
    report(instructions, broken)
    return 0


if __name__ == "__main__":
    sys.exit(main())

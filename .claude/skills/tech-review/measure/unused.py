#!/usr/bin/env python3
"""Кандидаты в мёртвый код по всему репозиторию — две таблицы, каждую находку проверить чтением кода.

1. Без ссылок: объявление в src/main, имя которого больше нигде не встречается — ни в коде, ни в манифестах,
   ни в README (метод для задания урока жив).
   detekt видит только private, а публичное в lab-kit (иконка, функция) остаётся незамеченным.
2. Константный вход: значение вне функций, заданное пустой коллекцией, null или false. Код вокруг него жив
   по ссылкам, но всё, что ветвится от такого значения, не выполняется никогда.

Не считаются: код внутри строк (примеры в карточках), override и operator (вызов через `in`, `[]`), @Preview,
@Test (правила вызывает JUnit).
Запуск из корня репозитория: python3 .claude/skills/tech-review/measure/unused.py
"""
import os
import re
import sys

ROOTS = ["coroutines", "compose", "lab-kit", "build-logic"]
SKIP_DIRS = ("/build", "/.gradle")

DECL = re.compile(
    r"^[ \t]*((?:@\w+(?:\([^)]*\))?\s+)*)"
    r"((?:(?:private|internal|public|protected|override|inline|data|sealed|enum|abstract|open|const|suspend"
    r"|operator|infix|tailrec|lateinit|value|annotation)\s+)*)"
    r"(fun|val|var|class|object|interface|typealias)\s+(?:<[^>]*>\s*)?(?:[\w.<>?, ]+\.)?([A-Za-z_]\w*)",
    re.M,
)
CONSTANT = re.compile(r"^(?:\S.*?)?\b(?:val|var)\s+(\w+)[^=\n]*=\s*(emptyList|emptySet|emptyMap|listOf|setOf|mapOf)\(\)\s*$"
                      r"|^(?:\S.*?)?\b(?:val|var)\s+(\w+)[^=\n]*=\s*(null|false)\s*$", re.M)


def sources():
    files = {}
    for root in ROOTS:
        for d, _, names in os.walk(root):
            if any(s in d for s in SKIP_DIRS):
                continue
            for n in names:
                if n.endswith((".kt", ".kts", ".xml", ".md")):
                    path = os.path.join(d, n)
                    files[path] = open(path, encoding="utf-8").read()
    return files


def in_string(text, pos):
    """Внутри тройных кавычек — это пример кода в тексте, а не объявление."""
    return text.count('"""', 0, pos) % 2 == 1


def unreferenced(files):
    found = []
    for path, text in files.items():
        if "/src/main/" not in path or not path.endswith(".kt"):
            continue
        for m in DECL.finditer(text):
            annotations, modifiers, kind, name = m.groups()
            if in_string(text, m.start()) or re.search(r"\b(override|operator)\b", modifiers) or len(name) < 3:
                continue
            if re.search(r"@(Preview|Test)\b", annotations):
                continue
            word = re.compile(r"\b" + re.escape(name) + r"\b")
            if sum(len(word.findall(t)) for t in files.values()) <= 1:
                found.append((path, text.count("\n", 0, m.start()) + 1, kind, name))
    return found


def constant_inputs(files):
    """Значения вне функций (отступ не глубже класса), заданные «ничем»: пусто, null, false."""
    found = []
    for path, text in files.items():
        if "/src/main/" not in path or not path.endswith(".kt"):
            continue
        for m in CONSTANT.finditer(text):
            line = m.group(0)
            indent = len(line) - len(line.lstrip())
            if in_string(text, m.start()) or indent > 4 or "var " in line:
                continue
            name = m.group(1) or m.group(3)
            word = re.compile(r"\b" + re.escape(name) + r"\b")
            refs = sum(len(word.findall(t)) for t in files.values()) - 1
            found.append((path, text.count("\n", 0, m.start()) + 1, name, (m.group(2) or m.group(4)), refs))
    return found


def main():
    files = sources()
    unref = sorted(unreferenced(files))
    const = sorted(constant_inputs(files))
    print(f"## Без ссылок: {len(unref)}")
    for path, line, kind, name in unref:
        print(f"{path}:{line} {kind} {name}")
    print(f"\n## Константный вход (что от него зависит — не выполняется): {len(const)}")
    for path, line, name, value, refs in const:
        print(f"{path}:{line} {name} = {value}  (ссылок: {refs})")
    return 0


if __name__ == "__main__":
    sys.exit(main())

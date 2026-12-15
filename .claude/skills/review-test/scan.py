#!/usr/bin/env python3
"""Кандидаты в находки по коду тестов — каждую проверить чтением, эвристики ошибаются.

1. Без проверки: тест, в котором нет assert/fail ни прямо, ни через помощник с assert внутри.
2. Несколько Act: проверки идут кусками вперемешку с новыми действиями (AAA нарушен) — кандидат на таблицу
   (@TestFactory, @ParameterizedTest) или на несколько тестов с именами.
3. Логика в тесте: if / when / цикл в теле теста — проверка зависит от ветки.
4. Имена: test1, ...Works, testXxx — имя не говорит, что обещано.
5. Выключенные: @Disabled, закомментированный @Test.
6. Мёртвый код тестов: помощник в src/test, имя которого больше нигде не встречается.
7. Копипаст помощников: одно имя объявлено в тестах нескольких модулей.
8. Код приложения ради тестов: объявление в src/main, на которое ссылаются только тесты; @VisibleForTesting.
Содержимое \"\"\"…\"\"\" не читается: там код-образец для разбора, а не тесты; скобки в строках не считаются.

Запуск из корня репозитория: python3 .claude/skills/review-test/scan.py [область: coroutines | lab-kit/feedback | …]
"""
import os
import re
import sys
from collections import defaultdict

ROOTS = ["coroutines", "compose", "lab-kit"]
TEST_DIRS = ("/src/test/", "/src/androidTest/")
ASSERT = re.compile(r"\b(assert\w*|fail|expect\w*|awaitItem|awaitComplete|awaitError|check\w*)\s*[({<]")
TEST_FUN = re.compile(r"@(Test|TestFactory|ParameterizedTest)\b[^\n]*\n(?:\s*@[^\n]*\n)*\s*(?:\w+\s+)*fun\s+`?([^`(\s]+)`?\s*\(")
HELPER_FUN = re.compile(r"^\s*(?:(?:private|internal|public|protected|inline|suspend)\s+)*fun\s+(?:<[^>]*>\s*)?"
                        r"(?:[\w.<>?]+\.)?(\w+)\s*\(", re.M)
DECL = re.compile(r"^\s*(?:@\w+(?:\([^)]*\))?\s+)*((?:(?:private|internal|public|protected|override|inline|data|"
                  r"sealed|enum|abstract|open|const|suspend|lateinit|value|operator)\s+)*)"
                  r"(fun|val|var|class|object|interface|typealias)\s+(?:<[^>]*>\s*)?(?:[\w.<>?]+\.)?([A-Za-z_]\w*)",
                  re.M)
BAD_NAME = re.compile(r"^(test\d*|test[A-Z]\w*|\w*Works|\w*Test\d+|should\w*)$")
LOGIC = re.compile(r"^\s*(if\s*\(|when\s*[({]|for\s*\(|while\s*\(|\S.*\.forEach\s*\{)", re.M)


def files(area):
    out = []
    for root in ([area] if area else ROOTS):
        for d, _, names in os.walk(root):
            if "/build" in d or "/.gradle" in d:
                continue
            out += [os.path.join(d, n) for n in names if n.endswith(".kt")]
    return out


RAW_STRING = re.compile(r'"""(.*?)"""', re.S)


def blank_raw_strings(text):
    """Код внутри \"\"\"…\"\"\" — входные данные теста, а не тест: вырезать, сохранив номера строк."""
    return RAW_STRING.sub(lambda m: '"""' + re.sub(r"[^\n]", " ", m.group(1)) + '"""', text)


STRING = re.compile(r'"(?:[^"\\\n]|\\.)*"')


def body(text, start):
    """Тело функции: от `{` до парной `}`; у `= выражение` без `{` в строке — до пустой строки.
    Скобки внутри строк («removeSuffix(" {")») не считаются."""
    original = text
    text = text[:start] + STRING.sub(lambda m: '"' + " " * (len(m.group(0)) - 2) + '"', text[start:])
    eq = text.find("=", start)
    brace = text.find("{", start)
    if eq != -1 and (brace == -1 or eq < brace):
        line_end = text.find("\n", eq)
        if brace == -1 or brace > line_end:
            end = text.find("\n\n", eq)
            return original[eq:end if end != -1 else len(text)]
    depth = 0
    for i in range(brace, len(text)):
        if text[i] == "{":
            depth += 1
        elif text[i] == "}":
            depth -= 1
            if depth == 0:
                return original[brace:i + 1]
    return original[brace:]


def line_of(text, pos):
    return text.count("\n", 0, pos) + 1


def act_blocks(code):
    """Сколько раз проверки сменяются действиями: assert … действие … assert = 2 куска."""
    blocks, in_assert = 0, False
    for line in code.splitlines()[1:-1]:
        s = line.strip()
        if not s or s.startswith("//") or s in (")", "),", "}"):
            continue
        is_assert = bool(ASSERT.match(s)) or (in_assert and (s.startswith('"') or s.startswith(".") or
                                                            line.startswith(" " * 12)))
        if is_assert and not in_assert:
            blocks += 1
        in_assert = is_assert
    return blocks


def main():
    area = sys.argv[1] if len(sys.argv) > 1 else ""
    all_files = files("")
    texts = {f: blank_raw_strings(open(f, encoding="utf-8").read()) for f in all_files}
    scope = [f for f in all_files if not area or f.startswith(area)]
    tests = [f for f in scope if any(d in f for d in TEST_DIRS)]
    report = defaultdict(list)

    # помощники с проверкой внутри: тест, который их зовёт, — с проверкой
    helpers = [(m.group(1), body(texts[f], m.end()))
               for f in all_files if any(d in f for d in TEST_DIRS) for m in HELPER_FUN.finditer(texts[f])]
    asserting = {name for name, b in helpers if ASSERT.search(b)}
    for _ in range(3):
        calls = re.compile(r"\b(" + "|".join(sorted(asserting)) + r")\s*[({<]")
        asserting |= {name for name, b in helpers if calls.search(b)}
    calls = re.compile(r"\b(" + "|".join(sorted(asserting)) + r")\s*[({<]")

    for f in tests:
        t = texts[f]
        for m in TEST_FUN.finditer(t):
            name, b, where = m.group(2), body(t, m.end()), f"{f}:{line_of(t, m.start())}"
            calls_helper = calls.search(b)
            if not ASSERT.search(b) and not calls_helper and "assertThrows" not in b:
                report["1. Без проверки"].append(f"{where} {name}")
            blocks = act_blocks(b)
            if blocks > 2:
                report["2. Несколько Act (кусков проверок)"].append(f"{where} {name}: {blocks}")
            logic = LOGIC.findall(b)
            if logic and m.group(1) == "Test":
                report["3. Логика в тесте"].append(f"{where} {name}: {len(logic)}")
            if BAD_NAME.match(name):
                report["4. Имя не говорит, что обещано"].append(f"{where} {name}")
        for m in re.finditer(r"@Disabled|//\s*@Test", t):
            report["5. Выключенные"].append(f"{f}:{line_of(t, m.start())}")

    # имена → сколько раз встречаются во всём коде
    words, in_main, in_tests = defaultdict(int), defaultdict(int), defaultdict(int)
    for f, t in texts.items():
        for w in re.findall(r"[A-Za-z_]\w*", t):
            words[w] += 1
            if "/src/main/" in f:
                in_main[w] += 1
            elif any(d in f for d in TEST_DIRS):
                in_tests[w] += 1

    owners = defaultdict(set)
    for f in (x for x in all_files if any(d in x for d in TEST_DIRS)):
        module = f.split("/src/")[0]
        for m in DECL.finditer(texts[f]):
            mods, kind, name = m.groups()
            if "override" in mods or kind in ("val", "var") and m.start() and texts[f][m.start() - 1:m.start()] == "(":
                continue
            indent = len(m.group(0)) - len(m.group(0).lstrip())
            if kind in ("fun", "class", "object", "interface") and indent <= 4 and not name.endswith("Test"):
                owners[name].add(module)
            before = texts[f][max(0, m.start() - 120):m.start()]
            # тестовые классы и то, что зовёт JUnit (@BeforeEach, @MethodSource, @RegisterExtension), — не мёртвые
            called_by_junit = re.search(r"@\w+[^\n]*\n\s*$", before) or "@" in texts[f][m.start():m.end()]
            if f in tests and words[name] == 1 and not name.endswith("Test") and not called_by_junit:
                report["6. Мёртвый код тестов"].append(f"{f}:{line_of(texts[f], m.start())} {kind} {name}")
    for name, mods in owners.items():
        if len(mods) > 1:
            if area and not any(m.startswith(area) for m in mods):
                continue
            report["7. Одно имя в тестах нескольких модулей"].append(f"{name}: {', '.join(sorted(mods))}")

    # Xxx.kt опытов — «что изучаем», его по замыслу проверяют только тесты (coroutines/CLAUDE.md); *-testing — библиотека для тестов
    studied = re.compile(r"/modules/experiments/src/main/.*/(?!\w*(Experiments|Support)\.kt)\w+\.kt$|-testing/")
    for f in (x for x in scope if "/src/main/" in x and not studied.search(x)):
        t = texts[f]
        for m in DECL.finditer(t):
            mods, kind, name = m.groups()
            if "private" in mods or "override" in mods or len(name) < 4:
                continue
            if in_main[name] == 1 and in_tests[name]:
                report["8. Код приложения только для тестов"].append(f"{f}:{line_of(t, m.start())} {kind} {name}")
        for m in re.finditer(r"@VisibleForTesting|ForTest\w*|для тест", t):
            report["8. Код приложения только для тестов"].append(f"{f}:{line_of(t, m.start())} «{m.group(0)}»")

    print(f"Файлов тестов: {len(tests)}; тестов: {sum(len(TEST_FUN.findall(texts[f])) for f in tests)}")
    for key in sorted(report):
        items = report[key]
        print(f"\n{key}: {len(items)}")
        for item in items[:40]:
            print("  " + item)
        if len(items) > 40:
            print(f"  … ещё {len(items) - 40}")


if __name__ == "__main__":
    main()

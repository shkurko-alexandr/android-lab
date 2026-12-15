#!/usr/bin/env python3
"""Время unit-тестов по отчётам JUnit (build/test-results) — после прогона `./gradlew testDebugUnitTest --rerun`.

Печатает: время по модулям, самые долгие классы и тесты, тесты ближе к пределу 5 s, чем на запас ×3
(docs/code/TESTING.md, раздел 3). Время — из XML, это время тестов без сборки и запуска Gradle.
Запуск из корня репозитория: python3 .claude/skills/test-review/timings.py [область: coroutines | lab-kit | compose]
"""
import glob
import os
import sys
import xml.etree.ElementTree as ET

LIMIT_S = 5.0  # junit.jupiter.execution.timeout.default
SLOW_S = LIMIT_S / 3  # запас ×3 — правило TESTING.md
TOP = 12


def main():
    area = sys.argv[1] if len(sys.argv) > 1 else ""
    pattern = f"{area or '*'}/**/build/test-results/test*UnitTest/*.xml"
    files = [f for f in glob.glob(pattern, recursive=True) if "/androidTest" not in f]
    if not files:
        sys.exit("нет отчётов: сначала ./gradlew testDebugUnitTest --rerun в папке курса")
    modules, classes, tests = {}, [], []
    for path in files:
        module = path.split("/build/test-results/")[0]
        suite = ET.parse(path).getroot()
        t = float(suite.get("time", 0))
        modules.setdefault(module, [0.0, 0])
        modules[module][0] += t
        modules[module][1] += int(suite.get("tests", 0))
        name = suite.get("name").rsplit(".", 1)[-1]
        classes.append((t, name, module))
        for case in suite.iter("testcase"):
            tests.append((float(case.get("time", 0)), f"{name} > {case.get('name')}"))

    print("Модуль · тестов · время, s")
    for module, (t, n) in sorted(modules.items(), key=lambda kv: -kv[1][0]):
        print(f"  {module}: {n} · {t:.1f}")
    print(f"Всего: {sum(n for _, n in modules.values())} тестов · {sum(t for t, _ in modules.values()):.1f} s")
    oldest = min(os.path.getmtime(f) for f in files)
    newest = max(os.path.getmtime(f) for f in files)
    if newest - oldest > 3600:
        print("! отчёты разного времени (разница > 1 ч) — для замера прогнать заново с --rerun")

    print(f"\nСамые долгие классы (top {TOP}):")
    for t, name, module in sorted(classes, reverse=True)[:TOP]:
        print(f"  {t:6.2f}  {name}  ({module})")
    print(f"\nСамые долгие тесты (top {TOP}):")
    for t, name in sorted(tests, reverse=True)[:TOP]:
        print(f"  {t:6.2f}  {name}")
    slow = [x for x in tests if x[0] > SLOW_S]
    print(f"\nДольше {SLOW_S:.1f} s (запас до предела {LIMIT_S:.0f} s меньше ×3): {len(slow)}")
    for t, name in sorted(slow, reverse=True):
        print(f"  {t:6.2f}  {name}")


if __name__ == "__main__":
    main()

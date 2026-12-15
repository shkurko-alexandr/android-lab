#!/usr/bin/env python3
"""Время unit-тестов по отчётам JUnit (build/test-results) — после прогона `./gradlew testDebugUnitTest --rerun`.

Отчёты Android-модулей — в test-results/test<Вариант>UnitTest/, JVM-модулей (lab.kotlin.library) — в test-results/test/.
Если у модуля два набора (модуль сменил тип), берётся свежий.
Печатает: время по модулям, самые долгие классы и тесты, тесты ближе к пределу 3 s, чем на запас ×1,5
(docs/code/TESTING.md, раздел 3). Время — из XML, это время тестов без сборки и запуска Gradle.
Запуск из корня репозитория: python3 .claude/skills/review-test/timings.py [область: coroutines | lab-kit | compose]
"""
import glob
import os
import sys
import xml.etree.ElementTree as ET

LIMIT_S = 3.0  # junit.jupiter.execution.timeout.default
SLOW_S = LIMIT_S / 1.5  # запас ×1,5 — правило TESTING.md
TOP = 12


def fresh_reports(area):
    """XML-отчёты unit-тестов; у модуля с несколькими наборами — только самый свежий набор."""
    pattern = f"{area or '*'}/**/build/test-results/test*/*.xml"
    sets = {}
    for f in glob.glob(pattern, recursive=True):
        report_dir = os.path.dirname(f)
        name = os.path.basename(report_dir)
        if name == "test" or name.endswith("UnitTest"):
            sets.setdefault(report_dir, []).append(f)
    by_module = {}
    for report_dir, files in sets.items():
        module = report_dir.split("/build/test-results/")[0]
        by_module.setdefault(module, []).append((max(os.path.getmtime(f) for f in files), report_dir, files))
    result = []
    for module, found in by_module.items():
        found.sort(reverse=True)
        for _, stale, _ in found[1:]:
            print(f"! {module}: старый набор отчётов {os.path.basename(stale)}/ пропущен")
        result += found[0][2]
    return result


def main():
    area = sys.argv[1] if len(sys.argv) > 1 else ""
    files = fresh_reports(area)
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
    print(f"\nДольше {SLOW_S:.1f} s (запас до предела {LIMIT_S:.0f} s меньше ×1,5): {len(slow)}")
    for t, name in sorted(slow, reverse=True):
        print(f"  {t:6.2f}  {name}")


if __name__ == "__main__":
    main()

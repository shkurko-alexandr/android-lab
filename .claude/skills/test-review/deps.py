#!/usr/bin/env python3
"""Тестовые зависимости из gradle/libs.versions.toml: версия у нас и последняя стабильная, где подключены.

Последнюю версию берёт из maven-metadata.xml (Google Maven для androidx, иначе Maven Central) — в запрос уходят
только имена библиотек. Нет сети — печатает только наши версии и места подключения.
Подключена, но в коде не используется — кандидат на удаление (мёртвая зависимость).
Запуск из корня репозитория: python3 .claude/skills/test-review/deps.py
"""
import glob
import re
import urllib.request
import xml.etree.ElementTree as ET

CATALOG = "gradle/libs.versions.toml"
# Библиотеки для тестов: ключ каталога → пакет, по которому видно использование в коде
TEST_LIBS = {
    "junit-bom": "org.junit",
    "junit-jupiter": "org.junit.jupiter",
    "junit-platform-launcher": None,  # нужен Gradle для запуска, в коде не виден
    "kotlinx-coroutines-test": "kotlinx.coroutines.test",
    "turbine": "app.cash.turbine",
    "androidx-compose-ui-test-junit4": "androidx.compose.ui.test",
    "androidx-compose-ui-test-manifest": None,
    "androidx-test-runner": None,  # testInstrumentationRunner в build-logic
    "androidx-test-ext-junit": "androidx.test.ext.junit",
    "androidx-test-espresso-core": "androidx.test.espresso",
}
UNSTABLE = re.compile(r"(alpha|beta|rc|dev|snapshot|eap|-m\d)", re.I)


def catalog():
    text = open(CATALOG, encoding="utf-8").read()
    versions = dict(re.findall(r'^(\w[\w-]*)\s*=\s*"([^"]+)"', text.split("[libraries]")[0], re.M))
    libs = {}
    for key, group, name, ref in re.findall(
        r'^([\w-]+)\s*=\s*\{\s*group\s*=\s*"([^"]+)",\s*name\s*=\s*"([^"]+)"(?:,\s*version\.ref\s*=\s*"([^"]+)")?',
        text,
        re.M,
    ):
        libs[key] = (group, name, versions.get(ref) if ref else None)
    return libs


def latest(group, name):
    host = "https://dl.google.com/android/maven2" if group.startswith("androidx") else "https://repo1.maven.org/maven2"
    url = f"{host}/{group.replace('.', '/')}/{name}/maven-metadata.xml"
    try:
        with urllib.request.urlopen(url, timeout=10) as r:
            root = ET.fromstring(r.read())
    except Exception:  # noqa: BLE001 — без сети отчёт всё равно нужен
        return "?"
    stable = [v.text for v in root.iter("version") if not UNSTABLE.search(v.text)]
    return stable[-1] if stable else "?"


def where(key):
    accessor = "libs." + key.replace("-", ".")
    found = []
    for path in glob.glob("**/*.gradle.kts", recursive=True) + glob.glob("build-logic/**/*.kt", recursive=True):
        if "/build/" in path:
            continue
        for line in open(path, encoding="utf-8"):
            if accessor in line or f'"{key}"' in line:
                conf = re.match(r"\s*\"?(\w+)", line)
                found.append(f"{path.split('/build.gradle.kts')[0]}:{conf.group(1) if conf else '?'}")
    return found


def used(package):
    if package is None:
        return None
    for path in glob.glob("**/src/**/*.kt", recursive=True):
        if "/build/" not in path and f"import {package}" in open(path, encoding="utf-8").read():
            return True
    return False


def main():
    libs = catalog()
    print("Библиотека · у нас · последняя стабильная · где подключена · используется в коде")
    for key, package in TEST_LIBS.items():
        if key not in libs:
            print(f"  {key}: нет в каталоге")
            continue
        group, name, version = libs[key]
        ours = version or "из BOM"
        last = latest(group, name) if version else "—"
        mark = " ← новее" if version and last not in ("?", version) else ""
        use = used(package)
        use_text = "—" if use is None else ("да" if use else "НЕТ — мёртвая?")
        print(f"  {group}:{name} · {ours} · {last}{mark} · {', '.join(where(key)) or 'нигде'} · {use_text}")
    bom = re.search(r'composeBom\s*=\s*"([^"]+)"', open(CATALOG, encoding="utf-8").read())
    if bom:
        print(f"  androidx.compose:compose-bom · {bom.group(1)} · {latest('androidx.compose', 'compose-bom')} "
              "· ui-test-* берут версию из него")


if __name__ == "__main__":
    main()

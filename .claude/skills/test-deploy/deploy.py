#!/usr/bin/env python3
"""Тестовый деплой: release APK + описание версии → папка Google Диска (docs/DEPLOY.md).

  python3 deploy.py [--course coroutines|compose]   # собрать, проверить, загрузить (по умолчанию coroutines)
  python3 deploy.py --dry-run    # собрать и подготовить файлы в <курс>/build/deploy, без загрузки
  python3 deploy.py --allow-dirty  # разрешить деплой с незакоммиченными изменениями (без git-тега)

После выкладки ставит на текущий коммит git-тег <курс>/vX.Y.Z (аннотация — раздел CHANGELOG) и пушит его:
по тегам видно, что вошло в версию (git log coroutines/v0.14.0..coroutines/v0.15.0; до 0.13.0 — теги vX.Y.Z).
"""
import argparse
import base64
import datetime
import json
import os
import pathlib
import re
import subprocess
import sys
import urllib.request

REPO = pathlib.Path(__file__).resolve().parents[3]
JAVA_HOME = pathlib.Path.home() / "Applications/Android Studio.app/Contents/jbr/Contents/Home"
COURSES = {"coroutines": "Coroutines Lab", "compose": "Compose Lab"}
# задаются в main() по --course
ROOT = APK = OUT = NAME = TITLE = None


def use_course(course):
    global ROOT, APK, OUT, NAME, TITLE
    ROOT = REPO / course
    APK = ROOT / "app/build/outputs/apk/release/app-release.apk"
    OUT = ROOT / "build/deploy"
    NAME = f"{course}-lab-latest"
    TITLE = COURSES[course]


def local_properties():
    props = {}
    path = ROOT / "local.properties"
    for line in path.read_text().splitlines() if path.exists() else []:
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            props[key.strip()] = value.strip()
    return props


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=True).stdout.strip()


def app_version():
    text = (ROOT / "app/build.gradle.kts").read_text()
    return re.search(r'val appVersion = "([^"]+)"', text).group(1)


def changelog_section(version):
    """Раздел «## <version>» из CHANGELOG.md — что нового в этой версии."""
    text = (ROOT / "CHANGELOG.md").read_text()
    match = re.search(rf"^## {re.escape(version)}\n(.*?)(?=^## |\Z)", text, re.M | re.S)
    return match.group(1).strip() if match else None


def build():
    env = dict(os.environ, JAVA_HOME=str(JAVA_HOME))
    result = subprocess.run(["./gradlew", ":app:assembleRelease", "-q"], cwd=ROOT, env=env)
    if result.returncode != 0 or not APK.exists():
        sys.exit("Сборка release не удалась")


def metadata(version, notes, commit, dirty):
    now = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    history = (ROOT / "CHANGELOG.md").read_text().split("\n## ", 1)
    older = "## " + history[1] if len(history) > 1 else ""
    return (
        f"# {TITLE} {version}\n\n"
        f"- Файл: {NAME}.apk ({APK.stat().st_size / 1_000_000:.1f} МБ)\n"
        f"- Собрано: {now}\n"
        f"- Коммит: {commit}{' + незакоммиченные изменения' if dirty else ''}\n\n"
        f"## Что нового в {version}\n\n{notes}\n\n"
        "## Как установить\n\n"
        f"1. Скачай {NAME}.apk на телефон. Google Диск предупредит, что не может проверить файл на вирусы, —\n"
        "   так он делает со всеми APK: нажми «Всё равно скачать».\n"
        "2. Открой файл. Если Android спросит — разреши установку из этого источника.\n"
        "Новая версия ставится поверх старой, прогресс чтения сохраняется.\n\n"
        "---\n\n# Вся история изменений\n\n" + older
    )


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--course", choices=COURSES, default="coroutines")
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--allow-dirty", action="store_true")
    args = parser.parse_args()
    use_course(args.course)

    version = app_version()
    notes = changelog_section(version)
    if notes is None:
        sys.exit(f"В CHANGELOG.md нет раздела «## {version}» — сначала опиши изменения")
    dirty = bool(git("status", "--porcelain"))
    if dirty and not args.allow_dirty:
        sys.exit("Есть незакоммиченные изменения — закоммить или запусти с --allow-dirty")
    tag = f"{args.course}/v{version}"
    tagged = subprocess.run(["git", "rev-list", "-n", "1", tag], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    if tagged and tagged != git("rev-parse", "HEAD"):
        sys.exit(f"Тег {tag} уже стоит на другом коммите — подними appVersion и допиши CHANGELOG")
    url = local_properties().get("deploy.url")
    if not url and not args.dry_run:
        sys.exit("Нет deploy.url в local.properties — см. docs/DEPLOY.md")

    print(f"Сборка release {version}…")
    build()
    commit = git("rev-parse", "--short", "HEAD")
    md = metadata(version, notes, commit, dirty)

    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{NAME}.apk").write_bytes(APK.read_bytes())
    (OUT / f"{NAME}.md").write_text(md)
    print(f"Готово к загрузке: {OUT}/{NAME}.apk ({APK.stat().st_size / 1_000_000:.1f} МБ) и {NAME}.md")
    if args.dry_run:
        return

    files = [
        {"name": f"{NAME}.apk", "mimeType": "application/vnd.android.package-archive",
         "base64": base64.b64encode(APK.read_bytes()).decode()},
        {"name": f"{NAME}.md", "mimeType": "text/markdown", "base64": base64.b64encode(md.encode()).decode()},
    ]
    request = urllib.request.Request(
        url, data=json.dumps({"files": files}).encode(), headers={"Content-Type": "application/json"}
    )
    print("Загрузка в Google Диск…")
    # Apps Script отвечает редиректом; urllib сам идёт по нему GET-запросом и получает JSON
    with urllib.request.urlopen(request, timeout=300) as resp:
        body = resp.read().decode()
    try:
        result = json.loads(body)
    except json.JSONDecodeError:
        sys.exit("Скрипт ответил не JSON (доступ «Все»? новая версия развёрнута?):\n" + body[:300])
    for f in result["files"]:
        print(f"  {f['name']}: {f['url']}")
    print(f"Версия {version} ({commit}) выложена.")
    if dirty:
        print(f"Тег {tag} не ставлю: есть незакоммиченные изменения.")
    elif not tagged:
        git("tag", "-a", tag, "-m", f"{TITLE} {version}\n\n{notes}")
        git("push", "origin", tag)
        print(f"Поставлен и запушен тег {tag}.")


if __name__ == "__main__":
    main()

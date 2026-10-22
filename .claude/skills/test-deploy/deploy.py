#!/usr/bin/env python3
"""Тестовый деплой: APK + описание версии → папка Google Диска (docs/DEPLOY.md).

  python3 deploy.py [--course coroutines|compose]   # собрать, проверить, загрузить (по умолчанию coroutines)
  python3 deploy.py --dry-run    # собрать и подготовить файлы в <курс>/build/deploy, без загрузки
  python3 deploy.py --allow-dirty  # разрешить деплой с незакоммиченными изменениями (без git-тега)
  python3 deploy.py --debug-only   # только debug-сборка для телефона владельца: без CHANGELOG, версии и тега

Выкладывает две сборки: release (<курс>-lab-latest.apk, для знакомых) и debug (<курс>-lab-latest-debug.apk,
для владельца — подпись другая, поверх release не встанет). Рядом с каждой — .update с версией, временем
сборки и sha256: по нему приложение находит обновление (lab-kit/updater).

После выкладки ставит на текущий коммит git-тег <курс>/vX.Y.Z (аннотация — раздел CHANGELOG) и пушит его:
по тегам видно, что вошло в версию (git log coroutines/v0.14.0..coroutines/v0.15.0; до 0.13.0 — теги vX.Y.Z).
"""
import argparse
import base64
import datetime
import hashlib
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
ROOT = APK = DEBUG_APK = OUT = NAME = TITLE = None


def use_course(course):
    global ROOT, APK, OUT, NAME, TITLE
    ROOT = REPO / course
    APK = ROOT / "app/build/outputs/apk/release/app-release.apk"
    global DEBUG_APK
    DEBUG_APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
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


def build(build_time, build_number, debug_only):
    """Собрать debug и (если не --debug-only) release с одним временем и номером сборки — они попадут в BuildConfig."""
    env = dict(os.environ, JAVA_HOME=str(JAVA_HOME))
    tasks = [":app:assembleDebug"] + ([] if debug_only else [":app:assembleRelease"])
    props = [f"-Plab.buildTime={build_time}", f"-Plab.buildNumber={build_number}"]
    result = subprocess.run(["./gradlew", *tasks, *props, "-q"], cwd=ROOT, env=env)
    if result.returncode != 0 or not DEBUG_APK.exists() or (not debug_only and not APK.exists()):
        sys.exit("Сборка не удалась")


def update_meta(version, build_time, build_number, commit, apk_bytes, apk_name, notes):
    """Файл .update рядом с APK: по нему приложение решает, есть ли обновление (lab-kit/updater/UpdateMeta).
    После строки --- — что нового (раздел CHANGELOG версии): его показывает диалог обновления."""
    return (
        f"version={version}\n"
        f"buildTime={build_time}\n"
        f"buildNumber={build_number}\n"
        f"commit={commit}\n"
        f"sha256={hashlib.sha256(apk_bytes).hexdigest()}\n"
        f"apk={apk_name}\n"
        f"---\n{notes or ''}\n"
    )


def upload(url, files):
    """POST файлов в Apps Script папки курса; одноимённые прежние уходят в корзину."""
    request = urllib.request.Request(
        url, data=json.dumps({"files": files}).encode(), headers={"Content-Type": "application/json"}
    )
    # Apps Script отвечает редиректом; urllib сам идёт по нему GET-запросом и получает JSON
    # APK ~12 МБ в base64 Apps Script принимает долго: 300 с бывало мало (debug-сборка 0.16.2 не дошла)
    with urllib.request.urlopen(request, timeout=600) as resp:
        body = resp.read().decode()
    try:
        result = json.loads(body)
    except json.JSONDecodeError:
        sys.exit("Скрипт ответил не JSON (доступ «Все»? новая версия развёрнута?):\n" + body[:300])
    for f in result["files"]:
        print(f"  {f['name']}: {f['url']}")


def file_entry(name, mime, data):
    return {"name": name, "mimeType": mime, "base64": base64.b64encode(data).decode()}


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
    parser.add_argument("--debug-only", action="store_true")
    args = parser.parse_args()
    use_course(args.course)

    version = app_version()
    dirty = bool(git("status", "--porcelain"))
    tag = f"{args.course}/v{version}"
    tagged = subprocess.run(["git", "rev-list", "-n", "1", tag], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    # что нового — раздел CHANGELOG текущей версии; для --debug-only его может ещё не быть
    notes = changelog_section(version)
    if not args.debug_only:
        # релиз для знакомых — только с описанием изменений, закоммиченный и с новой версией
        if notes is None:
            sys.exit(f"В CHANGELOG.md нет раздела «## {version}» — сначала опиши изменения")
        if dirty and not args.allow_dirty:
            sys.exit("Есть незакоммиченные изменения — закоммить или запусти с --allow-dirty")
        if tagged and tagged != git("rev-parse", "HEAD"):
            sys.exit(f"Тег {tag} уже стоит на другом коммите — подними appVersion и допиши CHANGELOG")
    url = local_properties().get("deploy.url")
    if not url and not args.dry_run:
        sys.exit("Нет deploy.url в local.properties — см. docs/DEPLOY.md")

    build_time = int(datetime.datetime.now(datetime.timezone.utc).timestamp())
    print(f"Сборка {'debug' if args.debug_only else 'debug и release'} {version}…")
    # номер сборки — число коммитов: растёт с каждым изменением, его видно на главном экране
    build_number = int(git("rev-list", "--count", "HEAD"))
    build(build_time, build_number, args.debug_only)
    head = git("rev-parse", "--short", "HEAD")
    commit = head + ("+dirty" if dirty else "")

    debug_name = f"{NAME}-debug"
    debug_bytes = DEBUG_APK.read_bytes()
    debug_update = update_meta(version, build_time, build_number, commit, debug_bytes, f"{debug_name}.apk", notes)
    groups = [[
        file_entry(f"{debug_name}.apk", APK_MIME, debug_bytes),
        file_entry(f"{debug_name}.update", "text/plain", debug_update.encode()),
    ]]
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{debug_name}.apk").write_bytes(debug_bytes)
    (OUT / f"{debug_name}.update").write_text(debug_update)
    if not args.debug_only:
        release_bytes = APK.read_bytes()
        release_update = update_meta(version, build_time, build_number, commit, release_bytes, f"{NAME}.apk", notes)
        md = metadata(version, notes, head, dirty)
        (OUT / f"{NAME}.apk").write_bytes(release_bytes)
        (OUT / f"{NAME}.update").write_text(release_update)
        (OUT / f"{NAME}.md").write_text(md)
        groups.insert(0, [
            file_entry(f"{NAME}.apk", APK_MIME, release_bytes),
            file_entry(f"{NAME}.update", "text/plain", release_update.encode()),
            file_entry(f"{NAME}.md", "text/markdown", md.encode()),
        ])
    print(f"Готово к загрузке: {OUT}")
    if args.dry_run:
        return

    print("Загрузка в Google Диск…")
    # по группе на сборку: один запрос с двумя APK был бы тяжёлым для Apps Script
    for files in groups:
        upload(url, files)
    if args.debug_only:
        print(f"Debug-сборка {version} ({commit}) выложена: телефон найдёт её при старте или по тапу на версию.")
        return
    print(f"Версия {version} ({commit}) выложена.")
    if dirty:
        print(f"Тег {tag} не ставлю: есть незакоммиченные изменения.")
    elif not tagged:
        git("tag", "-a", tag, "-m", f"{TITLE} {version}\n\n{notes}")
        git("push", "origin", tag)
        print(f"Поставлен и запушен тег {tag}.")


APK_MIME = "application/vnd.android.package-archive"

if __name__ == "__main__":
    main()

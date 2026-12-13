#!/usr/bin/env python3
"""Тестовый деплой: APK + описание версии → папка Google Диска (docs/setup/DEPLOY.md).

  python3 deploy.py [--course coroutines|compose]   # собрать, проверить, загрузить (по умолчанию coroutines)
  python3 deploy.py --dry-run    # собрать и подготовить файлы в <курс>/build/deploy, без загрузки
  python3 deploy.py --allow-dirty  # разрешить деплой с незакоммиченными изменениями (без git-тега)
  python3 deploy.py --with-debug   # вместе с release выложить и debug-сборку
  python3 deploy.py --debug-only   # только debug-сборка для телефона владельца: без CHANGELOG, версии и тега
  python3 deploy.py --config       # только config.json из config.* в local.properties, без сборки

Выкладывает release (<курс>-lab-latest.apk, для знакомых) в папку config.updates.release. Debug
(<курс>-lab-latest-debug.apk, для владельца — подпись другая, поверх release не встанет) — только по флагу,
в config.updates.debug: загрузка APK занимает почти всё время деплоя. Рядом с каждой сборкой — .update с версией,
временем сборки и sha256: по нему приложение находит обновление (lab-kit/updater).

После выкладки ставит на текущий коммит git-тег <курс>/vX.Y.Z (аннотация — раздел CHANGELOG) и пушит его
вместе с текущей веткой — иначе тег указывал бы на коммит, которого нет в origin:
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
import time
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[3] / "tools"))
import lab_env  # noqa: E402 — общее для скриптов: курсы, local.properties, версия

REPO = lab_env.REPO
JAVA_HOME = lab_env.JAVA_HOME
COURSES = lab_env.COURSES
# задаются в main() по --course
COURSE = ROOT = APK = DEBUG_APK = OUT = NAME = TITLE = None


def use_course(course):
    global COURSE, ROOT, APK, OUT, NAME, TITLE
    COURSE = course
    ROOT = REPO / course
    APK = ROOT / "app/build/outputs/apk/release/app-release.apk"
    global DEBUG_APK
    DEBUG_APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    OUT = ROOT / "build/deploy"
    NAME = f"{course}-lab-latest"
    TITLE = COURSES[course]


def local_properties():
    return lab_env.local_properties(COURSE)


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=True).stdout.strip()


def app_version():
    return lab_env.app_version(COURSE)


def changelog_section(version):
    """Раздел «## <version>» из CHANGELOG.md — что нового в этой версии."""
    text = (ROOT / "CHANGELOG.md").read_text()
    match = re.search(rf"^## {re.escape(version)}\n(.*?)(?=^## |\Z)", text, re.M | re.S)
    return match.group(1).strip() if match else None


def build(build_time, build_number, release, debug):
    """Собрать выбранные сборки с одним временем и номером сборки — они попадут в BuildConfig."""
    env = dict(os.environ, JAVA_HOME=str(JAVA_HOME))
    tasks = ([":app:assembleRelease"] if release else []) + ([":app:assembleDebug"] if debug else [])
    props = [f"-Plab.buildTime={build_time}", f"-Plab.buildNumber={build_number}"]
    result = subprocess.run(["./gradlew", *tasks, *props, "-q"], cwd=ROOT, env=env)
    if result.returncode != 0 or (release and not APK.exists()) or (debug and not DEBUG_APK.exists()):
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


def upload(url, folder_id, files):
    """POST файлов в Apps Script: кладёт их в папку folder_id, одноимённые прежние уходят в корзину."""
    request = urllib.request.Request(
        url,
        data=json.dumps({"folderId": folder_id, "files": files}).encode(),
        headers={"Content-Type": "application/json"},
    )
    # Apps Script отвечает редиректом; urllib сам идёт по нему GET-запросом и получает JSON
    # APK ~12 МБ в base64 Apps Script принимает долго: 300 с бывало мало (debug-сборка 0.16.2 не дошла)
    started = time.monotonic()
    with urllib.request.urlopen(request, timeout=600) as resp:
        body = resp.read().decode()
    seconds = time.monotonic() - started
    try:
        result = json.loads(body)
    except json.JSONDecodeError:
        sys.exit("Скрипт ответил не JSON (доступ «Все»? новая версия развёрнута?):\n" + body[:300])
    if not result.get("ok"):
        sys.exit("Скрипт отказал: " + result.get("error", body[:300]) + " — см. docs/setup/DEPLOY.md, permissions.json")
    # старый скрипт не знает folderId и молча кладёт всё в свою папку
    if result.get("folderId") != folder_id:
        sys.exit("Скрипт не знает folderId — разверни новую версию кода из docs/setup/DEPLOY.md")
    for f in result["files"]:
        print(f"  {f['name']}: {f['url']}")
    print(f"  загружено за {seconds:.0f} с, запрос {len(request.data) / 1_000_000:.1f} МБ")


def folders(props):
    """Куда класть сборки: папки release и debug из конфига курса — их же приложение читает в config.json."""
    release = props.get("config.updates.release")
    debug = props.get("config.updates.debug")
    if not release or not debug:
        sys.exit("Нет config.updates.release/debug в local.properties — см. docs/setup/DEPLOY.md")
    return release, debug


def course_config(props):
    """config.json — его читает приложение (lab-kit/config/CourseConfig); поля только добавляем."""
    updates = {k: props[f"config.updates.{k}"] for k in ("release", "debug") if props.get(f"config.updates.{k}")}
    return json.dumps({"updates": updates}, indent=2, ensure_ascii=False) + "\n"


def deploy_config(url, props, dry_run):
    folder = props.get("config.folder")
    if not folder:
        sys.exit("Нет config.folder в local.properties — см. docs/setup/DEPLOY.md")
    text = course_config(props)
    print(text, end="")
    if dry_run:
        return
    upload(url, folder, [file_entry("config.json", "application/json", text.encode())])
    print("Конфиг выложен: приложения прочитают его при следующей проверке обновлений.")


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
    debug_flags = parser.add_mutually_exclusive_group()
    debug_flags.add_argument("--with-debug", action="store_true")
    debug_flags.add_argument("--debug-only", action="store_true")
    parser.add_argument("--config", action="store_true")
    args = parser.parse_args()
    with_release = not args.debug_only
    with_debug = args.with_debug or args.debug_only
    use_course(args.course)
    props = local_properties()
    url = props.get("deploy.url")
    if not url and not args.dry_run:
        sys.exit("Нет deploy.url в local.properties — см. docs/setup/DEPLOY.md")
    if args.config:
        deploy_config(url, props, args.dry_run)
        return
    release_folder, debug_folder = folders(props)

    version = app_version()
    dirty = bool(git("status", "--porcelain"))
    tag = f"{args.course}/v{version}"
    tagged = subprocess.run(["git", "rev-list", "-n", "1", tag], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    # что нового — раздел CHANGELOG текущей версии; для --debug-only его может ещё не быть
    notes = changelog_section(version)
    if with_release:
        # релиз для знакомых — только с описанием изменений, закоммиченный и с новой версией
        if notes is None:
            sys.exit(f"В CHANGELOG.md нет раздела «## {version}» — сначала опиши изменения")
        if dirty and not args.allow_dirty:
            sys.exit("Есть незакоммиченные изменения — закоммить или запусти с --allow-dirty")
        if tagged and tagged != git("rev-parse", "HEAD"):
            sys.exit(f"Тег {tag} уже стоит на другом коммите — подними appVersion и допиши CHANGELOG")

    build_time = int(datetime.datetime.now(datetime.timezone.utc).timestamp())
    print(f"Сборка {' и '.join(['release'] * with_release + ['debug'] * with_debug)} {version}…")
    # номер сборки — число коммитов: растёт с каждым изменением, его видно на главном экране
    build_number = int(git("rev-list", "--count", "HEAD"))
    build(build_time, build_number, with_release, with_debug)
    head = git("rev-parse", "--short", "HEAD")
    commit = head + ("+dirty" if dirty else "")

    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob(f"{NAME}*"):  # чтобы рядом не лежала сборка от прошлого запуска
        old.unlink()
    groups = []
    if with_release:
        release_bytes = APK.read_bytes()
        release_update = update_meta(version, build_time, build_number, commit, release_bytes, f"{NAME}.apk", notes)
        md = metadata(version, notes, head, dirty)
        (OUT / f"{NAME}.apk").write_bytes(release_bytes)
        (OUT / f"{NAME}.update").write_text(release_update)
        (OUT / f"{NAME}.md").write_text(md)
        groups.append((release_folder, [
            file_entry(f"{NAME}.apk", APK_MIME, release_bytes),
            file_entry(f"{NAME}.update", "text/plain", release_update.encode()),
            file_entry(f"{NAME}.md", "text/markdown", md.encode()),
        ]))
    if with_debug:
        debug_name = f"{NAME}-debug"
        debug_bytes = DEBUG_APK.read_bytes()
        debug_update = update_meta(version, build_time, build_number, commit, debug_bytes, f"{debug_name}.apk", notes)
        (OUT / f"{debug_name}.apk").write_bytes(debug_bytes)
        (OUT / f"{debug_name}.update").write_text(debug_update)
        groups.append((debug_folder, [
            file_entry(f"{debug_name}.apk", APK_MIME, debug_bytes),
            file_entry(f"{debug_name}.update", "text/plain", debug_update.encode()),
        ]))
    print(f"Готово к загрузке: {OUT}")
    if args.dry_run:
        return

    print("Загрузка в Google Диск…")
    # по группе на сборку: один запрос с двумя APK был бы тяжёлым для Apps Script
    for folder, files in groups:
        upload(url, folder, files)
    if args.debug_only:
        print(f"Debug-сборка {version} ({commit}) выложена: телефон найдёт её при старте или по тапу на версию.")
        return
    print(f"Версия {version} ({commit}) выложена.")
    if dirty:
        print(f"Тег {tag} не ставлю: есть незакоммиченные изменения.")
    elif not tagged:
        git("tag", "-a", tag, "-m", f"{TITLE} {version}\n\n{notes}")
        git("push", "origin", "HEAD", tag)
        print(f"Поставлен тег {tag}, запушены он и ветка.")


APK_MIME = "application/vnd.android.package-archive"

if __name__ == "__main__":
    main()

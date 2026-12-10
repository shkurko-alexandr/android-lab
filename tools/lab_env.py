"""Общее для Python-скриптов (skills test-deploy, read-feedback): курсы, пути, local.properties, версия.

    sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[3] / "tools"))
    import lab_env
"""
import os
import pathlib
import re

REPO = pathlib.Path(__file__).resolve().parents[1]


def _java_home():
    """JDK из Android Studio: путь по умолчанию — в tools/env.sh, одном месте для shell и Python."""
    if os.environ.get("JAVA_HOME"):
        return pathlib.Path(os.environ["JAVA_HOME"])
    default = re.search(r'JAVA_HOME:-([^}]+)\}', (REPO / "tools/env.sh").read_text()).group(1)
    return pathlib.Path(default.replace("$HOME", str(pathlib.Path.home())))


JAVA_HOME = _java_home()
COURSES = {"coroutines": "Coroutines Lab", "compose": "Compose Lab"}


def course_root(course):
    return REPO / course


def local_properties(course):
    """Секреты и адреса курса (docs/setup/DEPLOY.md, «Секреты»); нет файла — пусто."""
    props = {}
    path = course_root(course) / "local.properties"
    for line in path.read_text().splitlines() if path.exists() else []:
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            props[key.strip()] = value.strip()
    return props


def app_version(course):
    """`val appVersion = "0.16.7"` из <курс>/app/build.gradle.kts."""
    text = (course_root(course) / "app/build.gradle.kts").read_text()
    return re.search(r'val appVersion = "([^"]+)"', text).group(1)

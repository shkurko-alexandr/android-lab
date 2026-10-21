#!/usr/bin/env python3
"""Сводка отзывов о карточках из Google-таблицы (docs/FEEDBACK.md).

Таблица открыта по ссылке на чтение; ссылка — feedback.sheetUrl в <курс>/local.properties.
У каждого курса своя таблица: --course coroutines (по умолчанию) или --course compose.
Отзывы лежат по листам минорных версий («0.14.X»); по умолчанию — лист текущей версии курса, другой — --sheet.
  python3 read_feedback.py              # сводка новых: ниже последней отметки «разобрано»
  python3 read_feedback.py --all        # все отзывы
  python3 read_feedback.py --since 2026-10-20   # с этой даты
  python3 read_feedback.py --mark       # дописать отметку «разобрано» — после разбора
  python3 read_feedback.py --raw        # все строки как есть
  python3 read_feedback.py --csv file.csv       # из файла («Отправить отзывы файлом»)
"""
import argparse
import csv
import datetime
import io
import pathlib
import re
import statistics
import sys
import urllib.parse
import urllib.request
from collections import defaultdict

REPO = pathlib.Path(__file__).resolve().parents[3]
ROOT = REPO / "coroutines"  # меняется по --course
TEST_USERS = {"Claude"}  # тестовые строки проверки, в сводку не берём
# Строка-отметка «разобрано до сюда»: её дописывает --mark, новые отзывы — те, что ниже последней такой строки.
# Считаем по положению строки, а не по времени: отзыв из офлайн-очереди придёт позже со старым timestamp.
REVIEW_USER = "review"


def local_properties():
    props = {}
    path = ROOT / "local.properties"
    if path.exists():
        for line in path.read_text().splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                key, value = line.split("=", 1)
                props[key.strip()] = value.strip()
    return props


def app_version():
    text = (ROOT / "app/build.gradle.kts").read_text()
    return re.search(r'val appVersion = "([^"]+)"', text).group(1)


def sheet_of(version):
    """Лист таблицы для версии: все патчи минорной версии — на одном листе, 0.14.2 → «0.14.X»."""
    major, minor = version.split(".")[:2]
    return f"{major}.{minor}.X"


def fetch_csv(sheet):
    """CSV листа [sheet] через выгрузку Google Visualization: …/gviz/tq?tqx=out:csv&sheet=<лист>."""
    sheet_url = local_properties().get("feedback.sheetUrl")
    match = re.search(r"/spreadsheets/d/([\w-]+)", sheet_url or "")
    if not match:
        sys.exit("Нет feedback.sheetUrl (ссылка на таблицу) в local.properties — см. docs/FEEDBACK.md")
    query = urllib.parse.urlencode({"tqx": "out:csv", "sheet": sheet})
    export = f"https://docs.google.com/spreadsheets/d/{match.group(1)}/gviz/tq?{query}"
    with urllib.request.urlopen(export, timeout=30) as resp:
        text = resp.read().decode("utf-8")
    if text.lstrip().startswith("<"):
        sys.exit("Вместо CSV пришла страница входа: открой таблицу по ссылке — «Все, у кого есть ссылка» → «Читатель»")
    return text


def mark(sheet):
    """Дописать строку-отметку на лист [sheet] через тот же Apps Script, что принимает отзывы (feedback.url).
    Лист скрипт выбирает по appVersion — передаём версию этого листа."""
    url = local_properties().get("feedback.url")
    if not url:
        sys.exit("Нет feedback.url (адрес скрипта) в local.properties — см. docs/FEEDBACK.md")
    now = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    version = sheet.replace(".X", ".0")
    fields = {"timestamp": now, "appVersion": version, "user": REVIEW_USER, "comment": "last review"}
    body = urllib.parse.urlencode(fields | {"_columns": ",".join(fields)})
    with urllib.request.urlopen(url, data=body.encode(), timeout=30) as resp:
        print(f"Отметка на листе {sheet}, {now}: {resp.read().decode().strip()}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--course", choices=["coroutines", "compose"], default="coroutines")
    parser.add_argument("--sheet", help="лист таблицы, например 0.13.X; по умолчанию — текущая версия курса")
    parser.add_argument("--since", help="только отзывы с этой даты, YYYY-MM-DD")
    parser.add_argument("--all", action="store_true", help="все отзывы, а не только ниже последней отметки")
    parser.add_argument("--mark", action="store_true", help="дописать отметку «разобрано» и выйти")
    parser.add_argument("--raw", action="store_true", help="все строки без сводки")
    parser.add_argument("--csv", help="читать из CSV-файла вместо таблицы")
    args = parser.parse_args()
    global ROOT
    ROOT = REPO / args.course
    sheet = args.sheet or sheet_of(app_version())
    if args.mark:
        mark(sheet)
        return

    text = pathlib.Path(args.csv).read_text() if args.csv else fetch_csv(sheet)
    rows = list(csv.DictReader(io.StringIO(text)))
    if not args.csv:
        # Нет такого листа — Google молча отдаёт первый лист: проверяем, что версии строк — с этого листа
        foreign = {r.get("appVersion", "") for r in rows} - {""}
        foreign = {v for v in foreign if sheet_of(v) != sheet}
        if foreign:
            sys.exit(f"Листа {sheet} нет в таблице (пришли версии {', '.join(sorted(foreign))}) — укажи --sheet")
        print(f"Лист {sheet}")
    marks = [i for i, r in enumerate(rows) if r.get("user") == REVIEW_USER]
    if marks:
        print(f"Последняя отметка «разобрано»: {rows[marks[-1]]['timestamp'][:16]}" + (" (--all: показаны все)" if args.all else ""))
        if not args.all:
            rows = rows[marks[-1] + 1 :]
    else:
        print("Отметок «разобрано» ещё нет — показаны все.")
    rows = [r for r in rows if r.get("user") not in TEST_USERS | {REVIEW_USER}]
    if args.since:
        rows = [r for r in rows if r.get("timestamp", "") >= args.since]

    if args.raw:
        for r in rows:
            print(" | ".join(f"{k}={v}" for k, v in r.items() if v))
        return

    if not rows:
        print("Отзывов нет.")
        return

    people = sorted({r["user"] or "аноним " + r["installId"] for r in rows})
    versions = defaultdict(int)
    for r in rows:
        versions[r["appVersion"]] += 1
    print(f"Отзывов: {len(rows)} от {len(people)} чел.: {', '.join(people)}")
    print("По версиям: " + ", ".join(f"{v} — {n}" for v, n in sorted(versions.items())))
    print(f"Период: {min(r['timestamp'] for r in rows)} … {max(r['timestamp'] for r in rows)}")

    cards = defaultdict(list)
    for r in rows:
        cards[(r["part"], r["topic"], r["cardId"])].append(r)

    names = [("textRating", "текст"), ("analogyRating", "аналогия"), ("codeRating", "код")]

    def scores(r):
        return [int(r[key]) for key, _ in names if r.get(key, "").isdigit()]

    def avg(items):
        """Средняя по всем оценкам частей; карточки только с комментариями — первыми (0): их надо прочитать."""
        values = [v for r in items for v in scores(r)]
        return statistics.mean(values) if values else 0

    def parts(r):
        """«текст 4 · аналогия 3 · код 5»; пустые пропускаем, ничего нет — «без оценки»."""
        marks = [f"{name} {r[key]}" for key, name in names if r.get(key, "").isdigit()]
        return " · ".join(marks) if marks else "без оценки"

    # Слабые части по всем отзывам: где в среднем ниже — туда смотреть в первую очередь
    for key, name in names:
        values = [int(r[key]) for r in rows if r.get(key, "").isdigit()]
        if values:
            print(f"Оценка части «{name}»: {statistics.mean(values):.1f} ({len(values)} оценок)")

    print("\nКарточки, от худших к лучшим (средняя по частям · отзывов · раздел › тема › карточка):")
    for (part, topic, card), items in sorted(cards.items(), key=lambda kv: (avg(kv[1]), -len(kv[1]))):
        score = f"{avg(items):.1f}" if avg(items) else "—"
        print(f"\n{score} · {len(items)} · {part} › {topic} › {card}")
        for r in items:
            who = r["user"] or "аноним " + r["installId"]
            text = " / ".join(line.strip() for line in r["comment"].splitlines() if line.strip())
            comment = f" — {text}" if text else ""
            print(f"    {parts(r)} — {who}, {r['appVersion']}, {r['timestamp'][:10]}{comment}")


if __name__ == "__main__":
    main()

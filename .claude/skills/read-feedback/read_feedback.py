#!/usr/bin/env python3
"""Сводка отзывов о карточках из Google-таблицы (docs/FEEDBACK.md).

Таблица открыта по ссылке на чтение; ссылка — feedback.sheetUrl в local.properties.
  python3 read_feedback.py              # сводка
  python3 read_feedback.py --since 2026-10-20   # только новые
  python3 read_feedback.py --raw        # все строки как есть
  python3 read_feedback.py --csv file.csv       # из файла («Отправить отзывы файлом»)
"""
import argparse
import csv
import io
import pathlib
import re
import statistics
import sys
import urllib.request
from collections import defaultdict

ROOT = pathlib.Path(__file__).resolve().parents[3]
TEST_USERS = {"Claude"}  # тестовые строки проверки, в сводку не берём


def local_properties():
    props = {}
    path = ROOT / "local.properties"
    if path.exists():
        for line in path.read_text().splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                key, value = line.split("=", 1)
                props[key.strip()] = value.strip()
    return props


def fetch_csv():
    """CSV первого листа через встроенную выгрузку Google: …/spreadsheets/d/<id>/export?format=csv."""
    sheet_url = local_properties().get("feedback.sheetUrl")
    match = re.search(r"/spreadsheets/d/([\w-]+)", sheet_url or "")
    if not match:
        sys.exit("Нет feedback.sheetUrl (ссылка на таблицу) в local.properties — см. docs/FEEDBACK.md")
    export = f"https://docs.google.com/spreadsheets/d/{match.group(1)}/export?format=csv"
    with urllib.request.urlopen(export, timeout=30) as resp:
        text = resp.read().decode("utf-8")
    if text.lstrip().startswith("<"):
        sys.exit("Вместо CSV пришла страница входа: открой таблицу по ссылке — «Все, у кого есть ссылка» → «Читатель»")
    return text


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--since", help="только отзывы с этой даты, YYYY-MM-DD")
    parser.add_argument("--raw", action="store_true", help="все строки без сводки")
    parser.add_argument("--csv", help="читать из CSV-файла вместо таблицы")
    args = parser.parse_args()

    text = pathlib.Path(args.csv).read_text() if args.csv else fetch_csv()
    rows = [r for r in csv.DictReader(io.StringIO(text)) if r.get("user") not in TEST_USERS]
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

    def avg(items):
        return statistics.mean(int(r["rating"]) for r in items if r["rating"].isdigit())

    print("\nКарточки, от худших к лучшим (средняя · отзывов · раздел › тема › карточка):")
    for (part, topic, card), items in sorted(cards.items(), key=lambda kv: (avg(kv[1]), -len(kv[1]))):
        print(f"\n{avg(items):.1f} · {len(items)} · {part} › {topic} › {card}")
        for r in items:
            who = r["user"] or "аноним " + r["installId"]
            text = " / ".join(line.strip() for line in r["comment"].splitlines() if line.strip())
            comment = f" — {text}" if text else ""
            print(f"    {r['rating']}★ {who}, {r['appVersion']}, {r['timestamp'][:10]}{comment}")


if __name__ == "__main__":
    main()

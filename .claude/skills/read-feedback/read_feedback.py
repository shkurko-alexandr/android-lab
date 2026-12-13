#!/usr/bin/env python3
"""Сводка отзывов из Google-таблицы курса (docs/setup/FEEDBACK.md).

Таблица открыта по ссылке на чтение; ссылка — feedback.sheetUrl в <курс>/local.properties.
У каждого курса своя таблица: --course coroutines (по умолчанию) или --course compose.
Два листа: inbox — неразобранное, archive — разобранное. Запуск показывает inbox и запоминает показанные
строки; --archive переносит их на archive, отзывы, пришедшие во время разбора, остаются на inbox.
  python3 read_feedback.py              # сводка неразобранного
  python3 read_feedback.py --since 2026-10-20   # только с этой даты
  python3 read_feedback.py --raw        # все строки как есть
  python3 read_feedback.py --archive    # после разбора: показанное — на archive
  python3 read_feedback.py --archive --keep launch-vs-async   # кроме отзывов на эту карточку (опыт)
  python3 read_feedback.py --sheet archive      # прочитать архив
  python3 read_feedback.py --csv file.csv       # из файла с телефона (files/feedback_history.csv через run-as)
"""
import argparse
import csv
import io
import json
import pathlib
import re
import statistics
import sys
import urllib.parse
import urllib.request
from collections import defaultdict

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[3] / "tools"))
import lab_env  # noqa: E402 — общее для скриптов: курсы, local.properties, версия

COURSE = "coroutines"  # меняется по --course
INBOX = "inbox"
TEST_USERS = {"Claude"}  # тестовые строки проверки: в сводку не берём, в архив уносим
# Отметка «разобрано до сюда» старой схемы (лист на версию): есть на inbox — значит, migrate() ещё не запускали
REVIEW_USER = "review"


def local_properties():
    return lab_env.local_properties(COURSE)


def shown_file():
    """Какие строки inbox показал последний запуск — их и перенесёт --archive. В build/: не в git."""
    return lab_env.course_root(COURSE) / "build" / "feedback-shown.json"


def row_key(row):
    """Ключ строки для Apps Script: время отзыва и id установки — у одного телефона два отзыва в ту же секунду не бывает."""
    return f"{row.get('timestamp', '')}|{row.get('installId', '')}"


def fetch_csv(sheet):
    """CSV листа [sheet] через выгрузку Google Visualization: …/gviz/tq?tqx=out:csv&sheet=<лист>."""
    sheet_url = local_properties().get("feedback.sheetUrl")
    match = re.search(r"/spreadsheets/d/([\w-]+)", sheet_url or "")
    if not match:
        sys.exit("Нет feedback.sheetUrl (ссылка на таблицу) в local.properties — см. docs/setup/FEEDBACK.md")
    query = urllib.parse.urlencode({"tqx": "out:csv", "sheet": sheet})
    export = f"https://docs.google.com/spreadsheets/d/{match.group(1)}/gviz/tq?{query}"
    with urllib.request.urlopen(export, timeout=30) as resp:
        text = resp.read().decode("utf-8")
    if text.lstrip().startswith("<"):
        sys.exit("Вместо CSV пришла страница входа: открой таблицу по ссылке — «Все, у кого есть ссылка» → «Читатель»")
    return text


def archive(keep):
    """Перенести на archive строки, которые показал последний запуск, кроме отзывов на карточки и опыты [keep].
    Переносит Apps Script (feedback.url) — служебное поле _action=archive."""
    path = shown_file()
    if not path.exists():
        sys.exit("Нечего переносить: сначала прочитай отзывы — read_feedback.py без --archive")
    shown = json.loads(path.read_text())
    kept = [r for r in shown if r["cardId"] in keep]
    keys = [r["key"] for r in shown if r["cardId"] not in keep]
    url = local_properties().get("feedback.url")
    if not url:
        sys.exit("Нет feedback.url (адрес скрипта) в local.properties — см. docs/setup/FEEDBACK.md")
    body = urllib.parse.urlencode({"_action": "archive", "keys": json.dumps(keys)})
    with urllib.request.urlopen(url, data=body.encode(), timeout=60) as resp:
        answer = resp.read().decode().strip()
    print(f"На archive перенесено: {answer} из {len(keys)}" + (f"; оставлено на inbox: {len(kept)}" if kept else ""))
    if answer != str(len(keys)):
        print("Перенесено не всё: строки могли поменять руками в таблице — проверь inbox")
    path.unlink()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--course", choices=lab_env.COURSES, default="coroutines")
    parser.add_argument("--sheet", default=INBOX, help="лист таблицы: inbox (по умолчанию) или archive")
    parser.add_argument("--since", help="только отзывы с этой даты, YYYY-MM-DD")
    parser.add_argument("--archive", action="store_true", help="перенести показанное прошлым запуском на archive")
    parser.add_argument("--keep", action="append", default=[], help="с --archive: оставить на inbox отзывы на этот cardId")
    parser.add_argument("--raw", action="store_true", help="все строки без сводки")
    parser.add_argument("--csv", help="читать из CSV-файла вместо таблицы")
    args = parser.parse_args()
    global COURSE
    COURSE = args.course
    if args.archive:
        archive(set(args.keep))
        return

    text = pathlib.Path(args.csv).read_text() if args.csv else fetch_csv(args.sheet)
    rows = list(csv.DictReader(io.StringIO(text)))
    if not args.csv:
        # Нет такого листа — Google молча отдаёт первый; старые листы узнаём по отметкам «разобрано»
        if any(r.get("user") == REVIEW_USER for r in rows):
            sys.exit(f"Листа {args.sheet} нет — в таблице старые листы по версиям: запусти migrate() (docs/setup/FEEDBACK.md)")
        print(f"Лист {args.sheet}")
    tests = [r for r in rows if r.get("user") in TEST_USERS]
    rows = [r for r in rows if r.get("user") not in TEST_USERS]
    if args.since:
        rows = [r for r in rows if r.get("timestamp", "") >= args.since]
    if not args.csv and args.sheet == INBOX:
        shown = [{"key": row_key(r), "cardId": r.get("cardId", "")} for r in rows + tests]
        shown_file().parent.mkdir(exist_ok=True)
        shown_file().write_text(json.dumps(shown, ensure_ascii=False))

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
        cards[(r.get("kind", ""), r["part"], r["topic"], r["cardId"])].append(r)

    names = [("textRating", "текст"), ("analogyRating", "аналогия"), ("codeRating", "код"), ("traceRating", "таймлайн и лог")]

    def scores(r):
        return [int(r[key]) for key, _ in names if r.get(key, "").isdigit()]

    def avg(items):
        """Средняя по всем оценкам частей; карточки только с комментариями — первыми (0): их надо прочитать."""
        values = [v for r in items for v in scores(r)]
        return statistics.mean(values) if values else 0

    def parts(r):
        """«текст 4 · аналогия 3 · код 5» (у опыта ещё «таймлайн и лог»); пустые пропускаем, ничего нет — «без оценки»."""
        marks = [f"{name} {r[key]}" for key, name in names if r.get(key, "").isdigit()]
        return " · ".join(marks) if marks else "без оценки"

    # Слабые части по всем отзывам: где в среднем ниже — туда смотреть в первую очередь
    for key, name in names:
        values = [int(r[key]) for r in rows if r.get(key, "").isdigit()]
        if values:
            print(f"Оценка части «{name}»: {statistics.mean(values):.1f} ({len(values)} оценок)")

    print("\nОт худших к лучшим (средняя по частям · отзывов · вид · раздел › тема › код):")
    for (kind, part, topic, card), items in sorted(cards.items(), key=lambda kv: (avg(kv[1]), -len(kv[1]))):
        score = f"{avg(items):.1f}" if avg(items) else "—"
        # номер на экране — из последнего отзыва: он сдвигается, когда добавляют темы и карточки
        number = max(items, key=lambda r: r["timestamp"]).get("number", "")
        print(f"\n{score} · {len(items)} · {kind or 'theory'} · {part} › {topic} › {card}" + (f" · {number}" if number else ""))
        for r in items:
            who = r["user"] or "аноним " + r["installId"]
            text = " / ".join(line.strip() for line in r["comment"].splitlines() if line.strip())
            comment = f" — {text}" if text else ""
            print(f"    {parts(r)} — {who}, {r['appVersion']}, {r['timestamp'][:10]}{comment}")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Время прохождения уроков CRL (эксперимент): снять с телефона и посчитать.

Приложение пишет посещения шагов в files/lesson_times.csv (LessonTimeLog). Скрипт читает файл через run-as
(только чтение, нужна debug-сборка) и печатает по урокам: время урока за заход (медиана, максимум) и по шагам.

  tools/lesson_times.py --serial 3964b9eb            # с телефона
  tools/lesson_times.py --serial emulator-5554 --save /tmp/times.csv
  tools/lesson_times.py --csv /tmp/times.csv --version 0.40.1

Заход — одно открытие урока; время шага в заходе — сумма его посещений (листал туда-обратно — складывается).
Полный заход — на каждом шаге урока (их число — колонка steps) пробыл хотя бы секунду; время урока —
по полным заходам. Шаг, который ни разу не открывали, в таблицу не попадает — его не видно и в данных.
"""
import argparse
import csv
import io
import os
import statistics
import subprocess
import sys
from collections import defaultdict

PACKAGE = "shkurko.lab.coroutines"
FILE = "files/lesson_times.csv"
SEEN_MS = 1000  # меньше секунды — пролистал, а не прошёл


def read_rows(args):
    if args.csv:
        with open(args.csv, encoding="utf-8") as f:
            text = f.read()
    else:
        adb = os.environ.get("ADB", os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"))
        serial = args.serial or os.environ.get("ANDROID_SERIAL", "emulator-5554")
        result = subprocess.run([adb, "-s", serial, "exec-out", "run-as", PACKAGE, "cat", FILE],
                                capture_output=True, text=True)
        text = result.stdout
        if result.returncode != 0 or not text.startswith("session,"):
            sys.exit(f"не прочитать {FILE} на {serial}: {(result.stderr or text).strip() or 'файла нет — уроки не открывали'}")
    if args.save:
        with open(args.save, "w", encoding="utf-8") as f:
            f.write(text)
    rows = list(csv.DictReader(io.StringIO(text)))
    if args.version:
        rows = [r for r in rows if r["version"] == args.version]
    return rows


def mmss(ms):
    s = round(ms / 1000)
    return f"{s // 60}:{s % 60:02d}"


def report(rows):
    # урок → заход → шаг → мс; порядок шагов — по номеру шага в уроке
    sessions = defaultdict(lambda: defaultdict(lambda: defaultdict(int)))
    order = defaultdict(dict)
    versions = defaultdict(set)
    size = {}
    for r in rows:
        lesson, step_id = r["lesson"], r["stepId"]
        sessions[lesson][r["session"]][step_id] += int(r["millis"])
        order[lesson].setdefault(step_id, int(r["step"]))
        versions[lesson].add(r["version"])
        size[(lesson, r["session"])] = int(r["steps"])
    for lesson in sessions:  # в порядке первого появления в файле
        steps = sorted(order[lesson], key=order[lesson].get)
        by_session = sessions[lesson]
        full = [s for key, s in by_session.items()
                if sum(ms >= SEEN_MS for ms in s.values()) == size[(lesson, key)]]
        print(f"Урок {lesson} · версии {', '.join(sorted(versions[lesson]))} · "
              f"заходов {len(by_session)}, полных {len(full)}")
        if full:
            totals = [sum(s.values()) for s in full]
            print(f"  время урока: медиана {mmss(statistics.median(totals))}, макс {mmss(max(totals))}")
        else:
            print("  время урока: полных заходов нет")
        print(f"  {'шаг':<4}{'код':<38}{'медиана':>8}{'макс':>7}{'заходов':>9}")
        for step in steps:
            times = [s[step] for s in by_session.values() if s.get(step, 0) >= SEEN_MS]
            if not times:
                print(f"  {order[lesson][step] + 1:<4}{step:<38}{'—':>8}{'—':>7}{0:>9}")
                continue
            print(f"  {order[lesson][step] + 1:<4}{step:<38}{mmss(statistics.median(times)):>8}"
                  f"{mmss(max(times)):>7}{len(times):>9}")
        print()


def main():
    p = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    p.add_argument("--serial", help="устройство adb (по умолчанию $ANDROID_SERIAL или emulator-5554)")
    p.add_argument("--csv", help="готовый файл вместо adb")
    p.add_argument("--save", help="сохранить снятый CSV сюда")
    p.add_argument("--version", help="только эта версия приложения")
    rows = read_rows(p.parse_args())
    if not rows:
        sys.exit("записей нет")
    report(rows)


if __name__ == "__main__":
    main()

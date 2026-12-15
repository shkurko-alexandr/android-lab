#!/bin/bash
# Холодный старт до первого кадра (logcat «Displayed») с исходной историей отзывов и с засеянной на 2000 строк.
# Сеть эмулятора должна быть выключена: засеянное не уйдёт в таблицу. Исходный файл истории возвращается в конце.
source "$(dirname "$0")/common.sh"
orig=$OUT/history-orig.csv big=$OUT/history-big.csv
A exec-out run-as $PKG cat files/feedback_history.csv > "$orig"
[ -s "$orig" ] || { echo "нет истории отзывов на эмуляторе — оставь один отзыв (до «Сохранено»)"; exit 1; }
python3 - "$orig" "$big" <<'PY'
import sys
head, *rows = open(sys.argv[1]).read().strip().split("\n")
row = rows[0].rsplit(",", 1)[0]
open(sys.argv[2], "w").write(head + "\n" + "\n".join(f"{row},комментарий {i} " + "текст отзыва " * 12 for i in range(2000)) + "\n")
PY
put() { A shell "run-as $PKG sh -c 'cat > files/feedback_history.csv'" < "$1"; }
measure() {
  put "$1"
  for r in $(seq $RUNS); do
    A shell am force-stop $PKG; sleep 2; A logcat -c
    A shell am start -n $PKG/$PKG.app.MainActivity >/dev/null; sleep 28
    pid=$(A shell pidof $PKG)
    shown=$(A logcat -d | grep "Displayed $PKG" | grep -oE '\+[0-9sm]+' | head -1)
    skipped=$(A logcat -d | grep " $pid .*Skipped [0-9]* frames" | grep -oE 'Skipped [0-9]+' | awk '{s+=$2} END {print s+0}')
    echo "$2 $r $shown $skipped"
  done
}
echo "history run displayed app_skipped_frames"
measure "$orig" small
measure "$big" big
put "$orig"
A shell am force-stop $PKG

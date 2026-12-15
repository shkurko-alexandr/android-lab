#!/bin/bash
# Таймлайн: тема dispatchers, опыт «Блокировка в Default», действие «На Default».
# По прогону: кадры за 4 с во время опыта, % janky, кадры за 10 с после конца, CPU % в простое,
# CPU % на вкладке «Код» (контроль), CPU мс на кадр. Пульс main рисует 60 кадров/с всегда — смотреть цену кадра.
source "$(dirname "$0")/common.sh"
gfx() { A shell dumpsys gfxinfo $PKG | grep -E "$1" | head -1 | grep -oE '[0-9]+(\.[0-9]+)?' | head -1; }
echo "run during_frames_4s during_janky_pct idle_frames_10s idle_cpu_pct code_tab_cpu_pct idle_cpu_ms_per_frame"
for r in $(seq $RUNS); do
  A shell am force-stop $PKG; sleep 1
  A shell am start -W -n $PKG/$PKG.app.MainActivity >/dev/null; sleep 3
  "$T" "Опыты" >/dev/null; sleep 2
  "$T" "Dispatchers и потоки" >/dev/null; sleep 3
  # два тапа вперёд со стартового экрана — опыт 2 (4.2): тап листает по одной странице, прогресс не влияет
  A shell input tap 1000 1200; sleep 2
  A shell input tap 1000 1200; sleep 2
  A shell dumpsys gfxinfo $PKG reset >/dev/null
  "$T" "На Default" >/dev/null
  sleep 4
  df=$(gfx 'Total frames rendered'); dj=$(A shell dumpsys gfxinfo $PKG | grep 'Janky frames:' | head -1 | grep -oE '\(([0-9.]+)%' | tr -d '(%')
  sleep 12   # опыт заканчивается, таймлайн открыт
  pid=$(A shell pidof $PKG)
  tick() { A shell cat /proc/$pid/stat | awk '{print $14+$15}'; }
  A shell dumpsys gfxinfo $PKG reset >/dev/null; t0=$(tick)
  sleep 10
  t1=$(tick); idf=$(gfx 'Total frames rendered')
  # тики по 10 мс; опыт без анимации после конца кадров не рисует — делить не на что
  perframe=$(awk -v d=$((t1 - t0)) -v f="$idf" 'BEGIN { if (f > 0) printf "%.1f", d * 10 / f; else print "—" }')
  cpu=$(A shell top -b -d 1 -n 6 -p "$pid" | awk -v p="$pid" '$1==p {print $9}' | tr ',' '.' | tail -5 | awk '{s+=$1} END {printf "%.1f", s/NR}')
  "$T" "Код" >/dev/null; sleep 3
  ccpu=$(A shell top -b -d 1 -n 6 -p "$pid" | awk -v p="$pid" '$1==p {print $9}' | tr ',' '.' | tail -5 | awk '{s+=$1} END {printf "%.1f", s/NR}')
  echo "$r $df $dj $idf $cpu $ccpu $perframe"
done

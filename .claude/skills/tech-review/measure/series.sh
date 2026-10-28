#!/bin/bash
# Финальная серия A-B-A: было → стало → снова было, подряд на разогретом эмуляторе; сеть на время выключена.
#   series.sh <было.apk> <стало.apk>      результаты — в $OUT/series/
# Первые прогоны после запуска эмулятора в разы медленнее — их не брать (сначала прогнать любой замер вхолостую).
source "$(dirname "$0")/common.sh"
D=$(cd "$(dirname "$0")" && pwd)
[ -f "$1" ] && [ -f "$2" ] || { echo "series.sh <было.apk> <стало.apk>"; exit 1; }
mkdir -p "$OUT/series"
A shell svc wifi disable; A shell svc data disable
for pass in "A1:$1" "B:$2" "A2:$1"; do
  name=${pass%%:*}; apk=${pass#*:}
  A install -r "$apk" | tail -1
  "$REPO/tools/emulator/wait-idle.sh" >/dev/null
  for m in timeline opentopic coldstart; do
    echo "== $name $m"; bash "$D/$m.sh" | tee "$OUT/series/$name-$m.txt"
  done
done
A shell svc wifi enable; A shell svc data enable

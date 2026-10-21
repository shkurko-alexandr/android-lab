#!/bin/bash
# Нажать на элемент экрана по тексту (через uiautomator). До 5 попыток — эмулятор бывает медленным.
#   tools/emulator/tap.sh "Теория"
#   tools/emulator/tap.sh "Constraints" long   — долгое нажатие
# Устройство — $ANDROID_SERIAL (по умолчанию emulator-5554).
ADB=~/Library/Android/sdk/platform-tools/adb
SERIAL=${ANDROID_SERIAL:-emulator-5554}
for attempt in 1 2 3 4 5; do
  "$ADB" -s "$SERIAL" shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  XY=$("$ADB" -s "$SERIAL" shell cat /sdcard/ui.xml | python3 -c "
import sys, re
x = sys.stdin.read(); t = sys.argv[1]
for m in re.finditer(r'text=\"([^\"]*)\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"', x):
    if m.group(1) == t or (t in m.group(1) and len(m.group(1)) < len(t) + 3):
        a, b, c, d = map(int, m.groups()[1:]); print((a + c) // 2, (b + d) // 2); break
" "$1")
  if [ -n "$XY" ]; then
    # долгое нажатие — свайп на месте длиной 800 мс
    if [ "$2" = long ]; then "$ADB" -s "$SERIAL" shell input swipe $XY $XY 800; else "$ADB" -s "$SERIAL" shell input tap $XY; fi
    echo "tap $1"; exit 0
  fi
  sleep 1
done
echo "not found: $1"; exit 1

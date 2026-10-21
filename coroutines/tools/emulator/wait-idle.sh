#!/bin/bash
# Подготовить эмулятор к проверке: разбудить, не давать экрану гаснуть и дождаться, пока спадёт нагрузка
# (сразу после установки APK система занята, и тапы/скриншоты дают ANR и пустые экраны).
ADB=~/Library/Android/sdk/platform-tools/adb
SERIAL=${ANDROID_SERIAL:-emulator-5554}
A() { "$ADB" -s "$SERIAL" "$@"; }
A shell input keyevent KEYCODE_WAKEUP
A shell svc power stayon true
for i in $(seq 40); do
  LOAD=$(A shell cat /proc/loadavg | cut -d' ' -f1)
  awk -v l="$LOAD" 'BEGIN { exit !(l < 2.0) }' && break
  sleep 5
done
echo "load $LOAD"

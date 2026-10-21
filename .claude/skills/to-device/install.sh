#!/bin/bash
# Собрать debug-сборку и поставить на устройство. По умолчанию — телефон (Xiaomi), иначе:
#   install.sh emulator | phone | <serial>
set -e
ROOT="$(cd "$(dirname "$0")/../../.." && pwd)/coroutines"
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
PHONE=3964b9eb

case "${1:-phone}" in
  phone) SERIAL=$PHONE ;;
  emulator) SERIAL=$("$ADB" devices | awk '/^emulator-/{print $1; exit}') ;;
  *) SERIAL=$1 ;;
esac

if [ -z "$SERIAL" ] || ! "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device$"; then
  echo "Устройство «${1:-phone}» не подключено. Сейчас подключены:"; "$ADB" devices -l | tail -n +2
  exit 1
fi

cd "$ROOT"
echo "Сборка и установка на ${SERIAL}…"
if ! OUT=$(ANDROID_SERIAL=$SERIAL ./gradlew :app:installDebug 2>&1); then
  echo "$OUT" | grep -E "INSTALL_|error|FAILED" | head -5
  echo "$OUT" | grep -q INSTALL_FAILED_USER_RESTRICTED && echo "→ На Xiaomi нужно нажать «Установить» на экране телефона и повторить."
  echo "$OUT" | grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE && echo "→ На устройстве сборка с другой подписью (release): удалить приложение вручную и повторить."
  exit 1
fi
"$ADB" -s "$SERIAL" shell dumpsys package shkurko.lab.coroutines | grep -m2 -E "versionName|lastUpdateTime" | sed 's/^ */  /'

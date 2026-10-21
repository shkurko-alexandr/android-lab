#!/bin/bash
# Собрать debug-сборку курса и поставить на устройство. По умолчанию — Coroutines Lab на телефон (Xiaomi):
#   install.sh [emulator | phone | <serial>] [coroutines | compose]   — аргументы в любом порядке
set -e
REPO="$(cd "$(dirname "$0")/../../.." && pwd)"
COURSE=coroutines
DEVICE=phone
for arg in "$@"; do
  case "$arg" in
    coroutines|compose) COURSE=$arg ;;
    *) DEVICE=$arg ;;
  esac
done
ROOT="$REPO/$COURSE"
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
PHONE=3964b9eb

case "$DEVICE" in
  phone) SERIAL=$PHONE ;;
  emulator) SERIAL=$("$ADB" devices | awk '/^emulator-/{print $1; exit}') ;;
  *) SERIAL=$1 ;;
esac

if [ -z "$SERIAL" ] || ! "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device$"; then
  echo "Устройство «$DEVICE» не подключено. Сейчас подключены:"; "$ADB" devices -l | tail -n +2
  exit 1
fi

cd "$ROOT"
echo "Сборка $COURSE и установка на ${SERIAL}…"
install() { ANDROID_SERIAL=$SERIAL ./gradlew :app:installDebug 2>&1; }
# первая установка на «уснувший» эмулятор иногда падает без причины — один повтор
if ! OUT=$(install) && { echo "$OUT" | grep -q INSTALL_FAILED || ! OUT=$(install); }; then
  echo "$OUT" | grep -E "INSTALL_|error|FAILED" | head -5
  echo "$OUT" | grep -q INSTALL_FAILED_USER_RESTRICTED && echo "→ На Xiaomi нужно нажать «Установить» на экране телефона и повторить."
  echo "$OUT" | grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE && echo "→ На устройстве сборка с другой подписью (release): удалить приложение вручную и повторить."
  exit 1
fi
"$ADB" -s "$SERIAL" shell dumpsys package "shkurko.lab.$COURSE" | grep -m2 -E "versionName|lastUpdateTime" | sed 's/^ */  /'

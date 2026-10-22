#!/bin/bash
# Собрать debug-сборку курса и поставить на устройство. По умолчанию — Coroutines Lab на телефон (Xiaomi):
#   install.sh [emulator | phone | <serial>] [coroutines | compose | all]   — аргументы в любом порядке
# all — все курсы по очереди; сбой одного не останавливает остальные.
set -e
REPO="$(cd "$(dirname "$0")/../../.." && pwd)"
ALL_COURSES="coroutines compose"
COURSES=coroutines
DEVICE=phone
for arg in "$@"; do
  case "$arg" in
    coroutines|compose) COURSES=$arg ;;
    all) COURSES=$ALL_COURSES ;;
    *) DEVICE=$arg ;;
  esac
done
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
PHONE=3964b9eb

case "$DEVICE" in
  phone) SERIAL=$PHONE ;;
  emulator) SERIAL=$("$ADB" devices | awk '/^emulator-/{print $1; exit}') ;;
  *) SERIAL=$DEVICE ;;
esac

if [ -z "$SERIAL" ] || ! "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device$"; then
  echo "Устройство «$DEVICE» не подключено. Сейчас подключены:"; "$ADB" devices -l | tail -n +2
  exit 1
fi

# Собрать и поставить один курс; 1 — не получилось (причина уже напечатана)
install_course() {
  local course=$1
  cd "$REPO/$course"
  echo "Сборка $course и установка на ${SERIAL}…"
  # время сборки — для автообновления: приложение сравнивает его с выложенным на Диск (docs/DEPLOY.md)
  install() {
    ANDROID_SERIAL=$SERIAL ./gradlew :app:installDebug -Plab.buildTime="$(date +%s)" \
      -Plab.buildNumber="$(git rev-list --count HEAD)" 2>&1
  }
  # первая установка на «уснувший» эмулятор иногда падает без причины — один повтор
  if ! OUT=$(install) && { echo "$OUT" | grep -q INSTALL_FAILED || ! OUT=$(install); }; then
    echo "$OUT" | grep -E "INSTALL_|error|FAILED" | head -5
    echo "$OUT" | grep -q INSTALL_FAILED_USER_RESTRICTED && echo "→ На Xiaomi нужно нажать «Установить» на экране телефона и повторить."
    echo "$OUT" | grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE && echo "→ На устройстве сборка с другой подписью (release): удалить приложение вручную и повторить."
    return 1
  fi
  "$ADB" -s "$SERIAL" shell dumpsys package "shkurko.lab.$course" | grep -m2 -E "versionName|lastUpdateTime" | sed 's/^ */  /'
}

FAILED=""
for course in $COURSES; do
  install_course "$course" || FAILED="$FAILED $course"
done
if [ -n "$FAILED" ]; then
  echo "Не установлено:$FAILED"
  exit 1
fi

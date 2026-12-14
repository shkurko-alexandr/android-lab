#!/bin/bash
# Собрать debug-сборку курса и поставить на устройство. По умолчанию — Coroutines Lab на телефон (Xiaomi):
#   install.sh [emulator | phone | <serial>] [coroutines | compose | all]   — аргументы в любом порядке
# all — все курсы по очереди; сбой одного не останавливает остальные.
set -e
REPO="$(cd "$(dirname "$0")/../../.." && pwd)"
source "$REPO/tools/env.sh"
COURSES=coroutines
DEVICE=phone
for arg in "$@"; do
  case "$arg" in
    coroutines|compose) COURSES=$arg ;;
    all) COURSES=$LAB_COURSES ;;
    *) DEVICE=$arg ;;
  esac
done

case "$DEVICE" in
  phone) # единственное подключённое устройство, кроме эмуляторов; их несколько — нужен serial
    SERIAL=$("$ADB" devices | awk 'NR > 1 && $2 == "device" && $1 !~ /^emulator-/ {print $1}')
    if [ "$(echo "$SERIAL" | wc -l)" -gt 1 ]; then
      echo "Подключено несколько телефонов — укажи serial:"; echo "$SERIAL"
      exit 1
    fi ;;
  emulator) SERIAL=$("$ADB" devices | awk '/^emulator-/{print $1; exit}') ;;
  *) SERIAL=$DEVICE ;;
esac

if [ -z "$SERIAL" ] || ! "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device$"; then
  echo "Устройство «${DEVICE}» не подключено. Сейчас подключены:"; "$ADB" devices -l | tail -n +2
  exit 1
fi

# Собрать и поставить один курс; 1 — не получилось (причина уже напечатана)
install_course() {
  local course=$1
  cd "$REPO/$course"
  echo "Сборка $course и установка на ${SERIAL}…"
  # время сборки — для автообновления: приложение сравнивает его с выложенным на Диск (docs/setup/DEPLOY.md)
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

# Эмулятор — без сети: иначе тестовые отзывы уходят в настоящую таблицу, а проверка обновлений показывает диалог.
# Включается до установки, чтобы первый запуск новой сборки уже был без сети. Сеть нужна — включить явно:
# adb -s <serial> shell cmd connectivity airplane-mode disable
go_offline() {
  "$ADB" -s "$SERIAL" shell cmd connectivity airplane-mode enable
  # wifi в авиарежиме может остаться включённым, если его включали вручную
  "$ADB" -s "$SERIAL" shell svc wifi disable
  "$ADB" -s "$SERIAL" shell svc data disable
  for _ in $(seq 1 10); do
    "$ADB" -s "$SERIAL" shell dumpsys connectivity | grep -q "Active default network: none" && {
      echo "Сеть эмулятора выключена (авиарежим)."; return 0; }
    sleep 1
  done
  echo "Не удалось выключить сеть на $SERIAL — не ставлю, чтобы тестовые отзывы не ушли в таблицу."
  return 1
}
case "$SERIAL" in emulator-*) go_offline || exit 1 ;; esac

FAILED=""
for course in $COURSES; do
  install_course "$course" || FAILED="$FAILED $course"
done
if [ -n "$FAILED" ]; then
  echo "Не установлено:$FAILED"
  exit 1
fi

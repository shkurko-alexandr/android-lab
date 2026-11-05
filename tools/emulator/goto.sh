#!/bin/bash
# Открыть карточку теории и снять скриншот (уменьшенная копия — рядом, *_s.png):
#   tools/emulator/goto.sh "Устранение проблем" "Синхронизация" "Mutex" /tmp/shot.png
# Аргументы: раздел, тема, заголовок карточки, файл. Сначала поставь сборку: /to-device emulator.
# Заголовок "" — снять стартовый экран темы.
source "$(dirname "$0")/../env.sh"
SERIAL=${ANDROID_SERIAL:-$EMULATOR_SERIAL}
A() { "$ADB" -s "$SERIAL" "$@"; }
D=$(dirname "$0")
"$D/wait-idle.sh" >/dev/null
APP="shkurko.lab.${LAB_COURSE:-coroutines}" # LAB_COURSE=compose — для Compose Lab
A shell am force-stop "$APP"; sleep 1
A shell am start -W -n "$APP/$APP.app.MainActivity" >/dev/null; sleep 4
# плитка теории: у CRL — «На практике», у CPL — «Теория» (Theory.title)
"$D/tap.sh" "${LAB_THEORY:-$([ "${LAB_COURSE:-coroutines}" = coroutines ] && echo "На практике" || echo "Теория")}" >/dev/null; sleep 3
# раздел и тема могут быть ниже экрана — листаем, пока не увидим
scroll_to() {
  for i in 1 2 3 4; do
    A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    A shell cat /sdcard/ui.xml | grep -q "text=\"$1\"" && return
    A shell input swipe 540 1800 540 700 300; sleep 1
  done
}
scroll_to "$1"; "$D/tap.sh" "$1" >/dev/null; sleep 3
scroll_to "$2"; "$D/tap.sh" "$2" >/dev/null; sleep 3
# тема открывается на стартовом экране. Заголовок "" — снимаем его.
# Иначе листаем тапами по правому краю: со старта тап ведёт на карточку 1 (не на место чтения), дальше — по одной.
has() { A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; A shell cat /sdcard/ui.xml | grep -q "$1"; }
if [ -n "$3" ]; then
  for i in $(seq 40); do
    has "text=\"$3\"" && ! has 'text="Тема [0-9]* из ' && break
    A shell input tap 1000 1100; sleep 1
  done
fi
sleep 1
A exec-out screencap -p > "$4"
sips -Z 900 "$4" --out "${4%.png}_s.png" >/dev/null
echo "shot $3 → ${4%.png}_s.png"

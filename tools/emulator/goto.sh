#!/bin/bash
# Открыть карточку теории и снять скриншот (уменьшенная копия — рядом, *_s.png):
#   tools/emulator/goto.sh "Основы" "Введение" "Coroutines Lab" /tmp/shot.png
# Аргументы: раздел, тема, заголовок карточки, файл. Сначала поставь сборку: /to-device emulator.
# Заголовок "" — снять стартовый экран темы.
ADB=~/Library/Android/sdk/platform-tools/adb
SERIAL=${ANDROID_SERIAL:-emulator-5554}
A() { "$ADB" -s "$SERIAL" "$@"; }
D=$(dirname "$0")
"$D/wait-idle.sh" >/dev/null
APP="shkurko.lab.${LAB_COURSE:-coroutines}" # LAB_COURSE=compose — для Compose Lab
A shell am force-stop "$APP"; sleep 1
A shell am start -W -n "$APP/.MainActivity" >/dev/null; sleep 4
"$D/tap.sh" "Теория" >/dev/null; sleep 3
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
# тема может открыться на карточке: тапами по левому краю — назад, к стартовому экрану темы,
# а там тап по заголовку карточки в списке открывает её
for i in $(seq 30); do A shell input tap 80 1100; done; sleep 1
# длинный список карточек прокручивается: не нашли заголовок — листаем вниз
if [ -n "$3" ]; then
  for i in 1 2 3; do
    "$D/tap.sh" "$3" >/dev/null && break
    A shell input swipe 540 1600 540 800 300; sleep 1
  done
  sleep 2
fi
sleep 1
A exec-out screencap -p > "$4"
sips -Z 900 "$4" --out "${4%.png}_s.png" >/dev/null
echo "shot $3 → ${4%.png}_s.png"

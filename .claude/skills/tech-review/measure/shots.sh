#!/bin/bash
# Скриншоты опытов после их конца — «было / стало» для рефакторинга, который не должен менять вид.
#   shots.sh <папка>        снимки в <папка>/<опыт>.png; сравнить: compare или глазами, рядом
# Опыты — по обзору core-engine 2026-10-31: таймлайн (значки, ⊘, дерево, потоки) и альбомная ориентация.
source "$(dirname "$0")/common.sh"
DIR=${1:?папка для снимков}
mkdir -p "$DIR"
open_topic() { # тема в списке опытов: листаем, пока не увидим
  A shell am force-stop $PKG; sleep 1
  # прогресс опытов — с нуля: иначе снимок зависит от прошлых прогонов (полоса шагов, «Продолжить: опыт N»)
  A shell run-as $PKG rm -f shared_prefs/experiments_progress.xml
  A shell am start -W -n $PKG/$PKG.app.MainActivity >/dev/null; sleep 4
  "$T" "Опыты" >/dev/null; sleep 3
  for i in 1 2 3 4 5 6; do "$T" "$1" >/dev/null && break; A shell input swipe 540 1800 540 700 300; sleep 1; done
  sleep 3; A shell input tap 1000 1100; sleep 2   # «Начать» / «Продолжить» — тап по правой части страницы
}
go_to() { # листать тапами к опыту N: номер страницы — в подписи «Тема X, опыт N»
  for i in $(seq 15); do
    A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    cur=$(A shell cat /sdcard/ui.xml | grep -oE 'Тема [0-9]+, опыт [0-9]+' | head -1 | grep -oE '[0-9]+$')
    [ "$cur" = "$1" ] && return
    if [ -z "$cur" ] || [ "$cur" -lt "$1" ]; then A shell input tap 1000 1100; else A shell input tap 80 1100; fi
    sleep 1.5
  done
}
shot() { # тема, номер опыта, ждать после запуска (с), имя файла
  open_topic "$1"; go_to "$2"
  "$T" "Запустить" >/dev/null; sleep "$3"
  A exec-out screencap -p > "$DIR/$4.png"
}
# сеть выключена: иначе диалог обновления закрывает снимок
A shell svc wifi disable; A shell svc data disable
A shell settings put system accelerometer_rotation 0; A shell settings put system user_rotation 0
shot "Coroutine builders" 4 3 2.4
shot "Dispatchers и потоки" 5 2 4.5
shot "Dispatchers и потоки" 6 2 4.6
shot "Отмена: все нюансы" 3 5 6.3
shot "Отмена: все нюансы" 7 4 6.7
open_topic "ViewModel и жизненный цикл"; go_to 1
"$T" "Запустить" >/dev/null; sleep 2
A shell settings put system user_rotation 1; sleep 9
A exec-out screencap -p > "$DIR/17.1-landscape.png"
A shell settings put system user_rotation 0
A shell svc wifi enable; A shell svc data enable
ls "$DIR"

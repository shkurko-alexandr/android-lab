#!/bin/bash
# Открытие темы опытов 1 (самые большие исходники): пропущенные кадры за 8 с после тапа и 99-й перцентиль кадра.
source "$(dirname "$0")/common.sh"
echo "run app_skipped_frames frozen_frames max_frame_ms"
for r in $(seq $RUNS); do
  A shell am force-stop $PKG; sleep 1
  A shell am start -W -n $PKG/$PKG.app.MainActivity >/dev/null; sleep 4
  "$T" "Опыты" >/dev/null; sleep 4
  pid=$(A shell pidof $PKG)
  A logcat -c; A shell dumpsys gfxinfo $PKG reset >/dev/null
  "$T" "suspend и Continuation" >/dev/null; sleep 8
  skipped=$(A logcat -d | grep " $pid .*Skipped [0-9]* frames" | grep -oE 'Skipped [0-9]+' | awk '{s+=$2} END {print s+0}')
  g=$(A shell dumpsys gfxinfo $PKG)
  frozen=$(echo "$g" | grep -m1 'Number Frame deadline missed' | grep -oE '[0-9]+$')
  maxms=$(echo "$g" | grep -m1 '99th percentile' | grep -oE '[0-9]+ms')
  echo "$r $skipped ${frozen:-?} $maxms"
done

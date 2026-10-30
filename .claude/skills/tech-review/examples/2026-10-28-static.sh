#!/bin/bash
# Статические метрики техревью 2026-10-28 — пример: на каждый обзор пишутся свои (строки, копии, тесты).
# Одинаково для «было» и «стало»; «было» — на git worktree с коммитом до правок.
cd "$(git rev-parse --show-toplevel)" || exit 1
src() { find lab-kit coroutines/modules/core coroutines/app compose/app -path '*/src/main/*' -name '*.kt' -not -path '*/build/*'; }
count() { src | xargs grep -lE "$1" 2>/dev/null | wc -l | tr -d ' '; }
LS=coroutines/modules/core/core-engine/src/main/kotlin/shkurko/lab/coroutines/core/ui/LessonScreen.kt
echo "commit $(git rev-parse --short HEAD)"
echo "LessonScreen.kt lines: $(wc -l < $LS | tr -d ' ')"
echo "fun LessonScreen lines: $(awk '/^fun LessonScreen\(/{s=NR} s&&/^}/{print NR-s+1; exit}' $LS)"
echo "TimelineView.kt lines: $(wc -l < coroutines/modules/core/core-engine/src/main/kotlin/shkurko/lab/coroutines/core/ui/TimelineView.kt | tr -d ' ')"
echo "files defining TapAction enum: $(count 'enum class (TapAction|PageTap)')"
echo "files with tap-zone rule (BACK_ZONE): $(count 'BACK_ZONE')"
echo "FINISH_FLASH_MS definitions: $(count 'const val FINISH_FLASH_MS')"
echo "step bar composables: $(src | xargs grep -hE '^(internal |private )?fun (TopicSteps|ExperimentSteps|StepsBar)\(' | wc -l | tr -d ' ')"
echo "ktlint wrap artifacts: $(cat coroutines/modules/core/core-engine/src/main/kotlin/shkurko/lab/coroutines/core/ui/{LessonScreen,TimelineView}.kt | grep -cE '^ +it\.id$|lastPage \+$|status ==$')"
echo "main .kt lines (framework): $(src | xargs cat | wc -l | tr -d ' ')"
echo "@Test total (lab-kit + coroutines core/app): $(find lab-kit coroutines/modules/core coroutines/app -path '*/src/test/*' -name '*.kt' | xargs grep -c '@Test' | awk -F: '{s+=$2} END {print s}')"

#!/bin/bash
# Хук Stop: в конце ответа Claude форматирует Kotlin-код через Spotless.
# Запускается только в тех сборках, где есть изменённые .kt/.kts файлы, — иначе Gradle не трогаем.
cd "$CLAUDE_PROJECT_DIR" || exit 0
source tools/env.sh
# lab-kit и build-logic форматируются вместе с курсом — достаточно одного курса, если менялись только они
shared_done=
for build in $LAB_COURSES; do
    [ -x "$build/gradlew" ] || continue
    own=$(git status --porcelain -- "$build/*.kt" "$build/*.kts")
    shared=$(git status --porcelain -- "lab-kit/*.kt" "lab-kit/*.kts" "build-logic/*.kt*")
    [ -n "$own" ] || { [ -n "$shared" ] && [ -z "$shared_done" ]; } || continue
    shared_done=1
    if ! (cd "$build" && ./gradlew spotlessApply -q > /dev/null 2>&1); then
        # не блокируем ответ: просто сообщаем, что ktlint нашёл то, что не чинится автоматически
        echo "spotlessApply ($build): есть ошибки ktlint, запусти ./gradlew spotlessCheck" >&2
    fi
done
exit 0

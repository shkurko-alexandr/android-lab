#!/bin/bash
# Хук Stop: в конце ответа Claude форматирует Kotlin-код через Spotless.
# Запускается только в тех сборках, где есть изменённые .kt/.kts файлы, — иначе Gradle не трогаем.
cd "$CLAUDE_PROJECT_DIR" || exit 0
export JAVA_HOME="${JAVA_HOME:-$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
for build in coroutines compose; do
    [ -x "$build/gradlew" ] || continue
    # lab-kit и build-logic форматируются вместе с курсом (его spotlessApply запускает и их)
    git status --porcelain -- "$build/*.kt" "$build/*.kts" "lab-kit/*.kt" "lab-kit/*.kts" "build-logic/*.kt*" \
        | grep -q . || continue
    if ! (cd "$build" && ./gradlew spotlessApply -q > /dev/null 2>&1); then
        # не блокируем ответ: просто сообщаем, что ktlint нашёл то, что не чинится автоматически
        echo "spotlessApply ($build): есть ошибки ktlint, запусти ./gradlew spotlessCheck" >&2
    fi
done
exit 0

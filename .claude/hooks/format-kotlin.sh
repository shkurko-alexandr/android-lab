#!/bin/bash
# Хук Stop: в конце ответа Claude форматирует Kotlin-код через Spotless.
# Запускается, только если в рабочей копии есть изменённые .kt/.kts файлы, — иначе Gradle не трогаем.
cd "$CLAUDE_PROJECT_DIR" || exit 0
git status --porcelain -- '*.kt' '*.kts' | grep -q . || exit 0

export JAVA_HOME="${JAVA_HOME:-$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
if ! ./gradlew spotlessApply -q > /dev/null 2>&1; then
    # не блокируем ответ: просто сообщаем, что ktlint нашёл то, что не чинится автоматически
    echo "spotlessApply: есть ошибки ktlint, запусти ./gradlew spotlessCheck" >&2
fi
exit 0

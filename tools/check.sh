#!/bin/bash
# Проверки кода во всех сборках (оба курса и lab-kit — он проверяется из курса): формат и неиспользуемые импорты (ktlint через Spotless, и в тестах), detekt, Android Lint и компиляция,
# где предупреждение Kotlin — ошибка; unit-тесты (Gradle гоняет только модули, задетые с прошлого прогона); поля и списки задач docs/backlog и разборов docs/history/fuckups; ссылки в инструкциях. Вызывает хук .githooks/pre-push; руками — перед пушем или после нового правила.
ROOT=$(git rev-parse --show-toplevel) || exit 1
source "$ROOT/tools/env.sh"
# задачи модулей lab-kit: у Android-модуля — вариант debug (detektDebug, lintDebug), у JVM (lab.kotlin.library) — detektMain, lint;
# detekt тестов — detektDebugUnitTest / detektTest со своими правилами (build-logic/detekt-test.yml)
lab_kit() {
    for m in $(sed -n 's/^include("\(:[a-z-]*\)").*/\1/p' "$ROOT/lab-kit/settings.gradle.kts"); do
        if grep -q 'lab.kotlin.library' "$ROOT/lab-kit/${m#:}/build.gradle.kts"; then
            echo ":lab-kit${m}:detektMain :lab-kit${m}:detektTest :lab-kit${m}:lint"
        else
            echo ":lab-kit${m}:detektDebug :lab-kit${m}:detektDebugUnitTest :lab-kit${m}:lintDebug"
        fi
    done
}
TASKS="spotlessCheck detektDebug detektDebugUnitTest lintDebug assembleDebug compileDebugUnitTestKotlin testDebugUnitTest"
status=0
(cd "$ROOT/coroutines" && ./gradlew -q --continue $TASKS :code-extractor:detektMain :code-extractor:detektTest :code-extractor:lint :code-extractor:compileTestKotlin \
    $(lab_kit)) || status=1
(cd "$ROOT/compose" && ./gradlew -q --continue $TASKS) || status=1
python3 "$ROOT/tools/issues.py" --check || status=1 # поля задач и список docs/backlog/README.md
python3 "$ROOT/tools/fuckups.py" --check || status=1 # поля разборов и список docs/history/fuckups/README.md
python3 "$ROOT/.claude/skills/review-instructions/refs.py" --check || status=1 # пути и тесты, названные в CLAUDE.md, docs и skills, существуют
[ $status = 0 ] || echo "check: есть находки — detekt: <модуль>/build/reports/detekt, Lint: <модуль>/build/reports" >&2
exit $status

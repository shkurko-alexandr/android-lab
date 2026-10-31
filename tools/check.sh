#!/bin/bash
# Проверки кода во всех сборках (оба курса и lab-kit — он проверяется из курса): detekt, Android Lint и компиляция,
# где предупреждение Kotlin — ошибка. Вызывает хук .githooks/pre-push; руками — перед пушем или после нового правила.
ROOT=$(git rev-parse --show-toplevel) || exit 1
source "$ROOT/tools/env.sh"
lab_kit() { sed -n "s/^include(\"\(:[a-z-]*\)\").*/:lab-kit\1:$1/p" "$ROOT/lab-kit/settings.gradle.kts"; }
TASKS="detektDebug lintDebug assembleDebug compileDebugUnitTestKotlin"
status=0
(cd "$ROOT/coroutines" && ./gradlew -q --continue $TASKS :code-extractor:detektMain :code-extractor:compileTestKotlin \
    $(lab_kit detektDebug) $(lab_kit lintDebug)) || status=1
(cd "$ROOT/compose" && ./gradlew -q --continue $TASKS) || status=1
[ $status = 0 ] || echo "check: есть находки — detekt: <модуль>/build/reports/detekt, Lint: <модуль>/build/reports" >&2
exit $status

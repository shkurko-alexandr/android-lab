#!/bin/bash
# detekt во всех сборках: оба курса и lab-kit (он проверяется из курса — у него нет своего gradlew).
# Вызывает хук .githooks/pre-push; руками — перед пушем или после включения нового правила.
ROOT=$(git rev-parse --show-toplevel) || exit 1
source "$ROOT/tools/env.sh"
LAB_KIT=$(sed -n 's/^include("\(:[a-z-]*\)").*/:lab-kit\1:detektDebug/p' "$ROOT/lab-kit/settings.gradle.kts")
status=0
(cd "$ROOT/coroutines" && ./gradlew -q --continue detektDebug :code-extractor:detektMain $LAB_KIT) || status=1
(cd "$ROOT/compose" && ./gradlew -q --continue detektDebug) || status=1
[ $status = 0 ] || echo "detekt: есть находки — отчёты в <модуль>/build/reports/detekt/detekt.md" >&2
exit $status

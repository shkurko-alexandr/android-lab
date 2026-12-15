#!/bin/bash
# Статические метрики для /review-tech и замера импакта: detekt (сложность, длинные функции) и kover (покрытие).
#   .claude/skills/review-tech/measure/static.sh [курс] [модуль]   — по умолчанию coroutines :core-engine
# Одинаково для «было» и «стало»; «было» — на git worktree с коммитом до правок. Свои структурные метрики обзора
# (сколько мест считает одно и то же) — в STRUCT ниже, на каждый обзор.
ROOT=$(git rev-parse --show-toplevel) || exit 1
COURSE=${1:-coroutines}
MODULE=${2:-:core-engine}
source "$ROOT/tools/env.sh"
cd "$ROOT/$COURSE" || exit 1
./gradlew -q "$MODULE:detekt" "$MODULE:koverXmlReportDebug" >/dev/null 2>&1 || { echo "сборка метрик упала"; exit 1; }
DIR=$(./gradlew -q "$MODULE:properties" 2>/dev/null | awk '/^projectDir:/{print $2}')
python3 -I - "$DIR/build/reports/detekt/detekt.xml" "$DIR/build/reports/detekt/detekt.md" "$DIR/build/reports/kover/reportDebug.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
xml_path, md_path, kover_path = sys.argv[1:]
md = open(md_path).read()
for key in ("logical lines of code", "cyclomatic complexity (mcc)", "number of total findings"):
    m = re.search(r"\* ([\d,]+) " + re.escape(key), md)
    print(f"{key}: {m.group(1) if m else '?'}")
rules = {}
for f in ET.parse(xml_path).getroot().iter("file"):
    name = f.get("name").split("/kotlin/")[-1]
    for e in f.iter("error"):
        rule = e.get("source").removeprefix("detekt.")
        rules.setdefault(rule, []).append((name, e.get("message")))
for rule in ("CyclomaticComplexMethod", "LongMethod"):
    items = rules.get(rule, [])
    print(f"{rule}: {len(items)}")
    for name, msg in items:
        n = re.search(r"complexity: (\d+)|too long \((\d+)\)", msg)
        print(f"  {n.group(1) or n.group(2) if n else '?':>4}  {name.rsplit('/', 1)[-1]}: {re.search(r'function (\w+)', msg).group(1)}")
root = ET.parse(kover_path).getroot()
def line_cov(node):
    c = next((c for c in node.findall("counter") if c.get("type") == "LINE"), None)
    if c is None: return "—"
    cov, miss = int(c.get("covered")), int(c.get("missed"))
    return f"{100 * cov // max(1, cov + miss)} % ({cov}/{cov + miss})"
print("покрытие строк, всего:", line_cov(root))
for p in root.findall("package"):
    print(f"  {p.get('name').rsplit('/', 1)[-1]}: {line_cov(p)}")
PY
# Структурные метрики обзора core-engine 2026-10-31: сколько мест делают одно и то же
SRC="$DIR/src/main/kotlin"
STRUCT=(
  "мест, применяющих мин. ширину отрезка|MinBarWidth\\.toPx"
  "проверок статуса дорожки в пакете ui|LaneStatus\\.|isCancelling"
  "Composable-строк таймлайна в пакете ui|^private fun (LaneRow|ThreadRowView|TrackRow)\\("
  "импортов Compose в пакете timeline|^import androidx\\.compose"
)
for s in "${STRUCT[@]}"; do
  label=${s%%|*}; pattern=${s#*|}
  case $label in
    *"пакете timeline"*) files=$(find "$SRC" -path '*/core/timeline/*' -name '*.kt') ;;
    *"пакете ui"*) files=$(find "$SRC" -path '*/core/ui/*' -name '*.kt') ;;
    *) files=$(find "$SRC" -path '*/core/ui/*' -name '*.kt'; find "$SRC" -path '*/core/timeline/*' -name '*.kt') ;;
  esac
  n=0; [ -n "$files" ] && n=$(grep -hcE "$pattern" $files | awk '{s+=$1} END {print s+0}')
  echo "$label: $n"
done

#!/bin/bash
# Статические метрики для /tech-review и замера импакта: detekt (сложность, длинные функции) и kover (покрытие).
#   .claude/skills/tech-review/measure/static.sh [курс] [модуль]   — по умолчанию coroutines :core-engine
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
for rule in ("CyclomaticComplexMethod", "LongMethod", "TooManyFunctions"):
    items = rules.get(rule, [])
    print(f"{rule}: {len(items)}")
    for name, msg in items:
        n = re.search(r"complexity: (\d+)|too long \((\d+)\)|'(\d+)' functions", msg)
        what = re.search(r"function (\w+)|(?:Class|Object|File) '([^']+)'", msg)
        value = next((g for g in n.groups() if g), "?") if n else "?"
        where = next((g for g in what.groups() if g), "") if what else ""
        print(f"  {value:>4}  {name.rsplit('/', 1)[-1]}: {where.rsplit('/', 1)[-1]}")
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
# Файлы длиннее 400 строк — порог правила «файл — одна зона» (CLAUDE.md, «Код»)
SRC="$DIR/src/main/kotlin"
echo "файлов > 400 строк:"
find "$SRC" -name '*.kt' -exec wc -l {} + | awk '$2 != "total" && $1 > 400 {n=split($2, p, "/"); printf "  %4d  %s\n", $1, p[n]}'

# Структурные метрики обзора «имена и границы» 2026-10-31 — по всему курсу и lab-kit, не только по модулю
cd "$ROOT" || exit 1
CODE=$(find "$COURSE/app" "$COURSE/modules" lab-kit -name '*.kt' -not -path '*/build/*')
OLD='Scenario|ExperimentAction|PracticeReader|LessonCatalog|LessonLink|LessonEnv|LessonRunners?|LessonsScreen|LessonScreen|TopicReader|PartsScreen|TopicsScreen|CardsScreen|allLessons|plannedLessons|[A-Z][A-Za-z]+Lesson|scenarios?|lessonCount'
echo "прежних имён в коде: $(grep -ohwE "$OLD|lesson\(" $CODE | wc -l | tr -d ' ')"
python3 -I - "$COURSE" $CODE <<'PY2'
import re, sys, collections
course, files = sys.argv[1], sys.argv[2:]
roots, names = collections.defaultdict(set), collections.defaultdict(set)
for f in files:
    text = open(f).read()
    m = re.search(r"^package ([\w.]+)", text, re.M)
    module = f.split("/src/")[0]
    if m: roots[module].add(m.group(1))
    if "/src/main/" in f:
        names[module].update(re.findall(r"^(?:internal |private )?(?:fun|class|object|interface|data class|enum class) ([A-Z]\w+)\b(?!\.)", text, re.M))
def common(pkgs):
    parts = [p.split(".") for p in pkgs]
    out = []
    for xs in zip(*parts):
        if len(set(xs)) > 1: break
        out.append(xs[0])
    return ".".join(out)
root = {m: common(p) for m, p in roots.items() if not m.endswith("/app")}  # корень :app = applicationId, исключение
clash = sorted(m for m in root for o in root if m != o and (root[o] + ".").startswith(root[m] + "."))
clash += sorted(m for m in root for o in root if m < o and root[m] == root[o])
print(f"модулей, чей корень пакета вложен в чужой или совпадает: {len(set(clash))}")
for m in sorted(root): print(f"  {m}: {root[m]}")
pairs = sorted(n for ns in names.values() for n in ns
               if n + "s" in ns or (n.endswith("Screen") and n.replace("Screen", "sScreen") in ns))
print(f"пар имён, различимых одной буквой: {len(pairs)} {pairs}")
PY2

# Общее для замеров импакта (source): эмулятор, пакет CRL, папка результатов. Только эмулятор — не телефон.
REPO="$(git rev-parse --show-toplevel)"
source "$REPO/tools/env.sh"
A() { "$ADB" -s "$EMULATOR_SERIAL" "$@"; }
PKG=shkurko.lab.coroutines
T="$REPO/tools/emulator/tap.sh"
OUT="${IMPACT_DIR:-$REPO/build/impact}"   # build/ — не в git
RUNS=${RUNS:-5}
mkdir -p "$OUT"

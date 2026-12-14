# Общее для shell-скриптов (to-device, emulator/*.sh, хук форматирования): source "$REPO/tools/env.sh".
# Путь JDK отсюда читает и tools/lab_env.py — править его только здесь.
export JAVA_HOME="${JAVA_HOME:-$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
LAB_COURSES="coroutines compose"
EMULATOR_SERIAL=emulator-5554

#!/bin/bash
# Plays the desktop game on a virtual phone screen and says whether anything broke (README.md).
# tools/bot/play.sh OUT key=value...   e.g. tools/bot/play.sh /tmp/bot mode=play lang=es w=720 h=1280 scale=5 minutes=10
# Needs Xvfb (apt install xvfb) and a build: ./gradlew -p tools/bot bot:installDist
set -u
OUT=$(realpath -m "$1"); shift
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BIN=$ROOT/tools/bot/bot/build/install/bot/bin/bot
mkdir -p "$OUT"
# locks=1: also watch the order in which the threads take locks, to find freezes that did not happen this time
LOCKS=
for a in "$@"; do [ "$a" = locks=1 ] && LOCKS="-javaagent:$ROOT/tools/bot/locks/build/libs/locks.jar"; done
cd "$ROOT/core/src/main/assets"
JAVA_OPTS="-Dclasses=$ROOT/core/build/classes/java/main $LOCKS ${BOT_JAVA_OPTS:-}" \
	xvfb-run -a -s "-screen 0 2600x2600x24" "$BIN" out="$OUT" "$@" > "$OUT/stdout.txt" 2>&1
python3 -I "$ROOT/tools/bot/verdict.py" "$OUT" "$ROOT/tools/bot/known.txt"

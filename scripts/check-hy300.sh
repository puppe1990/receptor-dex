#!/usr/bin/env bash
set -euo pipefail

device=${1:?Usage: bash scripts/check-hy300.sh ADB_SERIAL}
log=$(mktemp)
adb -s "$device" logcat -T 1 -v brief WfdService:I WfdUserService:V '*:S' > "$log" &
logger=$!
trap 'kill "$logger" 2>/dev/null || true; rm -f "$log"' EXIT

adb -s "$device" shell am force-stop com.wfdtest.app
adb -s "$device" shell am start -n com.wfdtest.app/.MainActivity

for ((attempt = 0; attempt < 15; attempt++)); do
    if grep -q 'advertiseSink -> true' "$log" &&
       grep -q 'startListening (privileged) -> success' "$log" &&
       grep -q 'Receptor DeX HY300' "$log"; then
        cat "$log"
        exit 0
    fi
    sleep 1
done

cat "$log"
echo 'FAIL: HY300 did not confirm privileged listening and advertisement.' >&2
exit 1

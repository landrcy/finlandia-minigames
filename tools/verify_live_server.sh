#!/usr/bin/env bash
set -euo pipefail

MODDIR="/home/antigravity/finlandia-minigames"
RUNDIR="$MODDIR/run"
LOG="/home/antigravity/realms-imports/verify_server.log"

rm -rf "$RUNDIR" "$LOG"
mkdir -p "$RUNDIR"
echo "eula=true" > "$RUNDIR/eula.txt"
cat > "$RUNDIR/server.properties" <<'PROPS'
level-name=world
online-mode=false
enable-command-block=true
spawn-protection=0
server-port=25597
max-players=4
view-distance=4
simulation-distance=4
max-tick-time=-1
PROPS

echo "=== Booting REAL Headless Minecraft 26.3 Fabric Server with Finlandia v5.0.0 ==="
cd "$MODDIR"
(
  exec env JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 FINLANDIA_VERIFY_COMMANDS=true \
    ./gradlew runServer --no-daemon --console=plain < <(
      for _ in $(seq 1 300); do
        if grep -q "REAL-MAP 26.3 VERIFICATION END" "$LOG" 2>/dev/null; then
          sleep 2
          echo "stop"
          break
        fi
        sleep 1
      done
    )
) > "$LOG" 2>&1 || true

echo "=== SERVER BOOT & REAL-MAP VERIFICATION REPORT ==="
grep -E "Built • finlandia •|Installed authentic|Initialized '|Seeded '|\[VERIFY\]|\[VERIFY-SIM|\[VERIFY-FAIL\]|VERIFICATION END|Loaded .* advancements|Loaded .* functions|Done \(" "$LOG" | head -n 220 || true
echo "=== DATAPACK / PARSING ERRORS COUNT ==="
grep -cE "Failed to load|Parsing error|Couldn't parse|Unknown item|Unknown block|Unknown function|ERROR\]" "$LOG" || true
echo "=== SAMPLE ERRORS (FIRST 60) ==="
grep -E "Failed to load|Parsing error|Couldn't parse|Unknown item|Unknown block|Unknown function|ERROR\]" "$LOG" | grep -v "\[VERIFY-FAIL\]" | head -n 60 || true

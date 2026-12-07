#!/usr/bin/env bash
set -euo pipefail
NAME="$1"
WDIR="/home/antigravity/realms-imports/upgrade-work/$NAME"
RUNDIR="/home/antigravity/realms-imports/run-$NAME"
rm -rf "$RUNDIR"
mkdir -p "$RUNDIR"
cp -a "$WDIR" "$RUNDIR/world"
echo "eula=true" > "$RUNDIR/eula.txt"
cat > "$RUNDIR/server.properties" <<'PROPS'
level-name=world
online-mode=false
enable-command-block=true
spawn-protection=0
server-port=25599
max-players=4
view-distance=2
simulation-distance=2
PROPS

CP=$(cat /home/antigravity/realms-imports/mc263.cp)
echo "=== Upgrading $NAME with REAL Minecraft 26.3 --forceUpgrade --eraseCache ==="
cd "$RUNDIR"
# Pipe "stop" once "Done (" appears so the server cleanly saves and exits right after --forceUpgrade!
(
  exec /usr/lib/jvm/java-25-openjdk-amd64/bin/java -Xmx2G -cp "$CP" net.minecraft.server.Main --nogui --forceUpgrade --eraseCache < <(
    while ! grep -q "Done (" "$RUNDIR/upgrade.log" 2>/dev/null; do
      sleep 1
    done
    sleep 1
    echo "stop"
  )
) > "$RUNDIR/upgrade.log" 2>&1 || true

echo "=== $NAME upgrade log tail ==="
tail -n 20 "$RUNDIR/upgrade.log"
echo "=== $NAME upgraded structure ==="
find "$RUNDIR/world" -maxdepth 4 -type d | sort

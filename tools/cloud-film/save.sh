#!/usr/bin/env bash
# Copies a film from the machine to Google Drive, in a folder of its own, and checks the copy.
# Usage: save.sh check              is Drive there?
#        save.sh <name> <Films|Tests> <clip> <width>x<height>
# The films are in "My Drive/mc-mods/colab renders/horns/Films", the short ones of a test in ".../Tests".
set -euo pipefail
drive=${DRIVE_ROOT:-/content/drive/MyDrive}
renders="$drive/mc-mods/colab renders/horns"
root=$(cd "$(dirname "$0")/../.." && pwd)

if [ ! -d "$drive" ]; then
    echo "Google Drive is not mounted: see mount-drive.sh. SAVE=no films without it."
    exit 1
fi
if [ "${1:?check or a name}" = check ]; then
    mkdir -p "$renders/Films" "$renders/Tests"
    echo "Saves to $renders"
    exit 0
fi

name=$1 kind=${2:?Films or Tests} clip=${3:?clip} size=${4:?size}
film="$root/runs/film/$name.mp4"
to="$renders/$kind/$(date -u +%Y-%m-%d_%H%M)_${clip}_${size}_$name"
mkdir -p "$to"
sum=$(sha256sum "$film" | cut -d' ' -f1)
cp "$film" "$to/$name.mp4"
echo "$sum  $name.mp4" > "$to/$name.mp4.sha256"
grep -E 'OpenGL Renderer|Using shaderpack|Films |Filmed ' "$root/runs/rehearsal/1.21.1/logs/latest.log" > "$to/$name.txt" || true

(cd "$to" && sha256sum -c --quiet "$name.mp4.sha256")
echo "Copied to $to"
echo "Drive is still sending it. Before the machine closes: drive.flush_and_unmount() in Python"

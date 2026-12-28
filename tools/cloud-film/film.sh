#!/usr/bin/env bash
# Films a showcase clip on the machine that setup.sh prepared.
# Usage: film.sh <clip> <width>x<height> <name> [ticks]
#   film.sh fifth_symphony_movement 1920x1080 test 200
# The graphics card packs the film. ENCODER=x264 leaves that to the processor, which is slower.
# It goes to Google Drive (save.sh), which has to be mounted before. SAVE=no leaves it on the machine only.
# The film is runs/film/<name>.mp4 and the output of Gradle runs/film/<name>.gradle.log.
set -euo pipefail
clip=${1:?clip} size=${2:?size} name=${3:?name} until=${4:-}
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
source "$here/display.sh"

# Before the long part
if [ "${SAVE:-yes}" = yes ]; then bash "$here/save.sh" check; fi

mkdir -p "$root/runs/film"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export GRADLE_USER_HOME=/content/gradle
export ALSOFT_DRIVERS=null

args=(-Prehearse="play $clip" -Ppictures=0 -Psize="$size" -Pfilm="runs/film/$name.mp4" -Pencoder="${ENCODER:-nvenc}")
if [ -n "$until" ]; then args+=(-Puntil="$until"); fi

game="$root/runs/rehearsal/1.21.1"
log="$game/logs/latest.log"
# Every film starts from the world that was packed: the end of this script may leave it half saved
if [ ! -d /content/clips.packed ]; then cp -r "$game/saves/clips" /content/clips.packed; fi
rm -rf "$game/saves/clips" "$log" "$game/rehearsal/failed.txt"
cp -r /content/clips.packed "$game/saves/clips"

cd "$root/targets/1.21.1"
sed -i 's/\r$//' gradlew
on_gpu setsid sh ./gradlew --no-daemon --console=plain :neoforge:runShowcase "${args[@]}" \
    > "$root/runs/film/$name.gradle.log" 2>&1 < /dev/null &
gradle=$!

# With the film ready, the server of the game can stay forever on "Saving worlds" here. It gets 20 seconds to close.
while kill -0 $gradle 2> /dev/null && ! grep -qs 'Rehearsal over' "$log"; do sleep 1; done
for _ in $(seq 20); do kill -0 $gradle 2> /dev/null || break; sleep 1; done
if kill -0 $gradle 2> /dev/null; then
    echo "The game did not close by itself"
    pkill -KILL -x java || true
fi
wait $gradle || true

grep -E 'OpenGL Renderer|Using shaderpack|Draws |Films |Filmed |film stops|No film|Rehearsal over' "$log" || true
if [ -f "$game/rehearsal/failed.txt" ]; then cat "$game/rehearsal/failed.txt"; exit 1; fi
if ! grep -q 'Filmed .* ffmpeg ended with 0' "$log" || grep -q 'film stops' "$log"; then
    echo "No film. See runs/film/$name.gradle.log"
    exit 1
fi
echo "Ready: runs/film/$name.mp4"
if [ "${SAVE:-yes}" = yes ]; then
    if [ -n "$until" ]; then kind=Tests; else kind=Films; fi
    bash "$here/save.sh" "$name" $kind "$clip" "$size"
fi

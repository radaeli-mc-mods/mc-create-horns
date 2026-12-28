#!/usr/bin/env bash
# Packs what a rehearsal of 1.21.1 needs, with changes that are not committed. Runs on the computer, in Git Bash or WSL.
# Usage: bash tools/cloud-film/pack.sh <file.tar.gz>
set -euo pipefail
out=$(realpath -m "${1:?Usage: pack.sh <file.tar.gz>}")
cd "$(dirname "$0")/../.."

list=$(mktemp)
trap 'rm -f "$list"' EXIT
game=runs/rehearsal/1.21.1
{
    git ls-files -co --exclude-standard -- common shared targets/1.21.1 gradle gradle.properties tools/cloud-film
    find libs -name '*.jar'
    find "$game/config" "$game/mods" "$game/shaderpacks" "$game/saves/clips" "$game/options.txt" -type f ! -name session.lock
} | while IFS= read -r file; do
    # a file that was deleted and not committed is still on the list of Git
    if [ -f "$file" ]; then printf '%s\n' "$file"; fi
done > "$list"

tar -czf "$out" --force-local -T "$list"
echo "$(wc -l < "$list") files, $(du -h "$out" | cut -f1): $out"

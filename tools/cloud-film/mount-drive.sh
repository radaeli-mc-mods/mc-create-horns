#!/usr/bin/env bash
# Mounts Google Drive on a machine, so that save.sh can write to it. Runs on the computer, in WSL.
# Usage: mount-drive.sh <session>
# For a machine that the Colab connector of Claude opened, COLAB_URL and COLAB_TOKEN are the ones that it gave.
# The first time, open the address that it shows, and allow everything. After that Google remembers it.
set -uo pipefail
session=${1:?Usage: mount-drive.sh <session>}
export PATH="$HOME/.local/bin:$HOME/google-cloud-sdk/bin:$PATH" COLUMNS=150
out=$(mktemp)
trap 'rm -f "$out"' EXIT

if [ -n "${COLAB_URL:-}" ]; then
    "$HOME/.local/share/uv/tools/google-colab-cli/bin/python" - "$session" <<'P'
import os, re, sys
from colab_cli.state import SessionState, StateStore
url = os.environ['COLAB_URL']
endpoint = re.fullmatch(r'https://\d+-(.+)-[a-z]\..+', url)[1]
StateStore().add(SessionState(name=sys.argv[1], endpoint=endpoint, url=url, token=os.environ['COLAB_TOKEN']))
P
fi

# The command asks for Enter after the access was given, also when Google remembers it, and only reads it from a terminal.
# It often loses its connection at the start, too.
for try in 1 2 3 4; do
    : > "$out"
    (
        for _ in $(seq 25); do sleep 1; if grep -q 'Press Enter' "$out"; then break; fi; done
        sleep 1; echo
        for _ in $(seq 30); do sleep 1; if grep -qE 'Mounted|mounted|Error|failed' "$out"; then break; fi; done
    ) | timeout -k 3 70 script -qefc "colab --auth=adc drivemount -s '$session'" "$out" > /dev/null 2>&1
    if grep -qE 'Mounted at|already mounted' "$out"; then echo "Google Drive is mounted"; exit 0; fi
    if grep -q 'https://accounts' "$out"; then break; fi
    echo "Try $try failed: $(tr -d '\r' < "$out" | grep -E 'Error|error|exit' | tail -1 | cut -c1-120)"
done
echo "Google Drive is not mounted. If this is the first time, allow the access here and run this again:"
grep -aoE 'https://accounts[^[:space:]]+' "$out" | head -1
exit 1

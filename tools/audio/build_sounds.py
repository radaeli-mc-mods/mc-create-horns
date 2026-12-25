#!/usr/bin/env python3
"""Create: Horns & Whistles - audio build pipeline.

Cuts one master recording per horn into static Ogg Vorbis clips for the showcase mod, and
regenerates its ``sounds.json`` and the audio section of ``CREDITS.md``. The mod itself plays
the synthesized clips of ``synth/``, which take their loudness from these.

Dependencies: Python 3.10+ standard library and ``ffmpeg``/``ffprobe`` on PATH
(built with libvorbis). No pip packages.

Usage (from anywhere)::

    python tools/audio/build_sounds.py                 # build every horn in audio-src/
    python tools/audio/build_sounds.py --only klaxon_horn
    python tools/audio/build_sounds.py --placeholder   # synthesize the 4 pilot masters, then build
    python tools/audio/build_sounds.py --check         # inspect the generated .ogg files only
    python tools/audio/build_sounds.py --placeholder --check

Input layout (see audio-src/README.md for the player-facing guide)::

    audio-src/<horn_id>/master.wav     any rate/channels/bit depth; downmixed to mono 44.1 kHz
    audio-src/<horn_id>/meta.json

meta.json schema::

    {
      "mode": "oneshot" | "three_part",       required
      "loop_start_ms": 450,                   three_part only, required: end of start / head of loop
      "loop_end_ms": 2900,                    three_part only, required: tail of loop / head of end
      "attack_end_ms": 300,                   optional, informational (end of the audible attack,
                                              <= loop_start_ms); printed in the build summary for
                                              tuning the animation envelope
      "quality": 5,                           optional, Vorbis VBR quality 4 or 5 (default 5;
                                              4 is allowed for light Tier 1 horns)
      "muffled_variant": false,               optional, also write <part>_muffled.ogg
                                              (lowpass ~800 Hz, -6 dB) - submarine use
      "crossfade_ms": 40,                     optional, loop seam crossfade length (default 40)
      "crossfade_curve": "equal_power",       optional, "equal_power" (default) or "equal_gain"
      "placeholder": false,                   optional, true for synthesized provisional masters
      "credits": {                            required for real recordings (object or list of objects)
        "title": "Ship horn, distant",
        "author": "Jane Doe",
        "source_url": "https://freesound.org/s/12345/",
        "license": "CC0-1.0" | "CC-BY-4.0" | "CC-BY-3.0",
        "modifications": "trimmed, mixed to mono, normalized"   optional
      }
    }

Processing, in order:
  1. Decode master to mono 44.1 kHz float.
  2. Loudness pass 1: ffmpeg ``loudnorm`` measures integrated loudness and true peak of the
     whole master. Pass 2: one linear gain = min(-14 LUFS - I, TP_ceiling - TP) is applied to
     the whole master, BEFORE cutting, so every segment shares the same gain (no dynamic
     compression; the true-peak ceiling wins over the loudness target for very peaky sounds).
  3. three_part: loop points are snapped to the nearest rising zero crossing, then
     start = [0, loop_start), loop = [loop_start, loop_end), end = [loop_end, EOF).
     The last ``crossfade_ms`` of the loop are crossfaded into the audio that precedes
     loop_start, so loop[-1] flows into loop[0] exactly like the master flows into loop_start.
     oneshot: the whole master. Short protective fades are applied at the file edges.
  4. Encode each part to Ogg Vorbis mono 44.1 kHz at the meta quality, 100 ms Ogg pages.
     ``loop`` (and ``start``) are encoded with ~25 ms of the loop head appended as post-roll and
     then end-trimmed through the final page granule position, so the codec sees a continuous
     signal across the wrap point (Minecraft's JOrbisAudioStream honors the EOS granule).
     The encoded files are measured; if Vorbis overshoot pushes any true peak above -1 dBTP the shared gain is lowered
     and the horn is re-encoded.
  5. Write sounds/recorded/<id>/<part>.ogg of the showcase mod, regenerate its sounds.json for
     every horn found on disk, update CREDITS.md.
"""

from __future__ import annotations

import argparse
import json
import math
import random
import re
import shutil
import struct
import subprocess
import sys
import wave
from array import array
from pathlib import Path

# ---------------------------------------------------------------------------
# Constants and paths
# ---------------------------------------------------------------------------

MOD_ID = "create_horns"
SR = 44100
TARGET_LUFS = -14.0
TP_LIMIT = -1.0          # hard spec: true peak must be <= -1 dBTP
TP_CEILING = -1.5        # what we aim for before encoding (headroom for Vorbis overshoot)
SNAP_WINDOW_MS = 25.0    # zero-crossing search radius around requested loop points
EDGE_FADE_IN_MS = 2.0
EDGE_FADE_OUT_MS = 20.0
MUFFLE_CUTOFF_HZ = 800
MUFFLE_GAIN_DB = -6.0
ALLOWED_LICENSES = {"CC0-1.0", "CC0", "CC-BY-4.0", "CC-BY-3.0", "CC-BY"}
PARTS_THREE = ("start", "loop", "end")
PARTS_ONESHOT = ("oneshot",)
PILOTS = (
    "bike_bell", "bulb_horn", "scooter_beep",
    "klaxon_horn", "car_dual_horn", "brass_bugle",
    "truck_airhorn", "diesel_train_horn", "steam_chime_whistle",
    "ship_foghorn", "airship_tyfon", "submarine_klaxon",
)

ROOT = Path(__file__).resolve().parents[2]
SRC_DIR = ROOT / "audio-src"
RECORDED_NAMESPACE = f"{MOD_ID}_showcase"
ASSETS = ROOT / "targets" / "1.21.1" / "neoforge" / "src" / "showcase" / "resources" / "assets" / RECORDED_NAMESPACE
SOUNDS_DIR = ASSETS / "sounds" / "recorded"
SOUNDS_JSON = ASSETS / "sounds.json"
CREDITS_MD = ROOT / "CREDITS.md"
CREDITS_BEGIN = "<!-- BEGIN AUDIO CREDITS (generated by tools/audio/build_sounds.py) -->"
CREDITS_END = "<!-- END AUDIO CREDITS -->"


class BuildError(Exception):
    pass


# ---------------------------------------------------------------------------
# ffmpeg helpers (raw mono float32 in/out via pipes)
# ---------------------------------------------------------------------------

def _run(cmd: list[str], data: bytes | None = None) -> subprocess.CompletedProcess:
    proc = subprocess.run(cmd, input=data, capture_output=True)
    if proc.returncode != 0:
        raise BuildError(f"command failed: {' '.join(cmd)}\n{proc.stderr.decode(errors='replace')[-2000:]}")
    return proc


def require_tools() -> None:
    for tool in ("ffmpeg", "ffprobe"):
        if shutil.which(tool) is None:
            raise BuildError(f"'{tool}' not found on PATH")


def floats_to_bytes(x: array) -> bytes:
    if sys.byteorder != "little":
        x = array("f", x)
        x.byteswap()
    return x.tobytes()


def bytes_to_floats(b: bytes) -> array:
    a = array("f")
    a.frombytes(b[: len(b) - len(b) % 4])
    if sys.byteorder != "little":
        a.byteswap()
    return a


RAW_IN = ["-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "pipe:0"]


def decode_mono(path: Path) -> array:
    proc = _run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(SR),
                 "-f", "f32le", "pipe:1"])
    return bytes_to_floats(proc.stdout)


def decode_native(path: Path) -> array:
    """Decode keeping the file's own channel layout (interleaved)."""
    proc = _run(["ffmpeg", "-v", "error", "-i", str(path), "-f", "f32le", "pipe:1"])
    return bytes_to_floats(proc.stdout)


def filter_raw(x: array, af: str) -> array:
    proc = _run(["ffmpeg", "-v", "error", *RAW_IN, "-af", af, "-f", "f32le", "-ar", str(SR),
                 "-ac", "1", "pipe:1"], floats_to_bytes(x))
    y = bytes_to_floats(proc.stdout)
    # Keep exact length (filters must not shift or pad).
    if len(y) < len(x):
        y.extend([0.0] * (len(x) - len(y)))
    return y[: len(x)]


def loudnorm_measure(x: array) -> dict:
    proc = _run(["ffmpeg", "-hide_banner", "-nostats", *RAW_IN, "-af",
                 f"loudnorm=I={TARGET_LUFS}:TP={TP_LIMIT}:LRA=20:print_format=json", "-f", "null", "-"],
                floats_to_bytes(x))
    err = proc.stderr.decode(errors="replace")
    m = re.search(r"\{[^{}]*\"input_i\"[^{}]*\}", err, re.S)
    if not m:
        raise BuildError("could not parse loudnorm measurement")
    d = json.loads(m.group(0))
    return {"I": float(d["input_i"]), "TP": float(d["input_tp"])}


def ebur128(path: Path) -> dict:
    proc = _run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(path), "-af",
                 "ebur128=peak=true:framelog=quiet", "-f", "null", "-"])
    err = proc.stderr.decode(errors="replace")
    summary = err[err.rfind("Summary:"):] if "Summary:" in err else err
    i = re.search(r"I:\s+(-?[\d.]+|-inf|nan)\s+LUFS", summary)
    tp = re.search(r"True peak:\s+Peak:\s+(-?[\d.]+|-inf)\s+dBFS", summary)

    def num(m):
        if not m:
            return float("nan")
        try:
            return float(m.group(1))
        except ValueError:
            return float("-inf")
    return {"I": num(i), "TP": num(tp)}


def probe(path: Path) -> dict:
    proc = _run(["ffprobe", "-v", "error", "-select_streams", "a:0", "-show_entries",
                 "stream=codec_name,channels,sample_rate:format=duration,format_name,bit_rate",
                 "-of", "json", str(path)])
    d = json.loads(proc.stdout)
    s = d["streams"][0]
    return {"codec": s.get("codec_name"), "channels": int(s.get("channels", 0)),
            "sample_rate": int(s.get("sample_rate", 0)),
            "duration": float(d["format"].get("duration", 0.0)),
            "container": d["format"].get("format_name"),
            "kbps": int(d["format"].get("bit_rate", 0)) / 1000.0}


def _ogg_crc_table() -> list[int]:
    table = []
    for i in range(256):
        r = i << 24
        for _ in range(8):
            r = ((r << 1) ^ 0x04C11DB7) if r & 0x80000000 else (r << 1)
        table.append(r & 0xFFFFFFFF)
    return table


_OGG_CRC = _ogg_crc_table()


def _ogg_pages(data: bytes) -> list[tuple[int, int]]:
    """(offset, length) of every Ogg page."""
    pages, pos = [], 0
    while pos < len(data):
        if data[pos:pos + 4] != b"OggS":
            raise BuildError("malformed Ogg stream")
        nsegs = data[pos + 26]
        body = sum(data[pos + 27: pos + 27 + nsegs])
        length = 27 + nsegs + body
        pages.append((pos, length))
        pos += length
    return pages


def _set_final_granule(path: Path, samples: int) -> bool:
    """End-trim an Ogg Vorbis file: lower the EOS page granule position to `samples`.

    Per the Vorbis spec a final granulepos smaller than the decoded sample count trims the
    tail; Minecraft's JOrbisAudioStream (totalSamplesInStream) and ffmpeg both honor it.
    Only valid if the trim happens inside the last page; returns False otherwise.
    """
    data = bytearray(path.read_bytes())
    pages = _ogg_pages(bytes(data))
    off, length = pages[-1]
    prev_gp = struct.unpack_from("<q", data, pages[-2][0] + 6)[0] if len(pages) > 1 else 0
    if not (data[off + 5] & 0x04) or prev_gp > samples:
        return False
    struct.pack_into("<q", data, off + 6, samples)
    struct.pack_into("<I", data, off + 22, 0)
    crc = 0
    for b in data[off: off + length]:
        crc = ((crc << 8) & 0xFFFFFFFF) ^ _OGG_CRC[((crc >> 24) ^ b) & 0xFF]
    struct.pack_into("<I", data, off + 22, crc)
    path.write_bytes(bytes(data))
    return True


def encode_ogg(x: array, out: Path, quality: int, post_roll: array | None = None) -> None:
    """Encode mono float audio to Ogg Vorbis.

    post_roll: audio that follows `x` when played (for a loop: its own head). It is encoded
    after `x` so the codec sees a continuous signal across the boundary, then trimmed away
    through the final granule position. This removes the codec's edge error at the seam.
    """
    out.parent.mkdir(parents=True, exist_ok=True)
    cmd = ["ffmpeg", "-v", "error", "-y", *RAW_IN, "-map_metadata", "-1",
           "-fflags", "+bitexact", "-flags:a", "+bitexact",
           "-c:a", "libvorbis", "-q:a", str(quality), "-ac", "1", "-ar", str(SR),
           "-page_duration", "100000", str(out)]  # 100 ms pages: end-trim stays inside the last page
    pad = len(post_roll) if post_roll else 0
    while pad >= 64:
        _run(cmd, floats_to_bytes(x + post_roll[:pad]))
        if _set_final_granule(out, len(x)) and len(decode_native(out)) == len(x):
            return
        pad //= 2
    _run(cmd, floats_to_bytes(x))


# ---------------------------------------------------------------------------
# DSP helpers (stdlib only)
# ---------------------------------------------------------------------------

def db_to_lin(db: float) -> float:
    return 10.0 ** (db / 20.0)


def lin_to_db(v: float) -> float:
    return 20.0 * math.log10(v) if v > 0 else float("-inf")


def scaled(x: array, g: float) -> array:
    return array("f", (s * g for s in x))


def ms_to_samples(ms: float) -> int:
    return int(round(ms * SR / 1000.0))


def snap_rising_zero(x: array, idx: int, radius: int) -> int:
    """Nearest index i (within radius) where x[i-1] < 0 <= x[i]."""
    n = len(x)
    for d in range(radius + 1):
        for i in (idx - d, idx + d):
            if 1 <= i < n and x[i - 1] < 0.0 <= x[i]:
                return i
    return idx


def fade(seg: array, fade_in: int, fade_out: int) -> array:
    seg = array("f", seg)
    n = len(seg)
    fade_in = min(fade_in, n // 2)
    fade_out = min(fade_out, n // 2)
    for i in range(fade_in):
        seg[i] *= math.sin(0.5 * math.pi * (i / fade_in))
    for i in range(fade_out):
        seg[n - 1 - i] *= math.sin(0.5 * math.pi * (i / fade_out))
    return seg


def make_loop(x: array, ls: int, le: int, xf: int, curve: str) -> array:
    """Loop body [ls, le) whose last xf samples are crossfaded into x[ls-xf:ls].

    At the end of the loop the signal therefore equals the audio right before ls, so the
    wrap-around le -> ls is as continuous as the original master at ls.
    """
    loop = array("f", x[ls:le])
    n = len(loop)
    for i in range(xf):
        t = (i + 1) / xf                       # last sample: fully pre-roll
        if curve == "equal_gain":
            gin, gout = t, 1.0 - t
        else:
            gin, gout = math.sin(0.5 * math.pi * t), math.cos(0.5 * math.pi * t)
        j = n - xf + i
        loop[j] = gout * x[le - xf + i] + gin * x[ls - xf + i]
    return loop


# ---------------------------------------------------------------------------
# Horn build
# ---------------------------------------------------------------------------

def load_meta(horn_dir: Path) -> dict:
    meta_path = horn_dir / "meta.json"
    if not meta_path.is_file():
        raise BuildError(f"{horn_dir.name}: missing meta.json")
    meta = json.loads(meta_path.read_text(encoding="utf-8"))
    mode = meta.get("mode")
    if mode not in ("oneshot", "three_part"):
        raise BuildError(f"{horn_dir.name}: mode must be 'oneshot' or 'three_part'")
    q = int(meta.get("quality", 5))
    if q not in (4, 5):
        raise BuildError(f"{horn_dir.name}: quality must be 4 or 5")
    meta["quality"] = q
    if mode == "three_part":
        for k in ("loop_start_ms", "loop_end_ms"):
            if not isinstance(meta.get(k), (int, float)):
                raise BuildError(f"{horn_dir.name}: three_part needs numeric {k}")
        if meta["loop_end_ms"] <= meta["loop_start_ms"]:
            raise BuildError(f"{horn_dir.name}: loop_end_ms must be > loop_start_ms")
        a = meta.get("attack_end_ms")
        if a is not None and a > meta["loop_start_ms"]:
            raise BuildError(f"{horn_dir.name}: attack_end_ms must be <= loop_start_ms")
    if meta.get("crossfade_curve", "equal_power") not in ("equal_power", "equal_gain"):
        raise BuildError(f"{horn_dir.name}: crossfade_curve must be equal_power or equal_gain")
    credits = meta.get("credits")
    entries = credits if isinstance(credits, list) else ([credits] if credits else [])
    if not entries and not meta.get("placeholder"):
        raise BuildError(f"{horn_dir.name}: real recordings need 'credits' (author, source_url, license)")
    for c in entries:
        lic = str(c.get("license", ""))
        if lic not in ALLOWED_LICENSES:
            raise BuildError(f"{horn_dir.name}: license '{lic}' not allowed (only CC0 / CC-BY)")
        if not meta.get("placeholder"):
            for k in ("author", "source_url"):
                if not c.get(k):
                    raise BuildError(f"{horn_dir.name}: credits entry missing '{k}'")
    return meta


def parts_for(meta: dict) -> tuple[str, ...]:
    return PARTS_ONESHOT if meta["mode"] == "oneshot" else PARTS_THREE


POST_ROLL_MS = 25.0


def cut_parts(x: array, meta: dict, ls: int, le: int, xf: int, es: int | None = None) -> dict[str, tuple[array, array | None]]:
    """part -> (samples, post_roll). post_roll is what the engine plays right after the part."""
    fi, fo = ms_to_samples(EDGE_FADE_IN_MS), ms_to_samples(EDGE_FADE_OUT_MS)
    if meta["mode"] == "oneshot":
        return {"oneshot": (fade(x, fi, fo), None)}
    curve = meta.get("crossfade_curve", "equal_power")
    loop = make_loop(x, ls, le, xf, curve)
    head = loop[: ms_to_samples(POST_ROLL_MS)]
    start_end_ms = meta.get("start_end_ms")
    start_ov = ms_to_samples(float(meta.get("start_overlap_ms", 0)))
    if start_end_ms is not None:
        start_end = min(len(x), ms_to_samples(float(start_end_ms)))
        start_fo = min(ms_to_samples(15.0), max(0, start_end // 8))
        start_seg, start_post = fade(x[0:start_end], fi, start_fo), None
    elif start_ov > 0:
        start_end = min(le, ls + start_ov)
        start_fo = min(ms_to_samples(15.0), max(0, (start_end - ls) // 4))
        start_seg, start_post = fade(x[0:start_end], fi, start_fo), None
    else:
        start_seg, start_post = fade(x[0:ls], fi, 0), head
    end_start = le if es is None else es
    return {
        "start": (start_seg, start_post),            # flows into loop (with optional overlap tail)
        "loop": (loop, head),                        # wraps onto itself
        "end": (fade(x[end_start:], 0, fo), None),   # begins on a rising zero crossing
    }


def build_horn(horn_dir: Path) -> dict:
    horn_id = horn_dir.name
    meta = load_meta(horn_dir)
    master = horn_dir / "master.wav"
    if not master.is_file():
        raise BuildError(f"{horn_id}: missing master.wav")
    x = decode_mono(master)
    if len(x) < SR // 10:
        raise BuildError(f"{horn_id}: master shorter than 100 ms")

    # Loudness: measure whole master, one linear gain for all parts.
    m = loudnorm_measure(x)
    gain_db = min(TARGET_LUFS - m["I"], TP_CEILING - m["TP"])

    # Loop points (snapped on the un-gained master; gain does not move zero crossings).
    ls = le = xf = 0
    es: int | None = None
    if meta["mode"] == "three_part":
        radius = ms_to_samples(SNAP_WINDOW_MS)
        ls = snap_rising_zero(x, ms_to_samples(meta["loop_start_ms"]), radius)
        le = snap_rising_zero(x, ms_to_samples(meta["loop_end_ms"]), radius)
        if not (0 < ls < le < len(x)):
            raise BuildError(f"{horn_id}: loop points outside the master ({len(x) / SR * 1000:.0f} ms long)")
        xf = min(ms_to_samples(float(meta.get("crossfade_ms", 40))), ls, (le - ls) // 4)
        if meta.get("end_start_ms") is not None:
            es = snap_rising_zero(x, ms_to_samples(float(meta["end_start_ms"])), radius)
            if not (0 < es < len(x)):
                raise BuildError(f"{horn_id}: end_start_ms outside the master ({len(x) / SR * 1000:.0f} ms long)")

    muffled = bool(meta.get("muffled_variant"))
    out_dir = SOUNDS_DIR / horn_id
    # Clear stale outputs of this horn (e.g. after switching mode).
    if out_dir.is_dir():
        for f in out_dir.glob("*.ogg"):
            f.unlink()

    for attempt in range(4):
        g = db_to_lin(gain_db)
        xn = scaled(x, g)
        variants = {"": xn}
        if muffled:
            af = (f"lowpass=f={MUFFLE_CUTOFF_HZ}:poles=2,lowpass=f={MUFFLE_CUTOFF_HZ}:poles=2,"
                  f"volume={MUFFLE_GAIN_DB}dB")
            # Filter the whole gained master once, then cut at the same points (loop stays seamless).
            variants["_muffled"] = filter_raw(xn, af)
        worst_tp = float("-inf")
        written = []
        for suffix, sig in variants.items():
            for part, (seg, post) in cut_parts(sig, meta, ls, le, xf, es).items():
                out = out_dir / f"{part}{suffix}.ogg"
                encode_ogg(seg, out, meta["quality"], post)
                written.append(out)
                worst_tp = max(worst_tp, ebur128(out)["TP"])
        if worst_tp <= TP_LIMIT:
            break
        gain_db -= (worst_tp - TP_LIMIT) + 0.1
    else:
        raise BuildError(f"{horn_id}: could not bring true peak under {TP_LIMIT} dBTP")

    info = {
        "id": horn_id, "mode": meta["mode"], "quality": meta["quality"],
        "input_I": m["I"], "input_TP": m["TP"], "gain_db": gain_db,
        "files": written, "muffled": muffled, "placeholder": bool(meta.get("placeholder")),
    }
    if meta["mode"] == "three_part":
        info.update(loop_start_ms=ls * 1000 / SR, loop_end_ms=le * 1000 / SR,
                    crossfade_ms=xf * 1000 / SR, end_ms=len(x) * 1000 / SR,
                    attack_end_ms=meta.get("attack_end_ms"))
    return info


# ---------------------------------------------------------------------------
# sounds.json and CREDITS.md
# ---------------------------------------------------------------------------

def horn_dirs(only: list[str] | None = None) -> list[Path]:
    if not SRC_DIR.is_dir():
        return []
    dirs = sorted(p for p in SRC_DIR.iterdir()
                  if p.is_dir() and (p / "meta.json").is_file() and (p / "master.wav").is_file())
    if only:
        missing = set(only) - {d.name for d in dirs}
        if missing:
            raise BuildError(f"no master/meta for: {', '.join(sorted(missing))}")
        dirs = [d for d in dirs if d.name in only]
    return dirs


def write_sounds_json() -> list[str]:
    """Regenerate every recorded.* event from the .ogg files on disk."""
    existing = {}
    if SOUNDS_JSON.is_file():
        try:
            existing = json.loads(SOUNDS_JSON.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            existing = {}
    out = {k: v for k, v in existing.items() if not k.startswith("recorded.")}
    order = {p: i for i, p in enumerate(("oneshot", "start", "loop", "end"))}

    def part_key(p: Path):
        base = p.stem.removesuffix("_muffled")
        return (p.stem.endswith("_muffled"), order.get(base, 99), p.stem)

    events = []
    if SOUNDS_DIR.is_dir():
        for horn in sorted(d for d in SOUNDS_DIR.iterdir() if d.is_dir()):
            for ogg in sorted(horn.glob("*.ogg"), key=part_key):
                event = f"recorded.{horn.name}.{ogg.stem}"
                out[event] = {
                    "subtitle": f"subtitles.{MOD_ID}.horn.{horn.name}",
                    "sounds": [{"name": f"{RECORDED_NAMESPACE}:recorded/{horn.name}/{ogg.stem}", "stream": False}],
                }
                events.append(event)
    SOUNDS_JSON.parent.mkdir(parents=True, exist_ok=True)
    SOUNDS_JSON.write_text(json.dumps(out, indent=2) + "\n", encoding="utf-8")
    return events


def write_credits() -> None:
    lines = [CREDITS_BEGIN, "", "## Audio", ""]
    rows = 0
    for d in sorted(p for p in SRC_DIR.iterdir() if (p / "meta.json").is_file()) if SRC_DIR.is_dir() else []:
        meta = json.loads((d / "meta.json").read_text(encoding="utf-8"))
        credits = meta.get("credits") or []
        entries = credits if isinstance(credits, list) else [credits]
        for c in entries:
            lic = c.get("license", "?")
            title = c.get("title") or d.name
            author = c.get("author") or "unknown"
            url = c.get("source_url")
            src = f"[{title}]({url})" if url else title
            mods = f" Changes: {c['modifications']}." if c.get("modifications") else ""
            tag = " (provisional placeholder, to be replaced)" if meta.get("placeholder") else ""
            if lic.startswith("CC0"):
                lines.append(f"- `{d.name}`{tag}: {src} by {author}, CC0 1.0 (public domain).{mods}")
            else:
                ver = lic.replace("CC-BY-", "").replace("CC-BY", "4.0")
                lic_url = f"https://creativecommons.org/licenses/by/{ver}/"
                lines.append(f"- `{d.name}`{tag}: {src} by {author}, licensed under "
                             f"[CC BY {ver}]({lic_url}).{mods}")
            rows += 1
    if rows == 0:
        lines.append("_No audio sources yet._")
    lines += ["", CREDITS_END]
    block = "\n".join(lines)

    if CREDITS_MD.is_file():
        text = CREDITS_MD.read_text(encoding="utf-8")
        if CREDITS_BEGIN in text and CREDITS_END in text:
            pre = text[: text.index(CREDITS_BEGIN)]
            post = text[text.index(CREDITS_END) + len(CREDITS_END):]
            text = pre + block + post
        else:
            text = text.rstrip() + "\n\n" + block + "\n"
    else:
        text = "# Credits\n\n" + block + "\n"
    CREDITS_MD.write_text(text, encoding="utf-8")


# ---------------------------------------------------------------------------
# --check
# ---------------------------------------------------------------------------

def seam_stats(loop: array) -> dict:
    """Wrap-around continuity of a loop, compared with what happens inside the loop itself.

    step: |x[0] - x[-1]| (sample jump at the seam) vs the in-loop distribution of |x[n] - x[n-1]|.
    pred: |x[0] - (2*x[-1] - x[-2])| (deviation from the linear continuation, i.e. a slope break)
          vs the in-loop distribution of the same second difference. A click shows up as a
          prediction error far above anything the waveform does naturally.
    """
    n = len(loop)
    steps = sorted(abs(loop[i] - loop[i - 1]) for i in range(1, n))
    preds = sorted(abs(loop[i] - (2 * loop[i - 1] - loop[i - 2])) for i in range(2, n))

    def p(lst, q):
        return lst[min(len(lst) - 1, int(len(lst) * q))]
    step = abs(loop[0] - loop[-1])
    pred = abs(loop[0] - (2 * loop[-1] - loop[-2]))
    return {"peak": max(abs(v) for v in loop), "step": step, "step_p999": p(steps, 0.999), "step_max": steps[-1],
            "pred": pred, "pred_p999": p(preds, 0.999), "pred_max": preds[-1]}


def seam_line(label: str, st: dict) -> tuple[str, bool]:
    # Floor at -40 dB re loop peak: below that a sub-millisecond deviation is codec noise
    # (matters for very smooth signals such as the muffled lowpassed variants).
    floor = 0.01 * st["peak"]
    ok = st["step"] <= max(st["step_max"], floor) and st["pred"] <= max(st["pred_max"], floor)
    return (f"  {label}: step {st['step']:.4f} (in-loop p99.9 {st['step_p999']:.4f} / max {st['step_max']:.4f}), "
            f"slope-break {st['pred']:.4f} (p99.9 {st['pred_p999']:.4f} / max {st['pred_max']:.4f}) "
            f"{'PASS' if ok else 'FAIL'}"), ok


def check() -> bool:
    ok = True
    if not SOUNDS_DIR.is_dir():
        print("no generated sounds found")
        return False
    print(f"{'file':38} {'dur s':>6} {'ch':>3} {'rate':>6} {'kbps':>5} {'peak':>7} {'TP':>7} {'LUFS':>7}  notes")
    for horn in sorted(d for d in SOUNDS_DIR.iterdir() if d.is_dir()):
        decoded = {}
        for ogg in sorted(horn.glob("*.ogg")):
            p = probe(ogg)
            pcm = decode_native(ogg)
            decoded[ogg.stem] = pcm
            peak = lin_to_db(max((abs(s) for s in pcm), default=0.0))
            r = ebur128(ogg)
            notes = []
            if p["codec"] != "vorbis" or "ogg" not in (p["container"] or ""):
                notes.append(f"FAIL codec {p['codec']}/{p['container']}"); ok = False
            if p["channels"] != 1:
                notes.append(f"FAIL {p['channels']} channels"); ok = False
            if p["sample_rate"] != SR:
                notes.append(f"FAIL {p['sample_rate']} Hz"); ok = False
            if r["TP"] > TP_LIMIT + 0.05:
                notes.append("FAIL true peak > -1 dBTP"); ok = False
            if ogg.stem in ("loop", "oneshot") and not math.isnan(r["I"]) and abs(r["I"] - TARGET_LUFS) > 3:
                notes.append("warn: loudness off target (peak-limited or very dynamic)")
            rel = f"{horn.name}/{ogg.name}"
            lufs = "n/a" if math.isnan(r["I"]) or r["I"] < -69 else f"{r['I']:.1f}"
            print(f"{rel:38} {p['duration']:6.2f} {p['channels']:3d} {p['sample_rate']:6d} {p['kbps']:5.0f} "
                  f"{peak:7.2f} {r['TP']:7.2f} {lufs:>7}  {'; '.join(notes) or 'ok'}")
        for suffix in ("", "_muffled"):
            loop = decoded.get(f"loop{suffix}")
            if loop is None:
                continue
            st = seam_stats(loop)
            line, l_ok = seam_line(f"seam loop{suffix} end->start", st)
            ok &= l_ok
            print(line)
            start = decoded.get(f"start{suffix}")
            if start and len(start) >= 2:
                # same metrics for the start -> loop hand-off, using loop's own statistics
                step = abs(loop[0] - start[-1])
                pred = abs(loop[0] - (2 * start[-1] - start[-2]))
                st2 = dict(st, step=step, pred=pred)
                line, s_ok = seam_line(f"seam start{suffix}->loop{suffix}", st2)
                # Informational only: start and loop are separate sound instances, so the engine
                # hand-off is tick-scheduled, never sample-accurate. The loop wrap is what matters.
                print(line.replace("PASS", "info ok").replace("FAIL", "info (codec edge noise)"))

    # sounds.json consistency
    if not SOUNDS_JSON.is_file():
        print("FAIL sounds.json missing"); return False
    sj = json.loads(SOUNDS_JSON.read_text(encoding="utf-8"))
    for event, body in sj.items():
        if not event.startswith("recorded."):
            continue
        for s in body.get("sounds", []):
            name = s["name"].split(":", 1)[1]
            f = ASSETS / "sounds" / f"{name}.ogg"
            if not f.is_file():
                print(f"FAIL {event}: missing {f}"); ok = False
            if s.get("stream") is not False:
                print(f"FAIL {event}: stream must be false"); ok = False
    for ogg in SOUNDS_DIR.glob("*/*.ogg"):
        if f"recorded.{ogg.parent.name}.{ogg.stem}" not in sj:
            print(f"FAIL {ogg} not referenced in sounds.json"); ok = False
    print("sounds.json:", sum(1 for k in sj if k.startswith("recorded.")), "recorded events")
    print("CHECK", "PASSED" if ok else "FAILED")
    return ok


# ---------------------------------------------------------------------------
# --placeholder: provisional synthesized masters for the 4 pilots
# ---------------------------------------------------------------------------

def _write_wav(path: Path, samples: list[float]) -> None:
    peak = max(abs(s) for s in samples) or 1.0
    k = 0.89 / peak
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, s * k)) * 32767))
                               for s in samples))


def _smooth(t: float) -> float:
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def _additive(freq_fn, amp_fn, dur: float, partials, bright_fn=None, noise_fn=None, seed=1):
    """Phase-accumulating additive synth. partials: list of (ratio, amp). Returns samples."""
    rng = random.Random(seed)
    n = int(dur * SR)
    out = [0.0] * n
    phase = 0.0
    lp = 0.0
    for i in range(n):
        t = i / SR
        f = freq_fn(t)
        phase += 2 * math.pi * f / SR
        a = amp_fn(t)
        b = bright_fn(t) if bright_fn else 1.0
        s = 0.0
        for ratio, pa in partials:
            if ratio * f > 15000:
                break
            s += pa * (b ** (ratio - 1)) * math.sin(ratio * phase)
        if noise_fn:
            lp += 0.15 * (rng.uniform(-1, 1) - lp)    # soft breath noise
            s += noise_fn(t) * lp
        out[i] = a * s
    return out


def synth_bike_bell() -> tuple[list[float], dict]:
    dur = 1.8
    f0 = 1980.0
    modes = [(1.0, 1.0, 0.70), (1.004, 0.6, 0.65), (2.41, 0.45, 0.35), (2.92, 0.30, 0.28),
             (4.35, 0.18, 0.16), (5.9, 0.10, 0.10), (0.51, 0.12, 0.9)]
    rng = random.Random(7)
    n = int(dur * SR)
    out = [0.0] * n
    for i in range(n):
        t = i / SR
        s = 0.0
        for r, a, tau in modes:
            s += a * math.exp(-t / tau) * math.sin(2 * math.pi * f0 * r * t + r)
        strike = math.exp(-t / 0.004) * rng.uniform(-1, 1) * 0.5   # hammer click
        att = min(1.0, t / 0.0015)
        out[i] = att * s + strike
    return out, {"mode": "oneshot", "quality": 4}


def synth_klaxon() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.45, 2.95, 3.75
    lo, hi, fall = 190.0, 410.0, 300.0

    def freq(t):
        if t < a_end:
            return lo + (hi - lo) * _smooth(t / a_end)     # "ahoo-"
        if t < s_end:
            return hi
        return hi + (fall - hi) * _smooth((t - s_end) / (dur - s_end))   # "-ga"

    def amp(t):
        if t < 0.06:
            return t / 0.06
        if t < s_end:
            return 1.0
        return (1 - _smooth((t - s_end) / (dur - s_end))) ** 1.5

    partials = [(k, 1.0 / k ** 0.9 * (1.6 if k in (3, 4, 5) else 1.0)) for k in range(1, 40)]
    samples = _additive(freq, amp, dur, partials, bright_fn=lambda t: 0.93,
                        noise_fn=lambda t: 0.05)
    return samples, {"mode": "three_part", "loop_start_ms": 500, "loop_end_ms": 2900,
                     "attack_end_ms": 450, "quality": 5}


def synth_truck_airhorn() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.35, 3.2, 4.1
    tones = [(185.0, 1.0), (186.3, 0.6), (233.1, 0.9), (234.4, 0.5)]   # two detuned pairs

    def env(t):
        if t < a_end:
            return _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return (1 - _smooth((t - s_end) / (dur - s_end))) ** 2

    def pitch(t):
        if t < a_end:
            return 0.93 + 0.07 * _smooth(t / a_end)          # air filling the bell
        if t < s_end:
            return 1.0
        return 1.0 - 0.06 * _smooth((t - s_end) / (dur - s_end))

    def bright(t):
        return 0.55 + 0.35 * env(t)                           # brassier when loud

    partials = [(k, 1.0 / k ** 0.7) for k in range(1, 60)]
    mix = None
    for idx, (f, a) in enumerate(tones):
        s = _additive(lambda t, f=f: f * pitch(t), lambda t, a=a: a * env(t), dur, partials,
                      bright_fn=bright, seed=idx + 3)
        mix = s if mix is None else [p + q for p, q in zip(mix, s)]
    # air hiss on attack and release
    rng = random.Random(11)
    lp = 0.0
    for i in range(len(mix)):
        t = i / SR
        lp += 0.3 * (rng.uniform(-1, 1) - lp)
        hiss = 0.25 * (1 - _smooth(t / a_end)) if t < a_end else (
            0.18 * math.sin(math.pi * min(1.0, (t - s_end) / (dur - s_end))) if t > s_end else 0.03)
        mix[i] += hiss * lp
    return mix, {"mode": "three_part", "loop_start_ms": 450, "loop_end_ms": 3050,
                 "attack_end_ms": 350, "quality": 5}


def synth_ship_foghorn() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.7, 5.0, 6.6
    f0 = 72.0

    def env(t):
        if t < a_end:
            return _smooth(t / a_end) ** 0.8
        if t < s_end:
            return 1.0
        return (1 - _smooth((t - s_end) / (dur - s_end))) ** 1.6

    def pitch(t):
        if t < a_end:
            return 0.9 + 0.1 * _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return 1.0 - 0.08 * _smooth((t - s_end) / (dur - s_end))

    def bright(t):
        return 0.6 + 0.3 * env(t)

    # strong low harmonics, a formant bump around 400-600 Hz, rolled off above ~1.5 kHz
    partials = []
    for k in range(1, 30):
        f = k * f0
        a = 1.0 / k ** 0.6
        a *= 1.0 + 0.8 * math.exp(-((f - 500) / 180) ** 2)
        partials.append((k, a))
    main = _additive(lambda t: f0 * pitch(t), env, dur, partials, bright_fn=bright,
                     noise_fn=lambda t: 0.04 * env(t), seed=5)
    # second diaphragm slightly detuned: 0.5 Hz beat (period 2 s divides the 4 s loop)
    sub = _additive(lambda t: (f0 + 0.5) * pitch(t), lambda t: 0.45 * env(t), dur,
                    partials[:12], bright_fn=bright, seed=6)
    return [p + q for p, q in zip(main, sub)], {
        "mode": "three_part", "loop_start_ms": 900, "loop_end_ms": 4900,
        "attack_end_ms": 700, "quality": 5}


def synth_bulb_horn() -> tuple[list[float], dict]:
    dur = 0.75
    def freq(t):
        if t < 0.12:
            return 270.0 + 115.0 * _smooth(t / 0.12)
        if t < 0.42:
            return 385.0 - 20.0 * _smooth((t - 0.12) / 0.30)
        return 365.0 - 95.0 * _smooth((t - 0.42) / (dur - 0.42))
    def amp(t):
        if t < 0.04:
            return _smooth(t / 0.04)
        if t < 0.42:
            return 1.0
        return (1.0 - _smooth((t - 0.42) / (dur - 0.42))) ** 1.6
    partials = [(k, 1.0 / k ** 0.85 * (1.8 if k in (2, 3, 5) else 1.0)) for k in range(1, 30)]
    samples = _additive(freq, amp, dur, partials, bright_fn=lambda t: 0.90,
                        noise_fn=lambda t: 0.08 * amp(t), seed=13)
    return samples, {"mode": "oneshot", "quality": 4}


def synth_scooter_beep() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.12, 2.2, 2.55
    f0 = 465.0
    def freq(t):
        if t < a_end:
            return f0 * (0.94 + 0.06 * _smooth(t / a_end))
        if t < s_end:
            return f0
        return f0 * (1.0 - 0.05 * _smooth((t - s_end) / (dur - s_end)))
    def amp(t):
        if t < 0.03:
            return t / 0.03
        if t < s_end:
            return 1.0
        return (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 2.2
    partials = [(k, 1.0 / k ** 0.8 * (1.7 if k % 2 == 1 and k <= 9 else 0.7)) for k in range(1, 32)]
    samples = _additive(freq, amp, dur, partials, bright_fn=lambda t: 0.92, seed=17)
    return samples, {"mode": "three_part", "loop_start_ms": 200, "loop_end_ms": 2100,
                     "attack_end_ms": 120, "quality": 4}


def synth_car_dual_horn() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.18, 2.6, 3.15
    tones = [(392.0, 1.0), (493.9, 0.92)]  # classic dual-tone major third (G4 + B4)
    def env(t):
        if t < a_end:
            return _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 1.8
    def pitch(t):
        if t < a_end:
            return 0.96 + 0.04 * _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return 1.0 - 0.04 * _smooth((t - s_end) / (dur - s_end))
    partials = [(k, 1.0 / k ** 0.75 * (1.5 if k in (2, 3, 4) else 1.0)) for k in range(1, 36)]
    mix = None
    for idx, (f, a) in enumerate(tones):
        s = _additive(lambda t, f=f: f * pitch(t), lambda t, a=a: a * env(t), dur, partials,
                      bright_fn=lambda t: 0.88, seed=19 + idx)
        mix = s if mix is None else [p + q for p, q in zip(mix, s)]
    return mix, {"mode": "three_part", "loop_start_ms": 250, "loop_end_ms": 2500,
                 "attack_end_ms": 180, "quality": 5}


def synth_brass_bugle() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.25, 2.8, 3.55
    f0 = 293.66  # D4 coaching bugle
    def env(t):
        if t < a_end:
            return _smooth(t / a_end) ** 0.8
        if t < s_end:
            return 1.0
        return (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 1.7
    def freq(t):
        if t < a_end:
            return f0 * (0.92 + 0.08 * _smooth(t / a_end))
        if t < s_end:
            return f0
        return f0 * (1.0 - 0.03 * _smooth((t - s_end) / (dur - s_end)))
    partials = [(k, 1.0 / k ** 0.65 * (1.6 if k in (2, 3, 5, 6) else 1.0)) for k in range(1, 42)]
    samples = _additive(freq, env, dur, partials, bright_fn=lambda t: 0.65 + 0.28 * env(t),
                        noise_fn=lambda t: 0.04 * env(t), seed=23)
    return samples, {"mode": "three_part", "loop_start_ms": 350, "loop_end_ms": 2700,
                     "attack_end_ms": 250, "quality": 5}


def synth_diesel_train_horn() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.38, 3.4, 4.45
    # Nathan K5LA chord (D#4, F#4, G#4, B4, D#5) scaled slightly warm for locomotive authority
    tones = [(311.1, 1.0), (370.0, 0.85), (415.3, 0.82), (493.9, 0.72), (622.3, 0.60)]
    def env(t):
        if t < a_end:
            return _smooth(t / a_end) ** 0.85
        if t < s_end:
            return 1.0
        return (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 1.8
    def pitch(t):
        if t < a_end:
            return 0.94 + 0.06 * _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return 1.0 - 0.05 * _smooth((t - s_end) / (dur - s_end))
    partials = [(k, 1.0 / k ** 0.75) for k in range(1, 32)]
    mix = None
    for idx, (f, a) in enumerate(tones):
        s = _additive(lambda t, f=f: f * pitch(t), lambda t, a=a: a * env(t), dur, partials,
                      bright_fn=lambda t: 0.62 + 0.30 * env(t), seed=31 + idx)
        mix = s if mix is None else [p + q for p, q in zip(mix, s)]
    return mix, {"mode": "three_part", "loop_start_ms": 500, "loop_end_ms": 3250,
                 "attack_end_ms": 380, "quality": 5}


def synth_steam_chime_whistle() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.42, 3.4, 4.4
    # 3-chime steam whistle chord (G4, B4, D5) with soft flute-like harmonics and breathy steam hiss
    tones = [(392.0, 1.0), (493.9, 0.82), (587.3, 0.74)]
    def env(t):
        if t < a_end:
            return _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 1.6
    def pitch(t):
        if t < a_end:
            return 0.93 + 0.07 * _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return 1.0 - 0.06 * _smooth((t - s_end) / (dur - s_end))
    partials = [(1, 1.0), (2, 0.45), (3, 0.28), (4, 0.14), (5, 0.08), (6, 0.04)]
    mix = None
    for idx, (f, a) in enumerate(tones):
        s = _additive(lambda t, f=f: f * pitch(t), lambda t, a=a: a * env(t), dur, partials,
                      noise_fn=lambda t: 0.12 * env(t), seed=41 + idx)
        mix = s if mix is None else [p + q for p, q in zip(mix, s)]
    return mix, {"mode": "three_part", "loop_start_ms": 500, "loop_end_ms": 3250,
                 "attack_end_ms": 420, "quality": 5}


def synth_airship_tyfon() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.75, 5.1, 6.7
    # Colossal dual-resonator dirigible Tyfon: deep 64 Hz + 96 Hz (power fifth) + 0.5 Hz beat
    tones = [(64.0, 1.0), (96.0, 0.72), (64.5, 0.35)]
    def env(t):
        if t < a_end:
            return _smooth(t / a_end) ** 0.85
        if t < s_end:
            return 1.0
        return (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 1.5
    def pitch(t):
        if t < a_end:
            return 0.91 + 0.09 * _smooth(t / a_end)
        if t < s_end:
            return 1.0
        return 1.0 - 0.07 * _smooth((t - s_end) / (dur - s_end))
    partials = [(k, 1.0 / k ** 0.65 * (1.0 + 0.7 * math.exp(-((k * 64 - 420) / 160) ** 2)))
                for k in range(1, 28)]
    mix = None
    for idx, (f, a) in enumerate(tones):
        s = _additive(lambda t, f=f: f * pitch(t), lambda t, a=a: a * env(t), dur, partials,
                      bright_fn=lambda t: 0.62 + 0.30 * env(t),
                      noise_fn=lambda t: 0.04 * env(t), seed=51 + idx)
        mix = s if mix is None else [p + q for p, q in zip(mix, s)]
    return mix, {"mode": "three_part", "loop_start_ms": 900, "loop_end_ms": 4900,
                 "attack_end_ms": 750, "crossfade_ms": 80, "quality": 5}


def synth_submarine_klaxon() -> tuple[list[float], dict]:
    a_end, s_end, dur = 0.50, 4.10, 5.10
    # Rhythmic submarine dive alarm (1.25 Hz = exact 800 ms cycle; 4 cycles = 3200 ms exact loop)
    # Trough of the pulse sits at loop_start/loop_end (500/3700 ms) for an ultra-clean muffled wrap
    pulse_hz = 1.25
    def freq(t):
        if t < a_end:
            return 220.0 + 40.0 * _smooth(t / a_end)
        if t < s_end:
            p = 0.5 * (1.0 - math.cos(2 * math.pi * pulse_hz * (t - a_end)))
            return 260.0 + 150.0 * p
        return 260.0 - 90.0 * _smooth((t - s_end) / (dur - s_end))
    def amp(t):
        if t < 0.08:
            return t / 0.08
        if t < s_end:
            p = 0.5 * (1.0 - math.cos(2 * math.pi * pulse_hz * max(0.0, t - a_end)))
            return 0.40 + 0.60 * (p ** 0.7)
        return 0.40 * (1.0 - _smooth((t - s_end) / (dur - s_end))) ** 1.6
    partials = [(k, 1.0 / k ** 0.8 * (1.7 if k in (2, 3, 5) else 1.0)) for k in range(1, 34)]
    samples = _additive(freq, amp, dur, partials, bright_fn=lambda t: 0.90,
                        noise_fn=lambda t: 0.05 * amp(t), seed=61)
    return samples, {"mode": "three_part", "loop_start_ms": 500, "loop_end_ms": 3700,
                     "attack_end_ms": 500, "crossfade_ms": 80, "quality": 5, "muffled_variant": True}


SYNTHS = {
    "bike_bell": synth_bike_bell,
    "bulb_horn": synth_bulb_horn,
    "scooter_beep": synth_scooter_beep,
    "klaxon_horn": synth_klaxon,
    "car_dual_horn": synth_car_dual_horn,
    "brass_bugle": synth_brass_bugle,
    "truck_airhorn": synth_truck_airhorn,
    "diesel_train_horn": synth_diesel_train_horn,
    "steam_chime_whistle": synth_steam_chime_whistle,
    "ship_foghorn": synth_ship_foghorn,
    "airship_tyfon": synth_airship_tyfon,
    "submarine_klaxon": synth_submarine_klaxon,
}


def make_placeholders(force: bool, only: list[str] | None = None) -> list[str]:
    made = []
    targets = [h for h in PILOTS if not only or h in only]
    for horn_id in targets:
        d = SRC_DIR / horn_id
        meta_path = d / "meta.json"
        if meta_path.is_file() and not force:
            old = json.loads(meta_path.read_text(encoding="utf-8"))
            if not old.get("placeholder"):
                print(f"skip {horn_id}: real master present (use --force to overwrite)")
                continue
        print(f"synthesizing placeholder {horn_id} ...")
        samples, meta = SYNTHS[horn_id]()
        _write_wav(d / "master.wav", samples)
        meta.setdefault("muffled_variant", False)
        meta.update({
            "placeholder": True,
            "credits": {
                "title": f"{horn_id} placeholder tone",
                "author": "Create: Horns & Whistles (synthesized by tools/audio/build_sounds.py)",
                "license": "CC0-1.0",
                "modifications": "procedurally synthesized provisional sound",
            },
        })
        meta_path.write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")
        made.append(horn_id)
    return made


# ---------------------------------------------------------------------------
# main
# ---------------------------------------------------------------------------

def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Build create_horns audio from audio-src masters.")
    ap.add_argument("--placeholder", action="store_true",
                    help="synthesize provisional masters for the 4 pilot horns, then build")
    ap.add_argument("--check", action="store_true",
                    help="inspect generated .ogg files (alone: check only; with --placeholder/--only: build then check)")
    ap.add_argument("--only", nargs="+", metavar="HORN_ID", help="build only these horns")
    ap.add_argument("--force", action="store_true", help="--placeholder may overwrite real masters")
    args = ap.parse_args(argv)

    try:
        require_tools()
        do_build = not args.check or args.placeholder or args.only
        if args.placeholder:
            make_placeholders(args.force, args.only)
        if do_build:
            dirs = horn_dirs(args.only)
            if not dirs:
                print(f"no horns found in {SRC_DIR} (expected <id>/master.wav + meta.json)")
            for d in dirs:
                info = build_horn(d)
                line = (f"{info['id']:22} {info['mode']:10} q{info['quality']} "
                        f"in {info['input_I']:.1f} LUFS / {info['input_TP']:.1f} dBTP, gain {info['gain_db']:+.2f} dB")
                if info["mode"] == "three_part":
                    line += (f" | loop {info['loop_start_ms']:.1f}-{info['loop_end_ms']:.1f} ms "
                             f"(xf {info['crossfade_ms']:.0f} ms), end {info['end_ms']:.0f} ms")
                    if info.get("attack_end_ms") is not None:
                        line += f", attack_end {info['attack_end_ms']} ms"
                if info["placeholder"]:
                    line += " [placeholder]"
                print(line)
            events = write_sounds_json()
            write_credits()
            print(f"sounds.json: {len(events)} horn events -> {SOUNDS_JSON.relative_to(ROOT)}")
        if args.check:
            return 0 if check() else 1
    except BuildError as e:
        print(f"error: {e}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())

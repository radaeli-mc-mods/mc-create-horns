"""python tools/audio/synth/horn_clips.py

Second half of horn-clips.mjs: encodes every WAV in build/audio-synth/clips the way build_sounds.py encodes the shipped
clips, adds the underwater variants, and writes generated/synth-horns, a resource folder of the mod that is not committed.
"""
import json
import shutil
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import build_sounds as bs  # noqa: E402

SOURCE = bs.ROOT / "build/audio-synth/clips"
NAMESPACE = "create_horns_synth"
ASSETS = bs.ROOT / "generated/synth-horns/assets" / NAMESPACE
MUFFLE = (f"lowpass=f={bs.MUFFLE_CUTOFF_HZ}:poles=2,lowpass=f={bs.MUFFLE_CUTOFF_HZ}:poles=2,"
          f"volume={bs.MUFFLE_GAIN_DB}dB")
MUFFLED_HORNS = {"submarine_klaxon"}


def write(horn: str, note: str, part: str, x) -> tuple[str, dict]:
    roll = x[: bs.ms_to_samples(25)] if part.startswith("loop") else None
    bs.encode_ogg(x, ASSETS / "sounds" / horn / f"{note}_{part}.ogg", 5, roll)
    return f"{horn}.{note}.{part}", {
        "subtitle": f"subtitles.{bs.MOD_ID}.horn.{horn}",
        "sounds": [f"{NAMESPACE}:{horn}/{note}_{part}"],
    }


def encode(wav: Path) -> list[tuple[str, dict]]:
    horn, (note, part) = wav.parent.name, wav.stem.split("_")
    x = bs.decode_mono(wav)
    events = [write(horn, note, part, x)]
    if horn in MUFFLED_HORNS:
        # run the filter over the loop that comes before, so that neither the loop nor the end begins with its onset
        before = bs.decode_mono(wav.with_name(f"{note}_loop.wav")) if part != "start" else x[:0]
        events.append(write(horn, note, f"{part}_muffled", bs.filter_raw(before + x, MUFFLE)[len(before):]))
    return events


def main() -> None:
    wavs = sorted(SOURCE.glob("*/*_*.wav"))
    if ASSETS.exists():
        shutil.rmtree(ASSETS)
    with ThreadPoolExecutor(6) as pool:
        events = dict(sorted(e for found in pool.map(encode, wavs) for e in found))
    (ASSETS / "sounds.json").write_text(json.dumps(events, indent=2) + "\n", encoding="utf-8")
    size = sum(f.stat().st_size for f in ASSETS.rglob("*.ogg")) / 1e6
    print(f"{len(events)} clips, {size:.1f} MB in {ASSETS.relative_to(bs.ROOT)}")


if __name__ == "__main__":
    main()

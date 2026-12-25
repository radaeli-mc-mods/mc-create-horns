"""python tools/audio/synth/horn_clips.py

Second half of horn-clips.mjs: encodes every WAV in build/audio-synth/clips the way build_sounds.py encodes the
recordings, adds the underwater variants, and writes the clips and sounds.json of the mod. Horns without WAV files keep
the clips they have.
"""
import json
import shutil
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import build_sounds as bs  # noqa: E402

SOURCE = bs.ROOT / "build/audio-synth/clips"
ASSETS = bs.ROOT / "shared/src/main/resources/assets" / bs.MOD_ID
SOUNDS = ASSETS / "sounds/horns"
UNTUNED_NOTE = 12  # HornTuning.DEFAULT: also played by the plain horn.<id>.<part> events
MUFFLE = (f"lowpass=f={bs.MUFFLE_CUTOFF_HZ}:poles=2,lowpass=f={bs.MUFFLE_CUTOFF_HZ}:poles=2,"
          f"volume={bs.MUFFLE_GAIN_DB}dB")
MUFFLED_HORNS = {"submarine_klaxon"}


def write(horn: str, note: str, part: str, x) -> None:
    roll = x[: bs.ms_to_samples(25)] if part.startswith("loop") else None
    bs.encode_ogg(x, SOUNDS / horn / f"{note}_{part}.ogg", 5, roll)


def encode(wav: Path) -> None:
    horn, (note, part) = wav.parent.name, wav.stem.split("_")
    x = bs.decode_mono(wav)
    write(horn, note, part, x)
    if horn in MUFFLED_HORNS:
        # run the filter over the loop that comes before, so that neither the loop nor the end begins with its onset
        before = bs.decode_mono(wav.with_name(f"{note}_loop.wav")) if part != "start" else x[:0]
        write(horn, note, f"{part}_muffled", bs.filter_raw(before + x, MUFFLE)[len(before):])


def events() -> dict:
    """horn.<id>.<note>.<part> for every clip on disk, and horn.<id>.<part> for the untuned horn."""
    out = {}
    for horn in sorted(d for d in SOUNDS.iterdir() if d.is_dir()):
        clips = sorted((int(note), part) for note, part in (f.stem.split("_", 1) for f in horn.glob("*.ogg")))
        names = [(part, note, part) for note, part in clips if note == UNTUNED_NOTE]
        names += [(f"{note}.{part}", note, part) for note, part in clips]
        for name, note, part in names:
            out[f"horn.{horn.name}.{name}"] = {
                "subtitle": f"subtitles.{bs.MOD_ID}.horn.{horn.name}",
                "sounds": [f"{bs.MOD_ID}:horns/{horn.name}/{note}_{part}"],
            }
    return out


def main() -> None:
    wavs = sorted(SOURCE.glob("*/*_*.wav"))
    for horn in {wav.parent.name for wav in wavs}:
        shutil.rmtree(SOUNDS / horn, ignore_errors=True)
    with ThreadPoolExecutor(6) as pool:
        list(pool.map(encode, wavs))
    path = ASSETS / "sounds.json"
    kept = {k: v for k, v in json.loads(path.read_text(encoding="utf-8")).items() if not k.startswith("horn.")}
    path.write_text(json.dumps(kept | events(), indent=1) + "\n", encoding="utf-8")
    clips = list(SOUNDS.rglob("*.ogg"))
    print(f"{len(clips)} clips, {sum(f.stat().st_size for f in clips) / 1e6:.1f} MB in {SOUNDS.relative_to(bs.ROOT)}")


if __name__ == "__main__":
    main()

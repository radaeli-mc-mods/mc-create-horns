#!/usr/bin/env python3
"""Analyze generated SFX takes in a directory.

Decodes every .mp3/.wav take to mono 44.1 kHz 16-bit WAV, renders waveform and
log-frequency spectrogram PNGs via ffmpeg, and prints quantitative metrics
(peak, clipping, DC offset, noise floor, steady sustain region, RMS stability,
fundamental f0 and pitch stability, ASCII envelope) as JSON.

Usage:
    python analyze_takes.py <folder_with_takes>
"""

import json
import math
import os
import struct
import subprocess
import sys
import wave
from pathlib import Path


def run(cmd):
    return subprocess.run(cmd, capture_output=True, text=True, check=True)


def dbfs(val):
    if val <= 1e-9:
        return -120.0
    return 20.0 * math.log10(val)


def estimate_f0_autocorr(samples, sr, fmin=40.0, fmax=600.0):
    n = len(samples)
    if n < 512:
        return 0.0, 0.0
    mean = sum(samples) / n
    x = [s - mean for s in samples]
    energy = sum(s * s for s in x)
    if energy < 1e-9:
        return 0.0, 0.0
    lag_min = max(1, int(sr / fmax))
    lag_max = min(n // 2, int(sr / fmin))
    best_lag = 0
    best_corr = -1.0
    for lag in range(lag_min, lag_max, 2):
        c = sum(x[i] * x[i + lag] for i in range(n - lag)) / energy
        if c > best_corr:
            best_corr = c
            best_lag = lag
    for lag in range(max(lag_min, best_lag - 2), min(lag_max, best_lag + 3)):
        c = sum(x[i] * x[i + lag] for i in range(n - lag)) / energy
        if c > best_corr:
            best_corr = c
            best_lag = lag
    if best_lag == 0:
        return 0.0, 0.0
    return sr / best_lag, best_corr


def analyze_file(src_path: Path):
    base = src_path.parent
    stem = src_path.stem
    wav_path = base / f"{stem}_mono44k.wav" if src_path.suffix.lower() == ".wav" else base / f"{stem}.wav"
    wave_png = base / f"{stem}_wave.png"
    spec_png = base / f"{stem}_spec.png"

    probe = run([
        "ffprobe", "-v", "quiet", "-print_format", "json",
        "-show_format", "-show_streams", str(src_path)
    ])
    info = json.loads(probe.stdout)
    stream = info["streams"][0]

    run([
        "ffmpeg", "-y", "-v", "error", "-i", str(src_path),
        "-ac", "1", "-ar", "44100", "-sample_fmt", "s16", str(wav_path)
    ])
    run([
        "ffmpeg", "-y", "-v", "error", "-i", str(wav_path),
        "-filter_complex", "showwavespic=s=1200x260:colors=#2ea043:scale=lin",
        "-frames:v", "1", str(wave_png)
    ])
    run([
        "ffmpeg", "-y", "-v", "error", "-i", str(wav_path),
        "-lavfi", "showspectrumpic=s=1200x300:mode=combined:color=magma:scale=log:fscale=log:legend=1",
        "-frames:v", "1", str(spec_png)
    ])

    with wave.open(str(wav_path), "rb") as w:
        sr = w.getframerate()
        nframes = w.getnframes()
        raw = w.readframes(nframes)

    samples = [s / 32768.0 for s in struct.unpack(f"<{nframes}h", raw)]
    dur_ms = int(round(1000.0 * nframes / sr))

    peak = max(abs(s) for s in samples) if samples else 0.0
    clipped = sum(1 for s in samples if abs(s) >= 0.999)
    dc = sum(samples) / len(samples) if samples else 0.0

    win = int(sr * 0.05)
    env_db = []
    for i in range(0, len(samples), win):
        chunk = samples[i:i + win]
        if not chunk:
            continue
        rms = math.sqrt(sum(s * s for s in chunk) / len(chunk))
        env_db.append((int(round(1000.0 * i / sr)), dbfs(rms)))

    max_rms_db = max(db for _, db in env_db) if env_db else -120.0
    onset_ms = next((t for t, db in env_db if db > max_rms_db - 25.0), 0)
    tail_end_ms = next((t for t, db in reversed(env_db) if db > max_rms_db - 35.0), dur_ms)

    steady_runs = []
    cur_start = None
    for t, db in env_db:
        if db >= max_rms_db - 3.5:
            if cur_start is None:
                cur_start = t
        else:
            if cur_start is not None:
                steady_runs.append((cur_start, t))
                cur_start = None
    if cur_start is not None:
        steady_runs.append((cur_start, dur_ms))

    s_start, s_end = max(steady_runs, key=lambda r: r[1] - r[0]) if steady_runs else (0, 0)
    steady_dbs = [db for t, db in env_db if s_start <= t < s_end]
    rms_std = 0.0
    if len(steady_dbs) > 1:
        m = sum(steady_dbs) / len(steady_dbs)
        rms_std = math.sqrt(sum((d - m) ** 2 for d in steady_dbs) / len(steady_dbs))

    ds = samples[::4]
    ds_sr = sr / 4.0
    pitch_samples = []
    for t_ms in range(s_start + 150, max(s_start + 150, s_end - 150), 250):
        idx = int(t_ms / 1000.0 * ds_sr)
        seg = ds[idx:idx + int(0.15 * ds_sr)]
        f0, corr = estimate_f0_autocorr(seg, ds_sr)
        pitch_samples.append((t_ms, round(f0, 1), round(corr, 3)))

    f0_vals = [f for _, f, c in pitch_samples if c > 0.35 and f > 0]
    f0_mean = sum(f0_vals) / len(f0_vals) if f0_vals else 0.0
    f0_std = math.sqrt(sum((f - f0_mean) ** 2 for f in f0_vals) / len(f0_vals)) if len(f0_vals) > 1 else 0.0

    bars = " .:-=+*#@"
    ascii_env = "".join(
        bars[max(0, min(8, int((db + 55) / 6.5)))]
        for _, db in env_db[::2]
    )

    return {
        "name": stem,
        "source": str(src_path),
        "wav": str(wav_path),
        "src_sr": stream.get("sample_rate"),
        "src_ch": stream.get("channels"),
        "duration_ms": dur_ms,
        "peak_dbfs": round(dbfs(peak), 2),
        "clipped_samples": clipped,
        "dc_offset": round(dc, 6),
        "max_rms_db": round(max_rms_db, 2),
        "first_50ms_db": round(env_db[0][1], 2) if env_db else -120.0,
        "last_50ms_db": round(env_db[-1][1], 2) if env_db else -120.0,
        "onset_ms": onset_ms,
        "steady_region_ms": [s_start, s_end],
        "steady_duration_ms": s_end - s_start,
        "steady_rms_std_db": round(rms_std, 2),
        "tail_end_ms": tail_end_ms,
        "f0_mean_hz": round(f0_mean, 1),
        "f0_std_hz": round(f0_std, 2),
        "envelope_ascii_100ms": ascii_env,
        "wave_png": str(wave_png),
        "spec_png": str(spec_png),
    }


def main():
    if len(sys.argv) < 2:
        print("Usage: python analyze_takes.py <folder_with_takes>", file=sys.stderr)
        sys.exit(2)
    folder = Path(sys.argv[1])
    inputs = sorted(
        p for p in folder.iterdir()
        if p.is_file() and p.suffix.lower() in {".mp3", ".wav"}
        and not p.stem.endswith("_mono44k")
        and not (p.suffix.lower() == ".wav" and (folder / f"{p.stem}.mp3").exists())
    )
    results = [analyze_file(p) for p in inputs]
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()

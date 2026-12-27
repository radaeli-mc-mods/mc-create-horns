"""Builds the sound of the intros: the horns tuning up, from the samples of the mod, and the taps of the baton.

Run in videos/release-0.3.0, with numpy and ffmpeg: python scripts/make-intro-sounds.py
The times have to match src/scripts.ts.
"""
import subprocess
from pathlib import Path

import numpy as np

RATE = 48000
HORNS = Path("../../shared/src/main/resources/assets/create_horns/sounds/horns")
OUT = Path("public/sound")
# MIDI key of sample 0 of each horn
LOWEST = {
    "ship_foghorn": 29, "airship_tyfon": 36, "ocean_liner_whistle": 36, "klaxon_horn": 41, "truck_airhorn": 44,
    "submarine_klaxon": 46, "diesel_train_horn": 47, "steam_chime_whistle": 54, "car_dual_horn": 55,
    "scooter_beep": 56, "brass_bugle": 58, "british_whistle": 66,
}
SILENCE = 4.0
rng = np.random.default_rng(5)


def sample(horn, name):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-nostdin", "-i", str(HORNS / horn / f"{name}.ogg"), "-ac", "1",
                          "-ar", str(RATE), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(float)


def blast(horn, key, seconds, cents=0.0, settle=0.0):
    """A blast that starts out of tune by some cents and gets to the note in `settle` seconds."""
    index = key - LOWEST[horn]
    assert 0 <= index < 25, (horn, key)
    start, loop, end = (sample(horn, f"{index}_{part}") for part in ("start", "loop", "end"))
    held = int(seconds * RATE)
    body = start
    while len(body) < held * 1.1 + RATE:
        body = np.concatenate([body, loop])
    t = np.arange(held) / RATE
    bend = cents * np.exp(-3 * t / settle) if settle else np.zeros(held)
    held_part = np.interp(np.cumsum(2 ** (bend / 1200)), np.arange(len(body)), body)
    join = min(960, held)
    fade = np.linspace(0, 1, join)
    out = np.concatenate([held_part, np.zeros(len(end) - join)])
    out[held - join:held] = held_part[-join:] * (1 - fade) + end[:join] * fade
    out[held:] = end[join:]
    return out / np.sqrt(np.mean(held_part ** 2))


def put(mix, sound, at, gain, pan=0.0):
    first = int(at * RATE)
    sound = sound[:mix.shape[1] - first] * gain
    mix[0, first:first + len(sound)] += sound * np.sqrt((1 - pan) / 2)
    mix[1, first:first + len(sound)] += sound * np.sqrt((1 + pan) / 2)


def save(mix, name, peak):
    mix = np.tanh(mix / np.abs(mix).max() * 1.3)
    mix *= peak / np.abs(mix).max()
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-b:a", "256k",
                    str(OUT / name)], input=mix.T.astype(np.float32).tobytes(), check=True)


def tuning():
    mix = np.zeros((2, int(5.2 * RATE)))
    # Everyone looks for the A: horn, key, start, cents off, gain, pan
    for horn, key, at, cents, gain, pan in [
        ("brass_bugle", 69, 0.35, 0, 0.8, 0.0),
        ("klaxon_horn", 57, 0.95, -170, 0.6, -0.6),
        ("scooter_beep", 69, 1.25, 130, 0.45, 0.7),
        ("diesel_train_horn", 57, 1.6, -120, 0.7, 0.4),
        ("british_whistle", 81, 1.85, -190, 0.4, -0.4),
        ("ship_foghorn", 45, 2.0, 110, 0.9, 0.2),
        ("steam_chime_whistle", 69, 2.35, 160, 0.5, -0.8),
        ("ocean_liner_whistle", 57, 2.6, -90, 0.7, 0.6),
        ("truck_airhorn", 57, 2.9, 140, 0.6, -0.2),
    ]:
        put(mix, blast(horn, key, SILENCE - at + rng.uniform(-0.03, 0.03), cents, 1.1), at, gain, pan)
    # Someone practises over it
    for step, key in enumerate([62, 66, 69, 74, 69, 66, 62]):
        put(mix, blast("car_dual_horn", key, 0.13), 1.75 + 0.16 * step, 0.5, 0.8)
    for step, key in enumerate([76, 74, 73, 74, 76, 78, 80, 81]):
        put(mix, blast("brass_bugle", key, 0.1), 2.65 + 0.13 * step, 0.55, -0.7)
    # The hall goes quiet
    after = np.arange(mix.shape[1]) / RATE - SILENCE - 0.1
    mix *= np.where(after > 0, np.exp(-after * 9), 1)
    # And one is late
    honk = sample("bulb_horn", "8_oneshot")
    put(mix, honk / np.abs(honk).max(), SILENCE + 0.55, 1.6, 0.3)
    save(mix, "tuning.mp3", 0.6)


def baton():
    mix = np.zeros((2, int(2.4 * RATE)))
    t = np.arange(int(0.25 * RATE)) / RATE
    for at, gain in ((0.7, 0.85), (1.15, 0.9), (1.6, 1.0)):
        knock = sum(level * np.sin(2 * np.pi * pitch * t) * np.exp(-t * decay)
                    for pitch, level, decay in ((620, 0.8, 55), (1370, 0.6, 80), (2650, 0.35, 130)))
        put(mix, knock + rng.normal(size=len(t)) * np.exp(-t * 500) * 0.5, at, gain)
    save(mix, "baton.mp3", 0.6)


tuning()
baton()

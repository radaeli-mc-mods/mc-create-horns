"""Builds the sound of the intros: three ways to tune up with one or two horns of the mod, and the taps of the baton.

Run in videos/fifth-showcase-0.3.0, with numpy and ffmpeg: python scripts/make-intro-sounds.py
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
rng = np.random.default_rng(5)


def sample(horn, name):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-nostdin", "-i", str(HORNS / horn / f"{name}.ogg"), "-ac", "1",
                          "-ar", str(RATE), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(float)


def pitch(sound, near):
    """The pitch of a steady sound, from the peak of its fundamental or of an overtone close to where it should be."""
    size = 1 << 19
    spectrum = np.abs(np.fft.rfft(sound * np.hanning(len(sound)), size))
    best = None
    for overtone in (1, 2, 3, 4):
        low, high = (int(near * overtone * 2 ** (side / 12) * size / RATE) for side in (-0.9, 0.9))
        peak = low + int(spectrum[low:high].argmax())
        if best is None or spectrum[peak] > best[0]:
            best = spectrum[peak], peak * RATE / size / overtone
    return best[1]


def hertz(key):
    return 440 * 2 ** ((key - 69) / 12)


def blast(horn, key, seconds, bend=((0, 0),)):
    """A blast that is off the key by some cents at some seconds: ((0, -80), (1.5, 0)) slides up into the note."""
    index = key - LOWEST[horn]
    assert 0 <= index < 25, (horn, key)
    start, loop, end = (sample(horn, f"{index}_{part}") for part in ("start", "loop", "end"))
    fix = 1200 * np.log2(hertz(key) / pitch(loop, hertz(key)))
    held = int(seconds * RATE)
    body = start
    while len(body) < held * 1.1 + RATE:
        body = np.concatenate([body, loop])
    cents = np.interp(np.arange(held) / RATE, *zip(*bend))
    # A hand does not turn in straight lines
    smooth = int(0.12 * RATE)
    cents = np.convolve(np.pad(cents, smooth, mode="edge"), np.ones(smooth) / smooth, "same")[smooth:-smooth] + fix
    held_part = np.interp(np.cumsum(2 ** (cents / 1200)), np.arange(len(body)), body)
    end = np.interp(np.arange(len(end)) * 2 ** (cents[-1] / 1200), np.arange(len(end)), end, right=0)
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


# The first note of the symphony
G = 67
BUGLE, SCOOTER = "brass_bugle", "scooter_beep"


def together():
    """One horn holds the note. The other comes in flat, slides up, goes past it and settles: the beating slows to a stop."""
    mix = np.zeros((2, int(6.2 * RATE)))
    put(mix, blast(BUGLE, G, 5.2), 0.3, 0.7, -0.35)
    put(mix, blast(SCOOTER, G, 3.9, ((0, -90), (0.7, -90), (1.7, 28), (2.1, 28), (2.8, 0))), 1.6, 0.6, 0.35)
    save(mix, "tuning-together.mp3", 0.45)


def answers():
    """One horn gives the note, the other tries it: too low, a bit too high, and right, with the first one joining in."""
    mix = np.zeros((2, int(7.0 * RATE)))
    for at, cents in ((0.3, -130), (2.3, 55)):
        put(mix, blast(BUGLE, G, 0.6), at, 0.7, -0.35)
        put(mix, blast(SCOOTER, G, 0.7, ((0, cents), (0.7, cents))), at + 0.9, 0.7, 0.35)
    put(mix, blast(BUGLE, G, 2.2), 4.3, 0.7, -0.35)
    put(mix, blast(SCOOTER, G, 1.4), 5.1, 0.6, 0.35)
    save(mix, "tuning-answers.mp3", 0.45)


def wrench():
    """A single horn, tuned like in the game: a turn of the wrench, half a step up, until it gets to the note."""
    mix = np.zeros((2, int(6.0 * RATE)))
    t = np.arange(int(0.06 * RATE)) / RATE
    for step, (at, seconds) in enumerate(((0.3, 0.7), (1.9, 0.7), (3.5, 1.7))):
        put(mix, blast(BUGLE, G - 2 + step, seconds), at, 0.7)
        if step < 2:
            for tooth in range(4):
                click = np.sin(2 * np.pi * (2300 + 150 * tooth) * t) * np.exp(-t * 160)
                put(mix, click + 0.5 * rng.normal(size=len(t)) * np.exp(-t * 300), at + 1.08 + 0.075 * tooth, 0.8, 0.15)
    save(mix, "tuning-wrench.mp3", 0.45)


def baton():
    mix = np.zeros((2, int(2.4 * RATE)))
    t = np.arange(int(0.25 * RATE)) / RATE
    for at, gain in ((0.7, 0.85), (1.15, 0.9), (1.6, 1.0)):
        knock = sum(level * np.sin(2 * np.pi * pitch * t) * np.exp(-t * decay)
                    for pitch, level, decay in ((620, 0.8, 55), (1370, 0.6, 80), (2650, 0.35, 130)))
        put(mix, knock + rng.normal(size=len(t)) * np.exp(-t * 500) * 0.5, at, gain)
    save(mix, "baton.mp3", 0.6)


together()
answers()
wrench()
baton()

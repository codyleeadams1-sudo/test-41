#!/usr/bin/env python3
"""
Synthesises the extra penguin sounds (chirps, bubbles, snores, flaps, belly-slide swish, yawn) and
converts them to .ogg with ffmpeg:   python3 tools/make_sounds.py      (needs numpy + ffmpeg)

Output: src/main/resources/assets/penguinmod/sounds/entity/penguin/*.ogg
"""
import os, subprocess, tempfile, wave
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/penguinmod/sounds/entity/penguin")
SR = 44100


def lowpass(x, n):
    return np.convolve(x, np.ones(n) / n, mode="same")


def tone(freqs, vib_hz=0.0, vib_depth=0.0):
    t = np.arange(len(freqs)) / SR
    f = freqs * (1 + vib_depth * np.sin(2 * np.pi * vib_hz * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    return np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.1 * np.sin(3 * ph)


def bell(n):
    return np.sin(np.linspace(0, np.pi, n)) ** 2


def chirp(rng):
    out = []
    for _ in range(rng.integers(2, 4)):
        n = int(SR * rng.uniform(0.07, 0.12))
        f0 = rng.uniform(900, 1300)
        sweep = np.linspace(f0, f0 * rng.uniform(1.25, 1.6), n)
        out.append(tone(sweep, 24, 0.03) * bell(n))
        out.append(np.zeros(int(SR * 0.035)))
    return np.concatenate(out) * 0.7


def bubble(rng):
    out = []
    for _ in range(rng.integers(2, 5)):
        n = int(SR * 0.09)
        t = np.arange(n) / SR
        f0 = rng.uniform(380, 620)
        f = f0 * np.exp(t * rng.uniform(9, 13))
        env = np.exp(-t * 32) * (1 - np.exp(-t * 500))
        out.append(np.sin(2 * np.pi * np.cumsum(f) / SR) * env)
        out.append(np.zeros(int(SR * rng.uniform(0.04, 0.09))))
    return np.concatenate(out) * 0.75


def snore(rng):
    n = int(SR * rng.uniform(1.0, 1.25))
    breath = bell(n) ** 1.3
    noise = lowpass(rng.normal(size=n), 30) * 3
    t = np.arange(n) / SR
    rattle = np.sin(2 * np.pi * rng.uniform(95, 125) * t) * (0.6 + 0.4 * np.sin(2 * np.pi * 26 * t))
    return (noise * 0.6 + rattle * 0.5) * breath * 0.6


def flap(rng):
    out = np.zeros(int(SR * 0.3))
    for start, vol in ((0.0, 1.0), (rng.uniform(0.07, 0.1), 0.7)):
        n = int(SR * 0.09)
        t = np.arange(n) / SR
        burst = (lowpass(rng.normal(size=n), 6) * 3 + np.sin(2 * np.pi * 85 * t) * 0.8) * np.exp(-t * 45)
        i = int(start * SR)
        out[i:i + n] += burst * vol
    return out * 0.8


def slide(rng):
    n = int(SR * rng.uniform(0.5, 0.65))
    t = np.arange(n) / SR
    noise = rng.normal(size=n)
    swish = (lowpass(noise, 3) - lowpass(noise, 40)) * 2.2
    return swish * (np.sin(np.linspace(0, np.pi, n)) ** 1.6) * 0.7


def yawn(rng):
    n = int(SR * 0.75)
    f = np.linspace(950, 330, n) * (1 + 0.03 * np.sin(2 * np.pi * 6 * np.arange(n) / SR))
    breath = lowpass(rng.normal(size=n), 8) * 0.5
    return (tone(f) * 0.6 + breath) * bell(n) * 0.65


def save(name, data):
    data = data / max(1e-6, np.abs(data).max()) * 0.8
    pcm = (data * 32767).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, name + ".wav")
        with wave.open(wav, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
        os.makedirs(OUT, exist_ok=True)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4",
                        os.path.join(OUT, name + ".ogg")], check=True)


for base, fn, count in (("chirp", chirp, 4), ("bubble", bubble, 3), ("snore", snore, 2),
                        ("flap", flap, 2), ("slide", slide, 2), ("yawn", yawn, 1)):
    for i in range(1, count + 1):
        save("%s%d" % (base, i), fn(np.random.default_rng(1000 * len(base) + i)))
print("sounds written to", OUT)

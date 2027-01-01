"""Sonidos propios, sintetizados con synth.py: voces de criatura, hechizos, avisos y ambiente de cada dimensión.
`python3 gen_sounds.py` rehace todo (con nombres, solo esos: `python3 gen_sounds.py dragon cast_fire`); escribe `sounds/`, `sounds.json` y los subtítulos.
`python3 gen_sounds.py vista salida.png` dibuja los espectrogramas y `python3 gen_sounds.py medir` lista duración y volumen."""
import os
import subprocess
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

from res import A, lang, w
from synth import (BELL, GLASS, METAL, SR, STONE, TAU, band, beast, cycle, filtered, finish, glide, horn, limited, loudness, mix, mouth, noise, place,
                   pluck, reverb, saw, scatter, shape, sine, size, struck, sweep, throat, wander)

ROAR, SAY, PAIN = -11.5, -17.0, -14.5                       # volúmenes, medidos en los sonidos del juego


def jaws(scale, open_=1.0):
    """Boca de un animal: `scale` 1 = como la de una persona; menor = más grande y grave."""
    return [(480 * scale * open_, 150 * scale, 1), (1120 * scale, 230 * scale, 0.75), (2350 * scale, 420 * scale, 0.45), (3600 * scale, 700 * scale, 0.28)]


def noisy(seconds, low, high, seed, tilt=0.5):
    return band(noise(size(seconds), seed, tilt), low, high)


def env(sig, *points):
    return sig * glide(points, len(sig))


# ── Voces ────────────────────────────────────────────────────────────────────────────────────────────────────────────
def dragon():
    def purr(seed, pitch, long):
        return mix((beast(long, [(0, pitch), (0.4, pitch * 1.25), (1, pitch * 0.8)], jaws(0.55), [(0, 0), (0.15, 0.8), (0.55, 1), (1, 0)], seed, 0.95, 17, 0.45, 2.2), 1),
                   (env(sweep(noise(size(long), seed + 5, 0.4), [(0, 500), (0.5, 1100), (1, 380)], 0.7), (0, 0), (0.3, 0.3), (0.6, 1), (1, 0)), 0.22))

    def cry(seed, low, top, long, scream):
        return mix((beast(long, [(0, low), (0.18, top), (0.55, top * 0.86), (1, low * 0.55)], jaws(0.66), [(0, 0), (0.07, 1), (0.6, 0.9), (1, 0)], seed, 0.7, 31, 0.5, 3.4,
                          [(0, 0.6), (0.2, 1.25), (0.7, 1.1), (1, 0.55)], 0.8, scream), 1),
                   (env(sine([(0, 62), (0.2, 78), (1, 34)], size(long)), (0, 0), (0.1, 1), (0.7, 0.6), (1, 0)), 0.45),
                   (env(sweep(noise(size(long), seed + 8, 0.3), [(0, 700), (0.25, 2300), (1, 600)], 0.8), (0, 0), (0.15, 1), (0.6, 0.5), (1, 0)), 0.3))
    return {"ambient": [purr(1, 52, 1.9), purr(4, 61, 1.5), purr(8, 46, 2.3)],
            "hurt": [cry(11, 130, 215, 0.65, 0.4), cry(14, 150, 190, 0.5, 0.5)],
            "death": [reverb(mix((cry(21, 95, 190, 3.0, 0.45), 1), (place(3.0, [(1.9 + i * 0.16 * (1 + i * 0.12), purr(30 + i, 44, 0.3), 1 - i * 0.13) for i in range(5)]), 0.4)), 1.0, 0.2, 2500)],
            "roar": [reverb(cry(s, 80, t, 2.7, 0.5), 1.5, 0.26, 2800) for s, t in ((31, 172), (37, 150))]}


def whale(points, long, seed, partials=7, vib=4.5):
    """Canto de ballena: un tono con pocos armónicos que se desliza."""
    n = size(long)
    freq = glide(points, n, True) * (1 + 0.012 * np.sin(TAU * vib * np.arange(n) / SR) + 0.01 * wander(n, 3, seed))
    phase = np.cumsum(freq) / SR
    tone = sum(np.sin(TAU * phase * k + k) / k ** 1.25 * (0.75 + 0.25 * wander(n, 4, seed + k)) for k in range(1, partials))
    return env(tone, (0, 0), (0.15, 1), (0.75, 0.8), (1, 0))


def leviathan():
    wet = lambda s, seconds=2.4: reverb(band(s, 30, 2600, 1), seconds, 0.42, 1500)

    def call(seed, points, long):
        return wet(mix((whale(points, long, seed), 1), (whale([(t, f * 1.498) for t, f in points], long, seed + 3, 4), 0.35),
                       (beast(long, [(t, f * 0.5) for t, f in points], jaws(0.3), [(0, 0), (0.3, 0.7), (1, 0)], seed + 6, 0.9, 11, 0.3, 2), 0.5)))

    def bellow(seed, top, long):
        points = [(0, top * 0.5), (0.2, top), (0.6, top * 0.8), (1, top * 0.32)]
        return wet(mix((beast(long, points, jaws(0.4), [(0, 0), (0.08, 1), (0.65, 0.9), (1, 0)], seed, 0.8, 19, 0.5, 4, [(0, 0.5), (0.25, 1.3), (1, 0.5)], 1, 0.3), 1),
                       (whale([(t, f * 3) for t, f in points], long, seed + 2), 0.5), (env(sine([(0, 48), (1, 27)], size(long)), (0, 0), (0.1, 1), (1, 0)), 0.7)), 2.0)
    return {"ambient": [call(1, [(0, 120), (0.35, 210), (0.6, 185), (1, 95)], 2.6), call(5, [(0, 230), (0.5, 130), (1, 160)], 2.2), call(9, [(0, 90), (0.7, 145), (1, 70)], 2.8)],
            "hurt": [bellow(13, 120, 0.8), bellow(17, 145, 0.7)],
            "death": [wet(mix((bellow(21, 110, 3.4), 1), (whale([(0, 320), (0.3, 250), (1, 60)], 4.2, 23), 0.8)), 3)],
            "roar": [bellow(31, 105, 2.9), bellow(35, 90, 3.2)]}


def serpent():
    def hiss(seed, long, growl):
        n = size(long)
        rattle = 0.45 + 0.55 * np.clip(np.sin(TAU * np.cumsum(27 * (1 + 0.15 * wander(n, 5, seed))) / SR), 0, 1)
        air = mouth(noise(n, seed), [(3400, 900, 0.8), (5600, 1500, 1), (8600, 2600, 0.7)], [(0, 0.85), (0.4, 1.1), (1, 0.8)], -0.2) * rattle
        low = beast(long, [(0, 70), (0.5, 92), (1, 60)], jaws(0.6), [(0, 0), (0.3, 1), (1, 0)], seed + 3, 0.95, 22, 0.3)
        return mix((env(air, (0, 0), (0.12, 1), (0.6, 0.7), (1, 0)), 1), (low, growl))
    return {"ambient": [hiss(1, 1.5, 0.35), hiss(4, 1.1, 0.2), hiss(7, 1.9, 0.5)], "hurt": [hiss(11, 0.5, 0.9), hiss(14, 0.42, 1.0)],
            "death": [mix((hiss(21, 2.4, 0.6), 1), (beast(2.2, [(0, 190), (1, 45)], jaws(0.6), [(0, 0), (0.05, 1), (1, 0)], 23, 0.8), 0.9))],
            "roar": [mix((hiss(31, 2.0, 0.5), 0.7), (beast(2.0, [(0, 110), (0.2, 235), (1, 80)], jaws(0.7), [(0, 0), (0.08, 1), (0.6, 0.8), (1, 0)], 33, 0.8, 30, 0.5, 3.5, scream=0.7), 1))]}


def brute():
    def grunt(seed, points, long, vowel=1.0, scale=0.74, rough=0.55):
        return beast(long, points, [(560 * scale * vowel, 120, 1.3), (1080 * scale, 190, 1.1), (2400 * scale, 400, 0.6)], [(0, 0), (0.1, 1), (0.55, 0.75), (1, 0)], seed, rough, 24, 0.4, 3.2,
                     [(0, 0.75), (0.3, 1.1), (1, 0.7)], 0.25, 0, -0.35)
    return {"ambient": [grunt(1, [(0, 84), (0.3, 104), (1, 70)], 0.85), place(1.5, [(0, grunt(4, [(0, 92), (1, 78)], 0.45), 0.8), (0.55, grunt(6, [(0, 80), (0.4, 98), (1, 62)], 0.9, 0.7), 1)]),
                        grunt(8, [(0, 66), (0.5, 80), (1, 58)], 1.3, 0.65, 0.7, 0.85)],
            "hurt": [grunt(11, [(0, 150), (0.2, 185), (1, 110)], 0.42, 1.25, 0.8), grunt(14, [(0, 135), (0.3, 160), (1, 92)], 0.5, 1.1, 0.8)],
            "death": [mix((grunt(21, [(0, 165), (0.25, 150), (1, 42)], 1.9, 1.2, 0.78, 0.7), 1), (place(2.2, [(1.55, struck(STONE, 62, 0.6, 3, 0.2), 1)]), 0.55))],
            "roar": [reverb(beast(2.1, [(0, 90), (0.2, 168), (0.6, 150), (1, 62)], jaws(0.72), [(0, 0), (0.08, 1), (0.65, 0.9), (1, 0)], s, 0.75, 27, 0.5, 3.6, [(0, 0.6), (0.2, 1.3), (1, 0.6)], 0.7, 0.25), 1.0, 0.18) for s in (31, 36)]}


def spirit():
    def wail(seed, points, long, mix_=0.5):
        n = size(long)
        breathy = sweep(noise(n, seed), points, 0.12) * 3 + sweep(noise(n, seed + 1), [(t, f * 2.03) for t, f in points], 0.1)
        tone = sine([(t, f) for t, f in points], n) * (0.7 + 0.3 * np.sin(TAU * 5.2 * np.arange(n) / SR))
        voice = env(breathy + 1.2 * tone + 0.5 * sine([(t, f * 1.19) for t, f in points], n), (0, 0), (0.3, 1), (0.65, 0.8), (1, 0))
        return reverb(voice, 1.8, mix_, 3500)
    return {"ambient": [wail(1, [(0, 420), (0.4, 640), (1, 380)], 1.5), wail(4, [(0, 700), (0.5, 520), (1, 610)], 1.2), wail(7, [(0, 330), (0.7, 480), (1, 300)], 1.9)],
            "hurt": [wail(11, [(0, 900), (0.3, 1350), (1, 800)], 0.45, 0.35), wail(14, [(0, 1100), (1, 680)], 0.4, 0.35)],
            "death": [wail(21, [(0, 1250), (0.25, 980), (1, 190)], 2.2)]}


def stalker():
    def snarl(seed, points, long, scream=0.0, rate=36):
        return beast(long, points, [(620, 200, 0.9), (1500, 320, 1), (2850, 600, 0.6)], [(0, 0), (0.12, 0.9), (0.6, 1), (1, 0)], seed, 0.9, rate, 0.75, 2.8, [(0, 0.8), (0.5, 1.1), (1, 0.85)], 0.35, scream, 0)
    return {"ambient": [snarl(1, [(0, 96), (0.5, 122), (1, 90)], 1.2), snarl(4, [(0, 118), (1, 84)], 0.9, 0, 30), snarl(7, [(0, 82), (0.6, 110), (1, 88)], 1.7, 0, 27)],
            "hurt": [snarl(11, [(0, 260), (0.3, 340), (1, 190)], 0.35, 0.35), snarl(14, [(0, 300), (1, 170)], 0.3, 0.3)],
            "death": [snarl(21, [(0, 330), (0.3, 240), (1, 70)], 1.3, 0.4)],
            "roar": [reverb(snarl(31, [(0, 120), (0.25, 250), (0.7, 215), (1, 95)], 1.6, 0.55), 0.8, 0.18)]}


def crawler():
    click = lambda r, i: modal_click(r.uniform(1400, 4200), r.integers(1, 999))

    def chitter(seed, long, count, hiss):
        beats = np.floor(np.random.default_rng(seed).uniform(0, 1, 400) * long * 13) / (long * 13)
        clicks = scatter(long, count, click, seed, lambda u: beats[int(u * 399)] * 0.95)
        n = size(long)
        creak = band(throat([(0, 46), (0.5, 70), (1, 40)], n, seed, 1, 15, 0.12), 700, 3200)
        return mix((clicks, 1), (env(creak, (0, 0), (0.2, 1), (0.7, 0.6), (1, 0)), 0.5), (env(noisy(long, 3500, 9000, seed + 2, 0), (0, 0), (0.3, 1), (1, 0)), hiss))

    def shriek(seed, long, top):
        n = size(long)
        cry = band(throat([(0, top * 0.7), (0.15, top), (1, top * 0.5)], n, seed, 0.9, 58, 0.08), 900, 6500)
        return mix((env(cry, (0, 0), (0.05, 1), (0.5, 0.7), (1, 0)), 1), (env(noisy(long, 3000, 9000, seed, 0), (0, 1), (1, 0)), 0.4), (scatter(long, 9, click, seed), 0.4))
    return {"ambient": [chitter(1, 0.9, 14, 0.12), chitter(4, 1.3, 20, 0.2), chitter(7, 0.6, 9, 0.08)], "hurt": [shriek(11, 0.35, 620), shriek(14, 0.3, 740)],
            "death": [mix((shriek(21, 1.1, 680), 1), (chitter(23, 1.5, 26, 0.2), 0.7))]}


def modal_click(hz, seed):
    return struck(STONE, hz, 0.06, int(seed), 0.9, 0.0005)


def worm():
    def squelch(seed, long, count):
        def bubble(r, i):
            low, span = r.uniform(90, 330), r.uniform(0.05, 0.16)
            return env(sine([(0, low), (1, low * r.uniform(1.8, 3.4))], size(span)), (0, 0), (0.2, 1), (1, 0))
        n = size(long)
        gut = mouth(noise(n, seed, 1) * (0.4 + 0.6 * np.clip(wander(n, 14, seed), 0, 1)), [(210, 90, 1), (520, 160, 0.9), (1250, 400, 0.4)], [(0, 0.7), (0.5, 1.5), (1, 0.6)])
        return mix((env(gut, (0, 0), (0.2, 1), (0.7, 0.8), (1, 0)), 1), (scatter(long, count, bubble, seed), 0.55), (env(noisy(long, 28, 75, seed + 3, 0), (0, 0), (0.3, 1), (1, 0)), 0.6))

    def howl(seed, long, top):
        return mix((beast(long, [(0, top * 0.6), (0.2, top), (1, top * 0.4)], jaws(0.45), [(0, 0), (0.08, 1), (0.6, 0.8), (1, 0)], seed, 1, 21, 0.9, 3.5, [(0, 0.5), (0.3, 1.5), (1, 0.5)], 0.8, 0.25), 1),
                   (squelch(seed + 2, long, int(long * 14)), 0.55))
    return {"ambient": [squelch(1, 1.3, 14), squelch(4, 1.0, 9), squelch(7, 1.7, 20)], "hurt": [howl(11, 0.5, 150), howl(14, 0.45, 175)],
            "death": [howl(21, 2.3, 140)], "roar": [reverb(howl(31, 2.4, 118), 1.2, 0.2, 2200)]}


def grind(seed, long, tone=1.0):
    """Piedra que roza con piedra: se engancha y se suelta."""
    n = size(long)
    grip = np.clip(wander(n, 19, seed) + 0.35 * wander(n, 60, seed + 1) + 0.25, 0, 1)
    return mouth(noise(n, seed + 2, 0.7) * grip, [(140 * tone, 50, 1), (330 * tone, 70, 0.9), (690 * tone, 120, 0.8), (1500 * tone, 300, 0.5)], [(0, 0.9), (0.5, 1.1), (1, 0.85)])


def debris(seed, long, count, low=160, high=1500):
    return scatter(long, count, lambda r, i: struck(STONE, r.uniform(low, high), r.uniform(0.05, 0.2), i, 0.6), seed, lambda u: u ** 1.7 * 0.9, 0.7)


def golem():
    def step(seed, hz):
        return mix((struck(METAL, hz, 0.7, seed, 0.8), 1), (struck(STONE, hz * 0.7, 0.35, seed + 1, 1), 0.8), (env(noisy(0.25, 60, 400, seed), (0, 1), (1, 0)), 0.6))
    groan = lambda seed, long, pitch: mix((env(grind(seed, long), (0, 0), (0.2, 1), (0.7, 0.8), (1, 0)), 1),
                                          (beast(long, pitch, jaws(0.5), [(0, 0), (0.3, 1), (1, 0)], seed, 0.9, 13, 0.1, 2), 0.55))
    return {"ambient": [groan(1, 1.3, 42), groan(4, 1.0, 50), groan(7, 1.6, 38)], "hurt": [step(11, 210), step(14, 262)],
            "death": [mix((groan(21, 2.2, [(0, 85), (1, 28)]), 0.8), (place(2.6, [(0.35 * i, step(23 + i, 190 - 24 * i), 1 - 0.1 * i) for i in range(5)]), 1), (debris(25, 2.5, 46), 0.6))],
            "roar": [reverb(mix((groan(31, 1.9, [(0, 60), (0.3, 104), (1, 48)]), 1), (beast(1.9, [(0, 62), (0.25, 112), (1, 46)], jaws(0.6), [(0, 0), (0.1, 1), (0.6, 0.8), (1, 0)], 33, 0.9, 22, 0.4, 4), 0.9), (step(35, 150), 0.6)), 1.0, 0.2)]}


def crystal():
    def chime(seed, tones, long=1.1):
        return reverb(place(long + 0.5, [(i * 0.09, struck(GLASS, hz, long, seed + i, 0.05, 0.002), 1 - i * 0.12) for i, hz in enumerate(tones)]), 1.3, 0.35, 8000)

    def smash(seed, long, count):
        shards = scatter(long, count, lambda r, i: struck(GLASS, r.uniform(1500, 5200), r.uniform(0.08, 0.4), i, 0.4), seed, lambda u: u ** 2.2 * 0.85, 0.75)
        return mix((shards, 1), (env(noisy(0.12, 2500, 12000, seed, 0), (0, 1), (1, 0)), 0.7), (struck(GLASS, 520, 0.4, seed, 0.5), 0.5))
    return {"ambient": [chime(1, (880, 1318, 1174)), chime(4, (1046, 784)), chime(7, (659, 988, 1480, 1244))], "hurt": [smash(11, 0.35, 9), smash(14, 0.3, 7)],
            "death": [reverb(mix((smash(21, 1.6, 60), 1), (chime(23, (1244, 932, 622, 466)), 0.5)), 1.2, 0.2, 8000)]}


def bones(seed, long, count, low=650, high=2300):
    return scatter(long, count, lambda r, i: struck(STONE, r.uniform(low, high), r.uniform(0.04, 0.11), i, 0.5), seed, lambda u: (np.floor(u * 9) + u * 0.7) / 10, 0.3)


def whisper(seed, long, scale=0.9):
    """Susurro: aire por una boca que va cambiando de vocal, con sílabas."""
    n = size(long)
    beat = np.clip(np.sin(TAU * 3.1 * np.arange(n) / SR + 2 * wander(n, 3, seed)) + 0.35, 0, 1) ** 1.5
    vowels = [(i / 7, v) for i, v in enumerate((0.8, 1.35, 0.95, 1.5, 0.75, 1.2, 1.0, 0.85))]
    return mouth(noise(n, seed + 1, 0.2) * beat, [(620 * scale, 120, 0.9), (1500 * scale, 180, 1), (2900 * scale, 380, 0.7), (5200 * scale, 1500, 0.35)], vowels)


def lich():
    def murmur(seed, long):
        return reverb(mix((env(whisper(seed, long), (0, 0.3), (0.5, 1), (1, 0)), 1), (bones(seed + 2, long, 9), 0.45),
                          (beast(long, [(0, 72), (1, 58)], jaws(0.8), [(0, 0), (0.4, 1), (1, 0)], seed, 1, 15, 0.1, 2), 0.3)), 1.3, 0.32, 4200)
    rattle = lambda seed, long, count, top: mix((bones(seed, long, count), 1), (beast(long, [(0, top), (1, top * 0.55)], jaws(1.0), [(0, 0), (0.1, 1), (1, 0)], seed, 0.9, 33, 0.9, 2.6), 0.75))
    return {"ambient": [murmur(1, 1.6), murmur(4, 1.2), murmur(7, 2.0)], "hurt": [rattle(11, 0.4, 9, 210), rattle(14, 0.35, 8, 240)],
            "death": [reverb(mix((rattle(21, 1.6, 30, 230), 1), (env(whisper(23, 2.4), (0, 0), (0.4, 1), (1, 0)), 0.7), (spirit_fall(25), 0.6)), 1.8, 0.35)],
            "roar": [reverb(mix((beast(2.0, [(0, 92), (0.3, 176), (1, 70)], jaws(0.85), [(0, 0), (0.15, 1), (0.6, 0.9), (1, 0)], 31, 0.85, 29, 0.9, 3.5, scream=0.35), 1), (whisper(33, 2.0, 0.7), 0.5), (bones(35, 1.2, 14), 0.4)), 1.7, 0.33)]}


def spirit_fall(seed):
    n = size(2.2)
    return env(sweep(noise(n, seed), [(0, 1100), (0.3, 850), (1, 170)], 0.15) * 2 + sine([(0, 1100), (0.3, 850), (1, 170)], n), (0, 0), (0.15, 1), (1, 0))


def throb(hz, long=0.5):
    """Latido: dos golpes sordos."""
    beat = lambda f: env(np.tanh(2.5 * sine([(0, f * 2.2), (0.15, f), (1, f * 0.75)], size(0.24))), (0, 0), (0.04, 1), (1, 0))
    return place(long, [(0, beat(hz), 1), (0.2, beat(hz * 0.88), 0.75)])


def sculk():
    def pulse(seed, long, top):
        n = size(long)
        warble = sine([(0, top * 0.5), (0.5, top), (1, top * 0.4)], n) * (0.5 + 0.5 * np.sin(TAU * np.cumsum(glide([(0, 9), (1, 31)], n)) / SR))
        ticks = scatter(long, int(long * 16), lambda r, i: modal_click(r.uniform(900, 2600), i), seed)
        return reverb(mix((throb(60, long), 0.7), (env(warble + 0.6 * sine([(0, top * 0.53), (0.5, top * 1.06), (1, top * 0.43)], n), (0, 0), (0.3, 1), (1, 0)), 0.45), (ticks, 0.35)), 1.1, 0.3, 2600)
    cry = lambda seed, long, top: reverb(mix((beast(long, [(0, top * 0.7), (0.2, top), (1, top * 0.4)], jaws(0.6), [(0, 0), (0.1, 1), (0.5, 0.7), (1, 0)], seed, 1, 41, 0.4, 3.2), 1),
                                             (env(sine([(0, top * 6), (1, top * 2)], size(long)) * np.sin(TAU * 67 * np.arange(size(long)) / SR), (0, 0), (0.1, 1), (1, 0)), 0.4)), 0.9, 0.25, 2600)
    return {"ambient": [pulse(1, 1.1, 520), pulse(4, 0.8, 380), pulse(7, 1.5, 640)], "hurt": [cry(11, 0.45, 170), cry(14, 0.4, 205)], "death": [mix((cry(21, 2.0, 185), 1), (pulse(23, 1.9, 300), 0.5))],
            "roar": [reverb(mix((cry(31, 2.3, 125), 1), (env(sine([(0, 70), (0.2, 88), (1, 31)], size(2.3)), (0, 0), (0.1, 1), (1, 0)), 0.6)), 1.4, 0.22)]}


def choir(long, notes, seed, scale=0.85):
    """Coro grave: muchas gargantas casi afinadas en cada nota."""
    n = size(long)
    voices = sum(throat(hz * d, n, seed + i * 7 + j, 0.1, 5, 0.012) for i, hz in enumerate(notes) for j, d in enumerate((0.994, 1.0, 1.007)))
    return mouth(voices, [(430 * scale, 90, 1), (820 * scale, 120, 0.8), (2500 * scale, 300, 0.25)], [(0, 0.85), (0.5, 1.15), (1, 0.9)], 0.3)


def devourer():
    def speak(seed, long, top, scream=0.3):
        body = [(0, top * 0.6), (0.2, top), (0.6, top * 0.8), (1, top * 0.4)]
        wave = beast(long, body, jaws(0.42), [(0, 0), (0.1, 1), (0.65, 0.9), (1, 0)], seed, 0.85, 18, 0.6, 4, [(0, 0.55), (0.25, 1.35), (1, 0.6)], 1, scream)
        ghost = reverb(env(choir(long, (55, 58.3, 82.4, 116.5), seed + 3), (0, 0), (0.25, 1), (1, 0)), 1.5, 0.5, 2200)
        back = reverb(wave[::-1], 1.0, 0.6, 2500, tail=False)[::-1]
        return mix((wave, 1), (ghost, 0.5), (back, 0.3), (env(sine([(0, 55), (0.2, 69), (1, 26)], size(long)), (0, 0), (0.1, 1), (1, 0)), 0.7))
    breathe = lambda seed, long: reverb(mix((env(sweep(noise(size(long), seed, 0.5), [(0, 260), (0.45, 900), (0.55, 700), (1, 210)], 0.6), (0, 0), (0.4, 1), (0.5, 0.25), (0.65, 0.9), (1, 0)), 0.7),
                                            (beast(long, [(0, 36), (0.5, 44), (1, 33)], jaws(0.4), [(0, 0), (0.3, 0.8), (0.65, 1), (1, 0)], seed, 1, 12, 0.2, 3), 1),
                                            (env(whisper(seed + 2, long, 0.55), (0, 0), (0.6, 1), (1, 0)), 0.35)), 1.6, 0.3, 2200)
    return {"ambient": [breathe(1, 2.6), breathe(4, 2.2), breathe(7, 3.0)], "hurt": [speak(11, 0.8, 120, 0.4), speak(14, 0.7, 138, 0.4)],
            "death": [reverb(mix((speak(21, 4.0, 115, 0.5), 1), (env(choir(5.0, (110, 116.5, 164.8, 233), 25), (0, 0), (0.5, 1), (1, 0)), 0.6), (place(5.0, [(3.4, struck(BELL, 55, 2.5, 3, 0.4), 1)]), 0.6)), 2.5, 0.3)],
            "roar": [reverb(speak(31, 3.2, 104, 0.45), 2.2, 0.28, 2600), reverb(speak(36, 2.8, 92, 0.35), 2.2, 0.28, 2600)]}


def imp():
    def cackle(seed, count, top, step=0.105):
        syllable = lambda i: beast(0.1, [(0, top * 1.1 * (1 - 0.06 * i)), (1, top * 0.8 * (1 - 0.06 * i))], jaws(1.5), [(0, 0), (0.15, 1), (1, 0)], seed + i, 0.35, 45, 0.35, 2)
        return place(count * step + 0.1, [(i * step, syllable(i), 1 - 0.07 * i) for i in range(count)])
    yelp = lambda seed, long, top: beast(long, [(0, top), (0.2, top * 1.4), (1, top * 0.7)], jaws(1.5), [(0, 0), (0.1, 1), (1, 0)], seed, 0.5, 50, 0.3, 2.5)
    return {"ambient": [cackle(1, 5, 360), cackle(4, 3, 420, 0.13), cackle(7, 7, 330, 0.095)], "hurt": [yelp(11, 0.25, 480), yelp(14, 0.22, 560)], "death": [beast(0.9, [(0, 620), (0.2, 560), (1, 150)], jaws(1.4), [(0, 0), (0.1, 1), (1, 0)], 21, 0.6, 38)]}


def screech():
    def cry(seed, points, long, grit=0.5):
        n = size(long)
        tone = sine(points, n) + 0.5 * sine([(t, f * 2.01) for t, f in points], n) + grit * sweep(noise(n, seed), points, 0.18) * 3 + grit * 0.5 * band(throat([(t, f / 3) for t, f in points], n, seed, 0.9, 70, 0.05), 1200, 6000)
        return reverb(env(tone, (0, 0), (0.05, 1), (0.55, 0.8), (1, 0)), 0.7, 0.16, 6000)
    return {"ambient": [cry(1, [(0, 1900), (0.12, 2700), (1, 1500)], 0.9), cry(4, [(0, 2300), (0.3, 2500), (1, 1750)], 0.6), place(1.2, [(0, cry(7, [(0, 2100), (1, 2600)], 0.2), 0.7), (0.3, cry(8, [(0, 2700), (1, 1400)], 0.8), 1)])],
            "hurt": [cry(11, [(0, 2900), (1, 1900)], 0.28, 0.9), cry(14, [(0, 2500), (0.3, 3100), (1, 2000)], 0.3, 0.9)], "death": [cry(21, [(0, 3000), (0.3, 2500), (1, 700)], 1.4, 0.8)],
            "roar": [mix((cry(31, [(0, 1500), (0.15, 2400), (0.6, 2100), (1, 900)], 1.7, 1), 1), (beast(1.7, [(0, 150), (0.2, 260), (1, 110)], jaws(0.8), [(0, 0), (0.1, 1), (1, 0)], 33, 0.8), 0.7))]}


# Animales: dos voces y un quejido (la muerte es el quejido, más grave)
def animal(ambient, hurt):
    return {"ambient": ambient, "hurt": [hurt]}


def grunter():
    snort = lambda seed, top, long: mix((beast(long, [(0, top * 0.85), (0.3, top), (1, top * 0.75)], jaws(0.85), [(0, 0), (0.1, 1), (1, 0)], seed, 0.85, 29, 0.6), 1), (env(noisy(long, 500, 2400, seed, 0.3), (0, 0), (0.15, 1), (1, 0)), 0.35))
    return animal([place(0.9, [(0, snort(1, 96, 0.3), 1), (0.4, snort(3, 84, 0.42), 0.9)]), snort(5, 74, 0.9)], snort(11, 190, 0.35))


def bleater():
    call = lambda seed, top, long: beast(long, [(i / 40, top * (1 + 0.07 * (-1) ** i) * (1 - 0.1 * i / 40)) for i in range(41)], jaws(1.15), [(0, 0), (0.1, 1), (0.7, 0.8), (1, 0)], seed, 0.25, 20, 0.15, 1.8, tilt=0)
    return animal([call(1, 300, 0.8), call(4, 262, 1.0)], call(11, 400, 0.4))


def barker():
    bark = lambda seed, top: beast(0.24, [(0, top * 0.8), (0.3, top * 1.15), (1, top * 0.7)], jaws(0.95), [(0, 0), (0.1, 1), (0.4, 0.8), (1, 0)], seed, 0.6, 40, 0.35, 3)
    return animal([place(1.0, [(0.3 * i, bark(1 + i, 270), 1 - 0.1 * i) for i in range(3)]), bark(5, 240)], bark(11, 360))


def cawer():
    caw = lambda seed, top, long: beast(long, [(0, top * 0.9), (0.3, top), (1, top * 0.8)], [(1150, 260, 1), (1850, 320, 0.9), (3100, 700, 0.5)], [(0, 0), (0.08, 1), (0.7, 0.8), (1, 0)], seed, 0.75, 85, 0.5, 3, tilt=-0.1)
    return animal([place(1.1, [(0, caw(1, 430, 0.3), 1), (0.42, caw(3, 410, 0.34), 0.9)]), caw(5, 460, 0.4)], caw(11, 620, 0.22))


def owl():
    hoot = lambda hz, long: env(sine([(0, hz * 0.94), (0.2, hz), (1, hz * 0.95)], size(long)) + 0.12 * sine(hz * 2, size(long)) + 0.05 * noisy(long, 300, 900, 3), (0, 0), (0.2, 1), (0.7, 0.9), (1, 0))
    return animal([reverb(place(1.9, [(0, hoot(372, 0.28), 0.7), (0.42, hoot(372, 0.16), 0.6), (0.68, hoot(360, 0.75), 1)]), 0.9, 0.22, 2500), reverb(hoot(350, 0.9), 0.9, 0.22, 2500)],
                  screech()["hurt"][0])


def squeaker():
    peep = lambda low, top, long: env(sine([(0, low), (0.4, top), (1, low * 0.9)], size(long)) + 0.3 * sine([(0, low * 2), (0.4, top * 2), (1, low * 1.8)], size(long)), (0, 0), (0.15, 1), (0.6, 0.8), (1, 0))
    return animal([place(0.7, [(0.11 * i, peep(1500 + 90 * i, 2300 - 60 * i, 0.075), 0.7 + 0.1 * (i % 3)) for i in range(5)]), place(0.5, [(0, peep(1300, 1900, 0.12), 1), (0.2, peep(1500, 2100, 0.1), 0.8)])], peep(1900, 3000, 0.2))


VOICES = {"dragon": (dragon, "un dragón"), "leviathan": (leviathan, "un leviatán"), "serpent": (serpent, "una serpiente"), "brute": (brute, "un bruto"), "spirit": (spirit, "un espíritu"),
          "stalker": (stalker, "una bestia"), "crawler": (crawler, "un reptador"), "worm": (worm, "un gusano"), "golem": (golem, "un gólem"), "crystal": (crystal, "un cristal vivo"),
          "lich": (lich, "un liche"), "sculk": (sculk, "el sculk"), "devourer": (devourer, "el Devorador"), "imp": (imp, "un diablillo"), "screech": (screech, "un ave de presa"),
          "grunter": (grunter, "un animal"), "bleater": (bleater, "un animal"), "barker": (barker, "un animal"), "cawer": (cawer, "un pájaro"), "owl": (owl, "un búho"), "squeaker": (squeaker, "un animalillo")}
VERBS = {"ambient": "Ronda {}", "hurt": "Se queja {}", "death": "Muere {}", "roar": "Ruge {}"}


# ── Hechizos, golpes y avisos ────────────────────────────────────────────────────────────────────────────────────────
def crackle(long, count, seed, low=900, high=5000, fade=0.6):
    return scatter(long, count, lambda r, i: env(noisy(r.uniform(0.004, 0.02), low, high, i, 0), (0, 1), (1, 0)), seed, fade=fade)


def whoosh(long, path, seed, width=0.55, tilt=0.3, peak=0.35):
    return env(sweep(noise(size(long), seed, tilt), path, width), (0, 0), (peak, 1), (1, 0))


def thump(top, low, long):
    """Golpe grave; saturado para que también se note en altavoces pequeños."""
    return env(np.tanh(3 * sine([(0, top), (0.2, low * 1.3), (1, low)], size(long))), (0, 0), (0.02, 1), (1, 0))


def cast_fire():
    return mix((whoosh(0.9, [(0, 220), (0.25, 1500), (1, 300)], 1, 0.9), 1), (crackle(0.9, 60, 2), 0.35), (thump(160, 48, 0.4), 0.7))


def cast_ice():
    rise = place(1.2, [(i * 0.05, struck(GLASS, hz, 0.8, i, 0.1), 0.6 + 0.05 * i) for i, hz in enumerate((784, 932, 1174, 1397, 1864, 2349))])
    return reverb(mix((rise, 1), (whoosh(0.6, [(0, 3000), (0.5, 8000), (1, 5000)], 3, 0.6, 0), 0.5)), 0.9, 0.22, 9000)


def cast_lightning():
    strokes = place(0.9, [(at, env(noisy(0.07, 700, 12000, i, 0), (0, 1), (0.3, 0.5), (1, 0)), v) for i, (at, v) in enumerate(((0, 1), (0.05, 0.6), (0.11, 0.9), (0.2, 0.5), (0.27, 0.4)))])
    n = size(0.5)
    zap = env(np.sign(sine([(0, 180), (0.3, 95), (1, 60)], n)) * noisy(0.5, 1500, 7000, 9, 0), (0, 1), (0.4, 0.5), (1, 0))
    return reverb(mix((strokes, 1), (zap, 0.5), (env(noisy(1.1, 35, 180, 5, 0.5), (0, 0), (0.06, 1), (1, 0)), 0.6)), 0.8, 0.15, 5000)


def cast_life():
    return reverb(mix((place(1.3, [(i * 0.075, pluck(hz, 0.9), 0.75 + 0.06 * i) for i, hz in enumerate((392, 494, 587, 740, 880))]), 1), (env(sine(784, size(1.2)) + sine(1175, size(1.2)), (0, 0), (0.4, 1), (1, 0)), 0.15)), 1.2, 0.28, 7000)


def cast_shadow():
    return reverb(mix((whoosh(1.1, [(0, 900), (0.6, 240), (1, 130)], 1, 0.5, 0.5, 0.65), 1), (env(choir(1.1, (98, 103.8, 146.8), 3), (0, 0), (0.6, 1), (1, 0)), 0.6), (whisper(5, 1.1), 0.5)), 1.3, 0.32, 2800)


def cast_earth():
    return mix((struck(STONE, 120, 0.5, 1, 1), 1), (env(noisy(0.9, 30, 130, 2, 0), (0, 1), (0.3, 0.7), (1, 0)), 0.9), (debris(3, 0.9, 26), 0.7), (env(grind(4, 0.6), (0, 1), (1, 0)), 0.5))


def breath(kind):
    n, body = size(1.5), [(0, 0), (0.1, 1), (0.75, 0.9), (1, 0)]
    if kind == "fire":
        flame = noise(n, 1, 0.8) * (0.55 + 0.45 * wander(n, 18, 2))
        return mix((env(mouth(flame, [(180, 120, 1), (520, 300, 0.9), (1500, 900, 0.5), (4000, 2500, 0.25)], [(0, 0.6), (0.3, 1.3), (1, 0.7)]), *body), 1), (crackle(1.5, 80, 3, fade=0.2), 0.3))
    if kind == "ice":
        return mix((env(mouth(noise(n, 1), [(1900, 700, 0.6), (4200, 1200, 1), (7600, 2500, 0.8)], [(0, 0.8), (0.4, 1.15), (1, 0.8)]), *body), 1), (scatter(1.5, 34, lambda r, i: struck(GLASS, r.uniform(1800, 5000), 0.2, i, 0.2), 4), 0.5))
    hum = np.sign(sine(97, n)) * (0.6 + 0.4 * wander(n, 40, 5))
    return mix((env(band(hum, 300, 6000) + band(noise(n, 6) * (wander(n, 55, 7) > 0.2), 1200, 9000), *body), 1), (crackle(1.5, 90, 8, 1500, 9000, 0.1), 0.6))


def shockwave():
    return mix((thump(150, 42, 0.9), 0.6), (env(noisy(0.6, 90, 1400, 1, 0.5), (0, 1), (0.2, 0.5), (1, 0)), 1), (debris(2, 1.4, 44, 180, 1400), 0.7), (whoosh(1.0, [(0, 600), (1, 110)], 4, 0.8, 0.6, 0.1), 0.5))


def slash(seed=1, top=4200, long=0.38):
    return mix((whoosh(long, [(0, 700), (0.4, top), (1, 1100)], seed, 0.45, 0, 0.4), 1), (place(long, [(long * 0.35, struck(METAL, 2400, 0.25, seed, 0.1), 1)]), 0.13))


def beam():
    n = size(1.3)
    tone = env(saw(glide([(0, 420), (0.15, 130), (1, 52)], n, True)), (0, 1), (0.3, 0.6), (1, 0))
    return reverb(mix((band(tone, 60, 2600), 1), (thump(230, 48, 0.9), 0.6), (whoosh(1.1, [(0, 5000), (0.3, 900), (1, 200)], 2, 0.6, 0, 0.05), 0.6)), 1.3, 0.25, 3000)


def blink():
    n = size(0.5)
    fall = sine([(0, 1800), (0.5, 420), (1, 900)], n) * np.sin(TAU * 31 * np.arange(n) / SR)
    return reverb(mix((env(fall, (0, 0), (0.1, 1), (1, 0)), 0.7), (whoosh(0.5, [(0, 300), (0.55, 3200), (0.6, 500), (1, 250)], 2, 0.5, 0.2, 0.55), 1), (place(0.6, [(0.27, thump(150, 50, 0.3), 1)]), 0.7)), 0.9, 0.3, 3500)


def summon():
    return reverb(mix((env(choir(1.9, (73.4, 110, 116.5, 174.6), 1), (0, 0), (0.7, 1), (1, 0)), 1), (place(2.2, [(1.15, struck(BELL, 110, 1.0, 2, 0.5), 1)]), 0.8), (whoosh(1.3, [(0, 150), (1, 1400)], 4, 0.6, 0.5, 0.9), 0.4)), 1.8, 0.32, 3000)


def charge():
    n = size(1.5)
    rise = saw(glide([(0, 55), (1, 220)], n, True)) + saw(glide([(0, 55.6), (1, 233)], n, True))
    return mix((env(shape(rise, lambda f, t: 1 / (1 + (f / (200 + 2600 * t ** 2)) ** 4)), (0, 0), (0.9, 1), (1, 0)), 1), (whoosh(1.5, [(0, 200), (1, 4200)], 2, 0.5, 0.2, 0.92), 0.6), (place(1.5, [(0.9 * (1 - 0.72 ** i) / 0.62, throb(60, 0.3), 0.4 + 0.08 * i) for i in range(7)]), 0.5))


def boss_appear():
    low = sum(horn(hz, 3.0, i) for i, hz in enumerate((73.4, 110, 146.8, 155.6)))
    return reverb(mix((low, 1), (thump(110, 41, 1.1), 0.45), (struck(BELL, 73.4, 3.0, 5, 0.5), 0.5), (env(choir(3.0, (146.8, 155.6, 220), 7), (0, 0), (0.5, 1), (1, 0)), 0.45)), 2.2, 0.28, 3200)


def war_horn():
    return reverb(place(2.7, [(0, horn(146.8, 0.9, 1), 0.85), (0.72, horn(220, 1.9, 4), 1), (0.72, horn(146.8, 1.9, 7), 0.6)]), 1.8, 0.27, 3000)


def boss_defeated():
    chord = lambda at, notes, long: [(at, horn(hz, long, i, 2300), 0.9 - 0.12 * i) for i, hz in enumerate(notes)]
    bells = [(1.15 + i * 0.1, struck(BELL, hz, 1.6, i, 0.1), 0.3) for i, hz in enumerate((587, 740, 880, 1175))]
    return reverb(place(3.6, chord(0, (146.8, 220, 293.7), 0.5) + chord(0.42, (196, 246.9, 392), 0.5) + chord(0.84, (220, 329.6, 440), 0.45) + chord(1.15, (146.8, 220, 293.7, 370, 440), 2.3) + bells + [(1.15, thump(100, 48, 0.9), 0.8)]), 1.8, 0.24, 5000)


def melody(notes, step, long=1.0, kind=None):
    return place(len(notes) * step + long + 0.1, [(i * step, struck(BELL, hz, long, i, 0.04, 0.003) if kind else pluck(hz, long), 0.8 + 0.05 * i) for i, hz in enumerate(notes)])


def quest_complete():
    return reverb(mix((melody((440, 554.4, 659.3, 880), 0.13, 1.1), 1), (melody((880, 1108.7, 1318.5, 1760), 0.13, 0.8, BELL), 0.3)), 1.2, 0.25, 7000)


def level_up():
    return reverb(mix((melody((293.7, 370, 440, 587.3, 740, 880, 1174.7), 0.07, 1.0), 1), (env(horn(146.8, 1.2) + horn(220, 1.2, 3), (0, 0.5), (1, 1)), 0.35)), 1.1, 0.22, 7000)


def skill_learn():
    return reverb(mix((melody((659.3, 987.8, 1318.5), 0.06, 0.9, BELL), 1), (whoosh(0.8, [(0, 900), (1, 6000)], 2, 0.5, 0, 0.5), 0.3)), 1.2, 0.3, 8000)


def upgrade_success():
    hit = lambda seed: mix((struck(METAL, 940, 0.7, seed, 0.8), 1), (struck(METAL, 310, 0.25, seed + 1, 0.5), 0.6))
    return reverb(place(1.9, [(0, hit(1), 0.7), (0.24, hit(3), 0.85), (0.5, hit(5), 1), (0.56, melody((880, 1318.5, 1760), 0.05, 0.9, BELL), 0.45)]), 0.9, 0.18, 7000)


def upgrade_fail():
    return mix((struck(METAL, 205, 0.45, 1, 1), 1), (place(0.9, [(0.13, struck(METAL, 161, 0.5, 3, 0.8), 1)]), 0.9), (crystal_break(5), 0.45), (thump(110, 45, 0.4), 0.5))


def crystal_break(seed):
    return scatter(0.8, 18, lambda r, i: struck(METAL, r.uniform(900, 3000), r.uniform(0.05, 0.2), i, 0.5), seed, lambda u: 0.15 + 0.6 * u ** 2, 0.6)


def portal():
    n = size(3.2)
    swirl = sum(sine([(0, hz), (0.5, hz * 1.5), (1, hz * 0.9)], n, i) * (0.5 + 0.5 * np.sin(TAU * (0.8 + 0.37 * i) * np.arange(n) / SR + i)) for i, hz in enumerate((92, 138, 185, 277, 370)))
    return reverb(mix((env(swirl, (0, 0), (0.3, 1), (0.7, 0.8), (1, 0)), 1), (whoosh(3.2, [(0, 300), (0.5, 1100), (1, 260)], 3, 0.4, 0.3, 0.5), 0.6)), 1.6, 0.35, 3500)


def waystone():
    return reverb(mix((struck(BELL, 220, 2.2, 1, 0.15), 1), (struck(BELL, 330, 2.0, 2, 0.05), 0.5), (env(sine(440, size(1.8)) + sine(442.2, size(1.8)), (0, 0), (0.3, 1), (1, 0)), 0.25)), 1.8, 0.32, 6000)


def swallow():
    """Mordisco enorme: crujido y cierre de mandíbula."""
    return mix((bones(1, 0.35, 12, 300, 1200), 0.8), (struck(STONE, 130, 0.4, 2, 1), 1), (thump(170, 50, 0.4), 0.5), (whoosh(0.3, [(0, 400), (1, 1800)], 3, 0.6, 0.3, 0.8), 0.5))


def splash():
    drops = scatter(1.5, 70, lambda r, i: env(sine([(0, r.uniform(500, 1500)), (1, r.uniform(1500, 3200))], size(0.03)), (0, 0), (0.2, 1), (1, 0)), 3, lambda u: 0.1 + 0.85 * u, 0.7)
    return mix((env(noisy(1.5, 120, 2600, 1, 0.9), (0, 0), (0.04, 1), (0.3, 0.45), (1, 0)), 1), (env(noisy(1.1, 2500, 9000, 2, 0), (0, 0), (0.1, 1), (1, 0)), 0.35), (drops, 0.25), (thump(110, 45, 0.5), 0.4))


EFFECTS = {"cast_fire": (cast_fire, -16, "Hechizo de fuego"), "cast_ice": (cast_ice, -17, "Hechizo de hielo"), "cast_lightning": (cast_lightning, -14, "Hechizo de rayo"), "cast_life": (cast_life, -18, "Hechizo de vida"),
           "cast_shadow": (cast_shadow, -17, "Hechizo de sombra"), "cast_earth": (cast_earth, -15, "Hechizo de tierra"), "breath_fire": (lambda: breath("fire"), -14, "Aliento de fuego"),
           "breath_ice": (lambda: breath("ice"), -17, "Aliento de hielo"), "breath_lightning": (lambda: breath("lightning"), -17, "Aliento de rayo"), "shockwave": (shockwave, -12, "Golpe que sacude el suelo"),
           "slash": (slash, -18, "Tajo"), "beam": (beam, -14, "Descarga sónica"), "blink": (blink, -18, "Salto por el vacío"), "summon": (summon, -16, "Invocación"), "charge": (charge, -16, "Un ataque se prepara"),
           "boss_appear": (boss_appear, -13, "Aparece un jefe"), "boss_defeated": (boss_defeated, -14, "Jefe vencido"), "war_horn": (war_horn, -14, "Cuerno de guerra"), "quest_complete": (quest_complete, -18, "Misión cumplida"),
           "level_up": (level_up, -18, "Subida de nivel"), "skill_learn": (skill_learn, -20, "Habilidad aprendida"), "upgrade_success": (upgrade_success, -17, "Mejora conseguida"), "upgrade_fail": (upgrade_fail, -16, "Mejora fallida"),
           "portal": (portal, -20, "Zumba un portal"), "waystone": (waystone, -18, "Resuena una piedra de viaje"), "bite": (swallow, -13, "Mordisco gigante"), "splash": (splash, -13, "Gran salpicadura"),
           "heartbeat": (lambda: throb(66, 0.6), -15, "Late un corazón")}


# ── Ambiente: bucles de 24 s que empalman solos y sonidos sueltos lejanos ────────────────────────────────────────────
LOOP = 24.0


def wind(seed, low, high, gusts=5, tilt=0.6):
    """Viento en bucle: seis bandas que suben y bajan por turnos."""
    n, edges = size(LOOP), np.geomspace(low, high, 7)
    return sum(band(noise(n, seed + i, tilt, True), a, b, 2, True) * (0.15 + cycle(n, gusts + i, seed * 31 + i) ** 2) / (i + 1.5) ** 0.3 for i, (a, b) in enumerate(zip(edges, edges[1:])))


def drone(seed, notes):
    """Zumbido en bucle: cada nota respira a su ritmo; las frecuencias dan vueltas exactas en el bucle."""
    n = size(LOOP)
    t = np.arange(n) / SR
    return sum(np.sin(TAU * round(hz * LOOP) / LOOP * t + i) * (0.1 + cycle(n, 3 + i % 4, seed + i)) / (1 + i * 0.18) for i, hz in enumerate(notes))


def rumble(seed, low=28, high=75, swells=4):
    n = size(LOOP)
    return band(noise(n, seed, 0, True), low, high, 2, True) * cycle(n, swells, seed + 1) ** 2


def sparse(seed, count, grain, room=0.0, bright=5000):
    out = scatter(LOOP, count, grain, seed, loop=True)
    return reverb(out, 3.0, room, bright, loop=True) if room else out


def loop_dragon(s):
    return mix((wind(s, 70, 900), 1), (rumble(s + 50), 0.9), (sparse(s + 60, 150, lambda r, i: env(noisy(r.uniform(0.003, 0.014), 1200, 6000, i, 0), (0, 1), (1, 0))), 0.16),
               (sparse(s + 70, 14, lambda r, i: env(sine([(0, r.uniform(60, 110)), (1, r.uniform(150, 260))], size(0.18)), (0, 0), (0.3, 1), (1, 0)), 0.3, 1200), 0.28))


def loop_void(s):
    return mix((drone(s, (36.7, 55, 73.4, 77.8, 110, 116.5, 164.8, 233.1)), 1), (wind(s + 40, 380, 950, 6), 0.3), (sparse(s + 50, 16, lambda r, i: env(sine(r.choice((1318.5, 1396.9, 1975.5, 2637)), size(1.4)), (0, 0), (0.3, 1), (1, 0)), 0.75, 7000), 0.16))


def loop_sculk(s):
    beats = place(LOOP, [(i * 4.0, throb(41, 0.6), 1) for i in range(6)], True)
    return mix((rumble(s, 32, 160, 6), 0.8), (beats, 0.7), (drone(s + 9, (41.2, 61.7, 65.4, 87.3)), 0.5), (sparse(s + 50, 46, lambda r, i: modal_click(r.uniform(700, 2200), i), 0.4, 2600), 0.3),
               (sparse(s + 60, 6, lambda r, i: env(sine([(0, r.uniform(420, 560)), (1, r.uniform(250, 330))], size(0.7)), (0, 0), (0.1, 1), (1, 0)), 0.85, 1800), 0.4))


def loop_sky(s):
    chimes = lambda r, i: struck(GLASS, r.choice((587.3, 659.3, 784, 880, 987.8, 1174.7)), 1.6, i, 0.02, 0.006)
    return mix((wind(s, 260, 3800, 6, 0.9), 1), (wind(s + 40, 60, 240, 4), 0.5), (sparse(s + 50, 9, chimes, 0.6, 7000), 0.22), (drone(s + 60, (146.8, 220, 293.7, 440)), 0.12))


def loop_sea(s):
    bubble = lambda r, i: env(sine([(0, r.uniform(260, 700)), (1, r.uniform(700, 1700))], size(r.uniform(0.04, 0.12))), (0, 0), (0.2, 1), (1, 0))
    songs = place(LOOP, [(3.0, whale([(0, 150), (0.5, 235), (1, 120)], 3.2, s), 1), (15.5, whale([(0, 260), (0.6, 170), (1, 205)], 2.8, s + 1), 0.7)], True)
    return mix((wind(s, 45, 420, 4, 1.0), 1), (rumble(s + 30, 25, 60), 0.6), (sparse(s + 40, 60, bubble, 0.25, 2200), 0.24), (reverb(songs, 4.0, 0.85, 900, loop=True), 0.3))


def loop_dusk(s):
    n, out = size(LOOP), np.zeros(size(LOOP))
    t = np.arange(n) / SR
    for i, (hz, rate) in enumerate(((4150, 15), (4480, 17), (3890, 13), (4760, 19))):
        song = (cycle(n, 9 + 2 * i, s + i) > 0.45).astype(float)
        song = filtered(song, lambda f: 1 / (1 + (f / 6) ** 2), True)
        out += np.sin(TAU * hz * t) * np.clip(np.sin(TAU * rate * t + i), 0, 1) ** 1.5 * song * (0.4 + 0.15 * i)
    return mix((wind(s + 20, 120, 1300, 5), 1), (reverb(out, 1.0, 0.3, 7000, loop=True), 0.2), (drone(s + 60, (82.4, 123.5, 164.8)), 0.16))


AMBIENCE = {"dragon_realm": loop_dragon, "void_lands": loop_void, "sculk_abyss": loop_sculk, "sky_realm": loop_sky, "sea_abyss": loop_sea, "dusk_forest": loop_dusk}


def distant():
    """Sonidos sueltos de cada dimensión: lejos = mucho eco y pocos agudos."""
    far = lambda s, bright=1100, room=3.5: reverb(band(s, 60, bright, 1), room, 0.72, bright)
    chime = lambda *notes: far(place(2.5, [(i * 0.5, struck(BELL, hz, 2.0, i, 0.03), 1 - 0.2 * i) for i, hz in enumerate(notes)]), 3500)
    return {"dragon_realm": [far(dragon()["roar"][0]), far(dragon()["roar"][1], 800), far(shockwave(), 500)],
            "void_lands": [far(env(whisper(3, 2.6, 0.7), (0, 0), (0.5, 1), (1, 0)), 2600), far(env(choir(2.8, (110, 116.5, 155.6), 5), (0, 0), (0.5, 1), (1, 0)), 1600), far(blink(), 1800)],
            "sculk_abyss": [far(sculk()["roar"][0], 900), far(place(1.6, [(0, modal_click(900, 1), 1), (0.5, modal_click(760, 2), 0.8), (0.8, modal_click(820, 3), 0.6)]), 2400), far(grind(5, 2.2), 800)],
            "sky_realm": [chime(587.3, 880), chime(440, 659.3, 987.8), far(screech()["ambient"][0], 2800)],
            "sea_abyss": [far(leviathan()["ambient"][0], 900, 4), far(leviathan()["ambient"][1], 1200, 4), far(grind(9, 2.4, 0.7), 500)],
            "dusk_forest": [far(owl()["ambient"][0], 2200, 2), far(beast(2.2, [(0, 300), (0.25, 470), (0.7, 440), (1, 330)], jaws(1.1), [(0, 0), (0.2, 1), (0.7, 0.8), (1, 0)], 5, 0.1, 9, 0.1, 1.3), 1500), far(cawer()["ambient"][0], 2000, 2)]}


# ── Escribir ─────────────────────────────────────────────────────────────────────────────────────────────────────────
def save(path, sig, quality, rate=SR):
    """OGG Vorbis (mono, o estéreo si son dos canales); `rate` menor = más pequeño y sin los agudos que no tiene. Si sale igual que antes, no toca el archivo."""
    sig = np.atleast_2d(sig)
    if rate != SR:                                           # recortando el espectro, el bucle sigue empalmando
        n = round(sig.shape[1] * rate / SR)
        sig = np.fft.irfft(np.fft.rfft(sig)[:, :n // 2 + 1], n) * n / sig.shape[1]
    data = sig.T.astype("<f4").tobytes()
    ogg = subprocess.run(["ffmpeg", "-v", "error", "-f", "f32le", "-ar", str(rate), "-ac", str(len(sig)), "-i", "-", "-c:a", "libvorbis", "-q:a", str(quality),
                          "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-f", "ogg", "-"], input=data, capture_output=True, check=True).stdout
    path = os.path.join(A, "sounds", path + ".ogg")
    if os.path.exists(path) and open(path, "rb").read() == ogg:
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(ogg)


def make(name):
    """Crea los archivos de un nombre y devuelve sus entradas de sounds.json."""
    kind, _, key = name.partition("/")
    if kind == "voice":
        entries = {}
        for part, takes in VOICES[key][0]().items():
            for i, sig in enumerate(takes):
                save(f"voice/{key}/{part}_{i}", finish(sig, {"roar": ROAR, "ambient": SAY}.get(part, PAIN)), 0, 32000)
            entries[part] = [f"voice/{key}/{part}_{i}" for i in range(len(takes))]
        return name, entries
    if kind == "effect":
        save(f"effect/{key}", finish(EFFECTS[key][0](), EFFECTS[key][1], 0.08), 2)
    elif kind == "loop":
        sides = np.stack([AMBIENCE[key](s) for s in (3, 700)])
        save(f"ambient/{key}", limited(np.stack([sides[0] + 0.45 * sides[1], sides[1] + 0.45 * sides[0]]), -24), 0, 24000)
    else:
        for i, sig in enumerate(distant()[key]):
            save(f"ambient/{key}_far_{i}", finish(sig, -24, 0.3), 0, 24000)
    return name, None


def names():
    return [f"voice/{v}" for v in VOICES] + [f"effect/{e}" for e in EFFECTS] + [f"{k}/{d}" for k in ("loop", "far") for d in AMBIENCE]


def generate(only):
    chosen = [n for n in names() if not only or n.split("/")[1] in only]
    with ProcessPoolExecutor(4) as pool:
        made = dict(pool.map(make, chosen))
    if only:
        return
    take = lambda path, pitch=1.0: {"name": f"mimod:{path}", **({"pitch": pitch} if pitch != 1 else {})}
    table, texts = {}, {}

    def add(event, sounds, text=None):
        table[event] = {"sounds": sounds, **({"subtitle": f"subtitles.mimod.{event}"} if text else {})}
        if text:
            texts[f"subtitles.mimod.{event}"] = text
    for voice, (_, who) in VOICES.items():
        parts = made[f"voice/{voice}"]
        for part in ("ambient", "hurt", "death", "roar"):
            if part in parts:
                files = [take(p) for p in parts[part]]
            else:                                           # lo que no tiene grabación propia es otra, más grave
                files = [take(p, 0.72) for p in parts["hurt" if part == "death" else "ambient"]]
            add(f"voice.{voice}.{part}", files, VERBS[part].format(who))
    for effect, (_, _, text) in EFFECTS.items():
        add(f"effect.{effect}", [take(f"effect/{effect}"), take(f"effect/{effect}", 0.94), take(f"effect/{effect}", 1.06)], text)
    for place_ in AMBIENCE:
        add(f"ambient.{place_}", [{"name": f"mimod:ambient/{place_}", "stream": True, "volume": 0.12}])
        add(f"ambient.{place_}.far", [{**take(f"ambient/{place_}_far_{i}"), "volume": 0.25} for i in range(3)])
    w("sounds.json", table, A)
    lang(texts)


def decoded(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, "<f4").astype(float)


def files():
    root = os.path.join(A, "sounds")
    return sorted(os.path.join(folder, f) for folder, _, found in os.walk(root) for f in found)


def sheet(path, chosen=None):
    """Espectrogramas: tiempo a la derecha, agudos arriba (40 Hz – 12 kHz en escala musical)."""
    from PIL import Image, ImageDraw
    cells = [f for f in files() if not chosen or any(c in f for c in chosen)]
    wide, high, cols = 232, 118, 8
    img = Image.new("RGB", (cols * wide, (len(cells) + cols - 1) // cols * high), (12, 12, 20))
    draw = ImageDraw.Draw(img)
    for k, file in enumerate(cells):
        sig = decoded(file)
        starts = np.linspace(0, max(1, len(sig) - 2048), wide - 8).astype(int)
        sig = np.concatenate([sig, np.zeros(4096)])
        power = np.abs(np.fft.rfft(sig[starts[:, None] + np.arange(2048)] * np.hanning(2048), axis=1))
        rows = (np.geomspace(40, 12000, high - 18) / SR * 2048).clip(1, 1023).astype(int)
        level = np.clip((20 * np.log10(power[:, rows] + 1e-6) + 20) / 62, 0, 1).T[::-1]
        rgb = np.stack([level ** 0.8, level ** 1.9, 0.35 * level ** 0.5 + 0.4 * level ** 5], -1)
        x, y = k % cols * wide + 4, k // cols * high
        img.paste(Image.fromarray((rgb.clip(0, 1) * 255).astype(np.uint8)), (x, y + 13))
        draw.text((x, y), f"{os.path.relpath(file, os.path.join(A, 'sounds'))[:-4]} {(len(sig) - 4096) / SR:.1f}s", fill=(210, 210, 225))
    img.save(path)


if __name__ == "__main__":
    if sys.argv[1:2] == ["vista"]:
        sheet(sys.argv[2], sys.argv[3:])
    elif sys.argv[1:2] == ["medir"]:
        for f in files():
            s = decoded(f)
            print(f"{os.path.relpath(f, os.path.join(A, 'sounds')):36} {len(s) / SR:5.2f}s {loudness(s):6.1f} dB  pico {np.abs(s).max():.2f}  {os.path.getsize(f) / 1024:5.1f} KB")
    else:
        generate(sys.argv[1:])

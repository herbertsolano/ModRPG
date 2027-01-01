"""Sintetizador de los sonidos del mod (solo numpy, sin muestras ajenas): osciladores, filtros, voces de criatura, campanas, granos y eco.
Lo usa gen_sounds.py. Todas las señales son vectores de numpy a SR muestras por segundo."""
import numpy as np

SR = 44100
TAU = 2 * np.pi


def rng(seed):
    return np.random.default_rng(seed)


def size(seconds):
    return int(seconds * SR)


def glide(points, n, log=False):
    """Curva que pasa por [(momento 0..1, valor)…]; `log` para frecuencias. También admite un número fijo."""
    if np.isscalar(points):
        return np.full(n, float(points))
    at, value = zip(*points)
    x = np.linspace(0, 1, n)
    return np.exp(np.interp(x, at, np.log(value))) if log else np.interp(x, at, value)


def wander(n, rate, seed):
    """Azar suave entre -1 y 1 que cambia `rate` veces por segundo."""
    knots = rng(seed).uniform(-1, 1, int(n / SR * rate) + 4)
    x = np.linspace(0, len(knots) - 2, n)
    i, t = x.astype(int), x % 1
    t = t * t * (3 - 2 * t)
    return knots[i] * (1 - t) + knots[i + 1] * t


def cycle(n, cells, seed):
    """Azar suave de 0 a 1 que acaba donde empieza, para los ambientes en bucle."""
    knots = rng(seed).uniform(0, 1, cells)
    x = np.arange(n) / n * cells
    i, t = x.astype(int) % cells, x % 1
    t = t * t * (3 - 2 * t)
    return knots[i] * (1 - t) + knots[(i + 1) % cells] * t


# ── Filtros ──────────────────────────────────────────────────────────────────────────────────────────────────────────
def filtered(sig, gain, loop=False):
    """Aplica `gain(frecuencias)`; con `loop` la señal se trata como un círculo."""
    n = len(sig) if loop else len(sig) + size(0.15)
    return np.fft.irfft(np.fft.rfft(sig, n) * gain(np.fft.rfftfreq(n, 1 / SR) + 1e-3), n)[:len(sig)]


def band(sig, low, high, order=2, loop=False):
    return filtered(sig, lambda f: 1 / np.sqrt((1 + (f / high) ** (2 * order)) * (1 + (low / f) ** (2 * order))), loop)


def noise(n, seed, tilt=0.0, loop=False):
    """Ruido blanco (`tilt` 0), rosa (1) o marrón (2), con volumen 1."""
    sig = rng(seed).standard_normal(n)
    if tilt:
        sig = filtered(sig, lambda f: np.maximum(f, 20.0) ** (-tilt / 2), loop)
    return sig / sig.std()


def shape(sig, gain, window=1024):
    """Filtro que cambia con el tiempo: `gain(frecuencias, momentos 0..1)` da una ganancia por trozo y frecuencia."""
    hop, hann = window // 4, np.hanning(window + 1)[:-1]
    n = len(sig)
    padded = np.concatenate([np.zeros(window), sig, np.zeros(window * 2)])
    starts = np.arange(0, n + window, hop)
    frames = np.fft.rfft(padded[starts[:, None] + np.arange(window)] * hann, axis=1)
    when = np.clip((starts - window / 2) / n, 0, 1)[:, None]
    frames = np.fft.irfft(frames * gain(np.fft.rfftfreq(window, 1 / SR)[None, :] + 1, when), axis=1) * hann
    out = np.zeros(len(padded))
    for start, frame in zip(starts, frames):
        out[start:start + window] += frame
    return out[window:window + n] / 1.5


def sweep(sig, center, width=0.5, window=1024):
    """Deja pasar una banda (`width` en octavas) cuyo centro se mueve: [(momento, Hz)…]."""
    at, hz = zip(*center)
    return shape(sig, lambda f, t: np.exp(-0.5 * ((np.log2(f) - np.interp(t, at, np.log2(hz))) / width) ** 2), window)


def reverb(sig, seconds=1.0, mix=0.3, bright=4000, seed=7, tail=True, loop=False):
    """Eco de sala: la señal por un ruido que se apaga. Con `tail` alarga el sonido para que quepa."""
    n = size(seconds)
    room = band(rng(seed).standard_normal(n), 120, bright, 1) * np.exp(-6.9 * np.arange(n) / n)
    room[:size(0.012)] = 0
    room /= np.sqrt((room ** 2).sum())
    total = len(sig) if loop else len(sig) + n
    wet = np.fft.irfft(np.fft.rfft(sig, total) * np.fft.rfft(room, total), total)
    dry = np.zeros(total)
    dry[:len(sig)] = sig
    out = dry * (1 - mix) + wet * mix
    return out if loop or tail else out[:len(sig)]


# ── Fuentes ──────────────────────────────────────────────────────────────────────────────────────────────────────────
def sine(freq, n, start=0.0):
    return np.sin(TAU * np.cumsum(glide(freq, n, True)) / SR + start)


def saw(freq):
    """Diente de sierra sin el zumbido digital de los agudos (polyBLEP); `freq` es una curva."""
    step = freq / SR
    x = np.cumsum(step) % 1
    out = 2 * x - 1
    low, high = x < step, x > 1 - step
    a, b = x[low] / step[low], (x[high] - 1) / step[high]
    out[low] -= 2 * a - a * a - 1
    out[high] -= b * b + 2 * b + 1
    return out


def throat(pitch, n, seed, rough=0.5, rate=26.0, jitter=0.03):
    """Cuerdas vocales: pulso irregular, con periodos dobles y un gruñido de `rate` golpes por segundo."""
    freq = glide(pitch, n, True) * (1 + jitter * wander(n, 9, seed) + jitter * 0.8 * wander(n, 70, seed + 1))
    phase = np.cumsum(freq) / SR
    double = 1 - 0.55 * rough * (np.floor(phase) % 2)
    growl = np.cumsum(rate * (1 + 0.35 * wander(n, 7, seed + 2))) / SR
    return saw(freq) * double * (1 - 0.85 * rough * (0.5 + 0.5 * np.cos(TAU * growl)) ** 2)


def mouth(sig, formants, opening=None, tilt=0.0):
    """Resonancias de la boca: [(Hz, ancho, fuerza)…]; `opening` = curva [(momento, factor)…] que las sube al abrirla."""
    opening = opening or [(0, 1), (1, 1)]
    at, factor = zip(*opening)

    def gain(f, t):
        k = np.interp(t, at, factor)
        total = sum(g / np.sqrt(1 + ((f - c * k) / (w * k / 2)) ** 2) for c, w, g in formants)
        return total * (np.maximum(f, 60) / 500) ** (-tilt)
    return shape(sig, gain)


def beast(seconds, pitch, formants, env, seed=1, rough=0.6, rate=26.0, breath=0.3, drive=2.5, opening=None, under=0.5, scream=0.0, tilt=0.15):
    """Voz de criatura: garganta + otra una octava abajo + aire, por la misma boca, y saturado. `scream` añade un chillido encima."""
    n = size(seconds)
    volume = glide(env, n)
    air = noise(n, seed + 9, 0.6) * (0.6 + 0.4 * wander(n, 22, seed + 4))
    low = [(t, v * 0.503) for t, v in pitch] if not np.isscalar(pitch) else pitch * 0.503
    source = throat(pitch, n, seed, rough, rate) + under * throat(low, n, seed + 20, rough, rate * 0.7) + breath * air
    out = mouth(source * volume, formants, opening, tilt)
    out /= np.abs(out).max() + 1e-9
    if scream:
        high = [(t, v * 7.3) for t, v in pitch]
        cry = band(throat(high, n, seed + 40, 0.9, rate * 2.3, 0.05) + 0.5 * air, 900, 4200) * volume ** 2
        out += scream * cry / (np.abs(cry).max() + 1e-9)
    return np.tanh(drive * out) / np.tanh(drive)


# ── Golpes, campanas y granos ────────────────────────────────────────────────────────────────────────────────────────
def modal(seconds, partials, seed=1, strike=0.3, soft=0.001):
    """Objeto golpeado: [(Hz, segundos que suena, fuerza)…] más el chasquido del golpe."""
    n = size(seconds)
    t, out, r = np.arange(n) / SR, np.zeros(n), rng(seed)
    for hz, decay, force in partials:
        if hz < SR * 0.45:
            out += force * np.exp(-t * 6.9 / decay) * np.sin(TAU * hz * t + r.uniform(0, 0.6))
    hit = noise(n, seed + 3) * np.exp(-t * 400)
    return (out + strike * hit) * np.minimum(1, t / soft)


BELL = [(0.5, 1.0, 0.5), (1, 0.8, 1), (1.19, 0.6, 0.6), (1.5, 0.5, 0.35), (2, 0.45, 0.6), (2.74, 0.3, 0.35), (3.76, 0.2, 0.25), (5.2, 0.12, 0.18)]
GLASS = [(1, 1, 1), (2.32, 0.7, 0.6), (4.25, 0.45, 0.45), (6.63, 0.3, 0.3), (9.38, 0.2, 0.2)]
STONE = [(1, 0.5, 1), (1.47, 0.4, 0.8), (2.09, 0.35, 0.6), (2.56, 0.3, 0.5), (3.9, 0.2, 0.35)]
METAL = [(1, 1, 1), (1.58, 0.9, 0.8), (2.24, 0.7, 0.7), (2.92, 0.6, 0.6), (4.07, 0.5, 0.5), (5.43, 0.35, 0.4), (7.1, 0.25, 0.3)]


def struck(kind, hz, seconds, seed=1, strike=0.3, soft=0.001):
    return modal(seconds, [(hz * ratio, seconds * long, force) for ratio, long, force in kind], seed, strike, soft)


def pluck(hz, seconds, bright=0.6):
    """Arpa: armónicos que se apagan antes cuanto más agudos."""
    return modal(seconds, [(hz * k, seconds / k ** 0.7, bright ** (k - 1)) for k in range(1, 9)], int(hz), 0.05, 0.004)


def horn(hz, seconds, seed=1, bright=1700):
    """Cuerno de guerra: tres sierras casi iguales; brilla más cuanto más fuerte sopla."""
    n = size(seconds)
    env = glide([(0, 0), (0.12, 0.85), (0.3, 1), (0.75, 0.85), (1, 0)], n)
    wave = sum(saw(hz * d * (1 + 0.004 * wander(n, 5, seed + i)) * glide([(0, 0.94), (0.08, 1), (1, 0.995)], n)) for i, d in enumerate((1, 1.004, 0.997)))
    at = np.linspace(0, 1, 60)
    level = np.interp(at, np.linspace(0, 1, n), env)
    return shape(wave * env, lambda f, t: 1 / (1 + (f / (250 + bright * np.interp(t, at, level) ** 2)) ** 3))


def place(seconds, items, loop=False):
    """Coloca sonidos en el tiempo: [(segundo, señal, volumen)…]. Con `loop`, lo que se sale por el final entra por el principio."""
    out = np.zeros(size(seconds))
    for at, sig, volume in items:
        index = size(at) + np.arange(len(sig))
        if loop:
            np.add.at(out, index % len(out), sig * volume)
        else:
            keep = index < len(out)
            out[index[keep]] += sig[keep] * volume
    return out


def scatter(seconds, count, grain, seed=1, when=lambda u: u, fade=0.0, loop=False):
    """Muchos granos al azar: `grain(azar, i)` crea cada uno; `when` reparte los momentos (0..1) y `fade` baja los últimos."""
    r, items = rng(seed), []
    for i in range(count):
        at = when(r.uniform())
        items.append((at * seconds, grain(r, i), r.uniform(0.3, 1) * (1 - fade * at)))
    return place(seconds, items, loop)


def mix(*parts):
    """Suma [(señal, volumen)…] de distinto largo, cada una normalizada antes."""
    out = np.zeros(max(len(s) for s, _ in parts))
    for sig, volume in parts:
        out[:len(sig)] += sig / (np.abs(sig).max() + 1e-9) * volume
    return out


def finish(sig, loud=-16.0, fade=0.04):
    """Quita silencios, suaviza las puntas y deja el volumen pedido (dBFS de la parte que suena) sin pasarse de 0."""
    if sig.ndim == 1:
        heard = np.nonzero(np.abs(sig) > np.abs(sig).max() * 0.004)[0]
        sig = sig[heard[0]:heard[-1] + 1].copy()
        sig = band(sig, 25, 17000, 1)
        edge = size(0.003)
        sig[:edge] *= np.linspace(0, 1, edge)
        edge = min(size(fade), len(sig) // 2)
        sig[-edge:] *= np.linspace(1, 0, edge) ** 2
    return limited(sig, loud)


def loudness(sig):
    """Volumen medio de los trozos que suenan (100 ms), en dBFS, sin contar lo muy grave, que apenas se oye."""
    sig = sig if sig.ndim == 1 else sig.mean(0)
    heard = filtered(sig, lambda f: 1 / np.sqrt(1 + (90 / f) ** 4) * (1 + (f / 1500) ** 2) ** 0.5 / (1 + (f / 2600) ** 2) ** 0.5)
    step = size(0.1)
    power = np.array([np.mean(heard[i:i + step] ** 2) for i in range(0, max(1, len(heard) - step // 2), step)])
    return 10 * np.log10(power[power >= power.max() * 0.03].mean() + 1e-12)


def limited(sig, loud):
    for _ in range(4):
        sig = sig * 10 ** ((loud - loudness(sig)) / 20)
        over = np.abs(sig) > 0.7
        sig = np.where(over, np.sign(sig) * (0.7 + 0.2 * np.tanh((np.abs(sig) - 0.7) / 0.2)), sig)
    return sig

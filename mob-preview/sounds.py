"""Synthesizes every sound of the infected savage from scratch into sounds/*.wav (44.1 kHz, mono, 16 bit)."""
import math, wave
from pathlib import Path
import numpy as np

SR = 44100
VOLUME = .55      # overall loudness of all files
OUT = Path(__file__).resolve().parent / 'sounds'
rng = np.random.default_rng(11)
T = lambda d: np.arange(int(d*SR))/SR
curve = lambda t, pts: np.interp(t, [p[0] for p in pts], [p[1] for p in pts])

def smooth_noise(n, hz):
    k = max(2, int(n*hz/SR)+2)
    return np.interp(np.linspace(0, k-1, n), np.arange(k), rng.uniform(-1, 1, k))

def band(x, lo, hi, soft=.35):
    """Band-pass with soft edges, in the frequency domain."""
    X = np.fft.rfft(x, len(x)*2); f = np.maximum(np.fft.rfftfreq(len(x)*2, 1/SR), 1)
    return np.fft.irfft(X/(1+(lo/f)**(2/soft))/(1+(f/hi)**(2/soft)))[:len(x)]

def formants(x, tracks):
    """Parallel resonators whose center moves over time; tracks are (frequency array, width, gain)."""
    out = np.zeros(len(x))
    for freq, bw, gain in tracks:
        r = math.exp(-math.pi*bw/SR); c = (2*r*np.cos(2*np.pi*freq/SR)).tolist(); r2 = r*r; g = (1-r)*2*gain; y1 = y2 = 0.; y = [0.]*len(x)
        for i, v in enumerate(x.tolist()):
            y0 = g*v+c[i]*y1-r2*y2; y[i] = y0; y2 = y1; y1 = y0
        out += y
    return out

def voice(d, pitch, amp, mouth, rough=.5, breath=.25, drive=2.5):
    """A growl: a rough throat pulse with a voice one octave below, breath, and a mouth that opens (0..1)."""
    t = T(d); n = len(t)
    f = curve(t, pitch)*(1+.05*rough*smooth_noise(n, 34)+.025*smooth_noise(n, 7)); ph = np.cumsum(f)/SR
    pulse = lambda p: 1-2*(p % 1)**.6
    src = .7*pulse(ph)+.55*rough*pulse(ph/2)+.3*pulse(ph*1.007)
    src *= 1-.55*rough*(.5+.5*np.sin(2*np.pi*(ph/3)+2*smooth_noise(n, 12)))
    env = curve(t, amp); src = src*env+breath*rng.normal(0, 1, n)*env*(.6+.4*smooth_noise(n, 40))
    m = curve(t, mouth); w = 1+.03*smooth_noise(n, 9)
    y = formants(src, [((300+430*m)*w, 90, 1), ((780+520*m)*w, 130, .8), ((2050+350*m)*w, 220, .35), (np.full(n, 3100.), 350, .16)])+.12*band(src, 60, 240)
    y = np.tanh(drive*y/np.abs(y).max()); mask = int(.0021*SR)       # the bone mask in front of the mouth: a short hollow echo
    y[mask:] += .42*y[:-mask].copy(); return y

def grains(d, count, lo, hi, length=.012, spread=.1, fade=1.):
    """Crumbling: many tiny noise bursts, denser at the start. No pure tones, they sound like beeps."""
    n = int(d*SR); y = np.zeros(n)
    for _ in range(count):
        at = int(min(rng.exponential(spread), d-.05)*SR); L = int(length*rng.uniform(.5, 1.6)*SR)
        g = rng.normal(0, 1, L)*np.exp(-np.arange(L)/(L*.22))*rng.uniform(.3, 1)*math.exp(-at/SR/fade); y[at:at+L] += g[:n-at]
    y = band(y, lo, hi); return y/np.abs(y).max()

def thud(d, f0, f1, decay, dirt=.5):
    t = T(d); f = f1+(f0-f1)*np.exp(-t*28); y = np.sin(2*np.pi*np.cumsum(f)/SR)*np.exp(-t/decay)
    return y+dirt*band(rng.normal(0, 1, len(t)), 90, 1300)*np.exp(-t/(decay*.45))*2

def mix(d, *layers):
    y = np.zeros(int(d*SR))
    for x, at, g in layers:
        i = int(at*SR); x = x[:len(y)-i]; k = int(.06*SR); x = x.copy(); x[-k:] *= np.linspace(1, 0, k)**2; y[i:i+len(x)] += x*g
    return y

def space(y, wet=.13):
    """A little air around the sound."""
    n = int(.32*SR); ir = rng.normal(0, 1, n)*np.exp(-T(.32)[:n]/.075); ir[:int(.006*SR)] = 0; ir = band(ir, 200, 3500); L = len(y)+n
    w = np.fft.irfft(np.fft.rfft(y, L)*np.fft.rfft(ir, L), L)[:L]; w *= np.abs(y).max()/np.abs(w).max()
    return np.concatenate([y, np.zeros(n)])+wet*w

def save(name, y, peak=.85):
    y = y-np.mean(y); y = band(y, 38, 13500, .5); k = int(.004*SR); y[:k] *= np.linspace(0, 1, k); e = int(.05*SR); y[-e:] *= np.linspace(1, 0, e)
    y *= VOLUME*peak/np.abs(y).max()
    with wave.open(str(OUT/f'{name}.wav'), 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((y*32767).astype('<i2').tobytes())
    print(f'{name:9} {len(y)/SR:.2f}s peak {np.abs(y).max():.2f} rms {np.sqrt(np.mean(y**2)):.3f}')

if __name__ == '__main__':
    OUT.mkdir(exist_ok=True)
    save('idle_1', space(voice(1., [(0, 92), (.3, 118), (.6, 84), (1, 66)], [(0, 0), (.08, .9), (.35, .7), (.5, .25), (.62, .8), (1, 0)], [(0, .1), (.25, .5), (.5, .1), (.7, .4), (1, 0)])), .6)
    save('idle_2', space(voice(.85, [(0, 78), (.5, 72), (.85, 96)], [(0, 0), (.15, .7), (.6, .75), (.85, 0)], [(0, 0), (.5, .15), (.75, .55), (.85, .3)], rough=.8, breath=.4)), .55)
    save('idle_3', space(mix(1., *[(voice(.24, [(0, 120+20*i), (.24, 82)], [(0, 0), (.03, 1), (.12, .6), (.24, 0)], [(0, .2), (.08, .7), (.24, .1)]), .3*i, 1-.18*i) for i in range(3)])), .6)
    save('hurt_1', space(voice(.5, [(0, 190), (.07, 255), (.5, 120)], [(0, 0), (.015, 1), (.2, .8), (.5, 0)], [(0, .6), (.1, 1), (.5, .2)], rough=.7, drive=3.2)))
    save('hurt_2', space(voice(.42, [(0, 225), (.05, 205), (.42, 105)], [(0, 0), (.012, 1), (.16, .7), (.42, 0)], [(0, .9), (.2, .6), (.42, .1)], rough=.9, drive=3.2)))
    t = T(.34); wh = band(rng.normal(0, 1, len(t)), 260, 1500)*np.exp(-((t-.17)/.06)**2); wh /= np.abs(wh).max()
    save('attack', space(mix(.75, (voice(.42, [(0, 105), (.12, 150), (.24, 185), (.42, 95)], [(0, 0), (.1, .45), (.22, 1), (.42, 0)], [(0, .1), (.2, .9), (.42, .3)], rough=.65, drive=3), 0, .9), (wh, .14, .75)), .08))
    save('hit', space(mix(.7, (thud(.5, 150, 44, .11, .8), 0, 1), (grains(.6, 34, 500, 5000, .016, .07, .25), .004, .55)), .1))
    save('roar', space(mix(1.75, (voice(1.6, [(0, 85), (.15, 150), (.4, 172), (1.1, 140), (1.6, 62)], [(0, 0), (.12, .8), (.3, 1), (1.1, .95), (1.6, 0)], [(0, .1), (.2, .9), (.5, 1), (1.1, .85), (1.6, .2)], rough=1, breath=.45, drive=4), 0, 1),
        (voice(1.6, [(0, 60), (.2, 100), (1.1, 92), (1.6, 45)], [(0, 0), (.2, 1), (1.1, 1), (1.6, 0)], [(0, .2), (.4, .7), (1.6, .1)], rough=1, drive=4), .02, .5)), .2), .92)
    save('death', space(voice(1.3, [(0, 215), (.1, 235), (.5, 130), (1.3, 48)], [(0, 0), (.02, 1), (.4, .8), (.8, .45), (1.3, 0)], [(0, .8), (.15, 1), (.6, .5), (1.3, 0)], rough=.9, breath=.5, drive=3), .18))
    # appended layers use their own generator, so the approved sounds stay the same
    keep = globals()['rng']; globals()['rng'] = np.random.default_rng(23)
    t = T(.26); cut = band(rng.normal(0, 1, len(t)), 700, 5200)*np.exp(-((t-.07)/.032)**2); cut /= np.abs(cut).max()
    save('slash', space(mix(.4, (cut, 0, 1), (grains(.25, 16, 900, 6000, .010, .03, .1), .07, .4)), .06), .7)
    save('bash', space(mix(.5, (thud(.35, 210, 88, .05, 1), 0, 1), (thud(.3, 330, 160, .025, 1), .012, .5), (grains(.3, 14, 400, 3500, .014, .04, .15), .01, .3)), .1), .85)
    globals()['rng'] = keep
    # steps are only for the preview: in the game a mob plays the step sound of the block it walks on
    for i in (1, 2, 3):
        save(f'grass_{i}', space(mix(.2, (grains(.17, 46, 350, 3600, .010, .032, .09), 0, 1), (thud(.12, 95+6*i, 60, .022, .6), 0, .35)), .02), .42)
        save(f'stone_{i}', space(mix(.2, (grains(.12, 9, 900, 5200, .007, .010, .05), 0, .8), (grains(.12, 6, 700, 3800, .008, .008, .05), .045+.006*i, .45), (thud(.1, 190+12*i, 105, .014, 1), 0, .7)), .05), .42)
    save('fall', space(mix(.6, (thud(.45, 110, 38, .12, 1), 0, 1), (grains(.5, 40, 300, 3000, .014, .07, .2), .01, .35)), .1), .75)
    # four more roars; each keeps the loudness of the first one
    def level(y): y = band(y-np.mean(y), 38, 13500, .5); return np.sqrt(np.mean(y[:int(1.6*SR)]**2))/np.abs(y).max()
    with wave.open(str(OUT/'roar.wav')) as w: first = np.frombuffer(w.readframes(w.getnframes()), '<i2')/32767
    # softer versions: a higher and cleaner voice, less rattle, distortion and bass, a slower start, dull highs
    SOFT = dict(soft=(.5, .45, .45, 1.22, 3600, .07), mild=(.2, .25, .15, 1.4, 2500, .13))   # rough, drive, bass layer, pitch, highs, start
    def roar(i, seed, d, *layers):
        globals()['rng'] = np.random.default_rng(seed); y = space(mix(d, *[(voice(*a, **k), at, g) for a, k, at, g in layers]), .2)
        save(f'roar_{i}', y, min(1.5, .92*level(first)/level(y)))
        for name, (rough, drive, bass, pitch, highs, start) in SOFT.items():
            globals()['rng'] = np.random.default_rng(seed); parts = []
            for (dur, f, amp, mouth), k, at, g in layers:
                x = voice(dur, [(p, v*pitch) for p, v in f], amp, mouth, **{**k, 'rough': k['rough']*rough, 'drive': k['drive']*drive, 'breath': k.get('breath', .25)*.6})
                n = int(start*SR); x[:n] *= np.linspace(0, 1, n)**1.5; x[-3*n:] *= np.cos(np.linspace(0, np.pi/2, 3*n))
                parts.append((x, at, g*(bass if at == .02 or at == .48 else 1)))
            y = band(space(mix(d, *parts), .26), 95, highs, .7)
            save(f'roar_{i}_{name}', y, min(1.5, .92*level(first)/level(y)))
    # deep and slow, from the chest
    roar(2, 41, 1.8, ([1.7, [(0, 58), (.3, 98), (.8, 112), (1.3, 88), (1.7, 44)], [(0, 0), (.22, .7), (.5, 1), (1.25, .9), (1.7, 0)], [(0, 0), (.4, .55), (.9, .8), (1.7, .05)]], dict(rough=1, breath=.35, drive=4.2), 0, 1),
         ([1.7, [(0, 44), (.4, 68), (1.7, 36)], [(0, 0), (.3, 1), (1.2, .9), (1.7, 0)], [(0, .1), (.6, .5), (1.7, 0)]], dict(rough=.8, drive=4), .02, .55))
    # a short bark, then the real roar
    roar(3, 42, 1.8, ([.42, [(0, 120), (.08, 178), (.42, 100)], [(0, 0), (.04, .85), (.2, .7), (.42, 0)], [(0, .2), (.12, .9), (.42, .2)]], dict(rough=.9, breath=.4, drive=4), 0, .8),
         ([1.25, [(0, 110), (.15, 188), (.5, 178), (.9, 135), (1.25, 70)], [(0, 0), (.08, .9), (.25, 1), (.85, .85), (1.25, 0)], [(0, .2), (.15, 1), (.8, .8), (1.25, .15)]], dict(rough=1, breath=.45, drive=4), .46, 1),
         ([1.2, [(0, 70), (.3, 96), (1.2, 48)], [(0, 0), (.15, 1), (.8, .9), (1.2, 0)], [(0, .2), (.4, .6), (1.2, .1)]], dict(rough=1, drive=4), .48, .45))
    # climbs higher and higher until the voice breaks
    roar(4, 43, 1.8, ([1.6, [(0, 78), (.4, 118), (.85, 190), (1.12, 238), (1.18, 172), (1.35, 150), (1.6, 82)], [(0, 0), (.15, .55), (.8, .9), (1.1, 1), (1.17, .6), (1.3, .7), (1.6, 0)], [(0, 0), (.5, .5), (1.05, 1), (1.6, .25)]], dict(rough=.95, breath=.55, drive=4), 0, 1),
         ([1.55, [(0, 52), (.8, 94), (1.1, 116), (1.55, 46)], [(0, 0), (.3, .8), (1.1, 1), (1.55, 0)], [(0, .1), (1, .7), (1.55, .1)]], dict(rough=1, drive=4), .02, .4))
    # a shaking threat: the throat opens and closes
    beat = [(0, 0)]+[(.12+.17*k+(.06 if q else 0), (.06 if q else 1)*(.75+.05*k if k < 5 else 1.25-.06*k)) for k in range(8) for q in (0, 1)]+[(1.6, 0)]
    roar(5, 44, 1.8, ([1.6, [(0, 132), (.2, 160), (.7, 128), (1.2, 112), (1.6, 58)], beat, [(0, .3), (.25, .95), (.7, .5), (1, .85), (1.6, .1)]], dict(rough=1, breath=.6, drive=3.6), 0, 1),
         ([1.6, [(0, 66), (.3, 80), (1.6, 40)], beat, [(0, .2), (.7, .5), (1.6, .1)]], dict(rough=1, drive=4), .02, .5))

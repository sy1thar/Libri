"""Makes the voices of the savages out of ready recordings: voices.py <folder of zombies> <folder of goblins> <folder of Freedoom>.

Zombies and goblins: CC0 packs from opengameart.org (zombies-sound-pack, goblins-sound-pack).
Freedoom: sounds/ds*.wav from github.com/freedoom/freedoom, see META-INF/licenses/freedoom.txt.
Needs numpy and soundfile.
"""
import sys
from pathlib import Path
import numpy as np
import soundfile as sf

OUT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/libri/sounds/savage'
LOUDNESS = {'idle': .11, 'hurt': .18, 'death': .18, 'roar': .18, 'attack': .18}
zombie, goblin = (lambda *n: [f'zombie-{i}' for i in n]), (lambda *n: [f'goblin-{i}' for i in n])
# A clip is a name, or a name with how many seconds to keep and how fast to play it.
VOICES = {
    'club': dict(idle=zombie(18, 19, 20, 21), hurt=zombie(5, 6, 11, 24), death=zombie(17), roar=zombie(16), attack=zombie(3, 7, 10)),
    'small': dict(idle=goblin(4, 9, 15), hurt=goblin(1, 2, 5, 6), death=goblin(3), roar=goblin(12), attack=goblin(7, 11, 14)),
    # The knight and the baron only roar and die: the other cues are cut out of those.
    'sword': dict(idle=[('dskntsit', .9, .85)], hurt=[('dskntdth', .45, 1.05)], death=['dskntdth'], roar=['dskntsit'], attack=[('dskntsit', .5, 1.1)]),
    'shield': dict(idle=[('dsbrssit', .9, .8)], hurt=[('dsbrsdth', .45, 1.1)], death=['dsbrsdth'], roar=['dsbrssit'], attack=[('dsbrssit', .5, 1.05)]),
    # Kept for the sorcerers to come: dsvilact (idle), dsvipain (hurt), dsvildth (death), dsvilsit (roar).
}

def loudness(y, rate):
    """RMS of the loudest 0.2 seconds."""
    n = min(len(y), int(rate*.2)); s = np.cumsum(np.concatenate([[0], y*y]))
    return float(np.sqrt((s[n:]-s[:-n]).max()/n))

def convert(source, target, level, keep=None, speed=1):
    y, rate = sf.read(source, always_2d=True); y = y.mean(1); y = y-y.mean()
    on = np.where(np.abs(y) > np.abs(y).max()*.02)[0]; y = y[on[0]:on[-1]+1]
    if keep: y = y[:int(rate*keep)]
    if speed != 1: y = np.interp(np.arange(0, len(y)-1, speed), np.arange(len(y)), y)
    n = int(rate*(.12 if keep else .01)); y[:n//4] *= np.linspace(0, 1, n//4); y[-n:] *= np.linspace(1, 0, n)
    y = y*min(level/loudness(y, rate), .9/np.abs(y).max())
    target.parent.mkdir(parents=True, exist_ok=True)
    sf.write(target, y.astype('float32'), rate, format='OGG', subtype='VORBIS')
    print(target.parent.name, target.name, f'{len(y)/rate:.2f}s rms {loudness(y, rate):.3f} peak {np.abs(y).max():.2f}')

def events(weapons):
    """The content of sounds.json."""
    subtitle = lambda cue: f'subtitles.libri.savage.{cue}'
    own = {f'entity.savage_{kind}.{cue}': dict(subtitle=subtitle(cue), sounds=[f'libri:savage/{kind}/{cue}_{i}' for i in range(1, len(clips)+1)])
           for kind, voice in VOICES.items() for cue, clips in voice.items()}
    return own | {f'entity.savage.{w}': dict(subtitle=subtitle(w), sounds=[f'libri:savage/{w}']) for w in weapons}

if __name__ == '__main__':
    files = {f.stem: f for folder in sys.argv[1:] for f in Path(folder).glob('*.wav')}
    for kind, voice in VOICES.items():
        for cue, names in voice.items():
            for i, clip in enumerate(names, 1):
                name, *cut = [clip] if isinstance(clip, str) else clip
                convert(files[name], OUT/kind/f'{cue}_{i}.ogg', LOUDNESS[cue], *cut)

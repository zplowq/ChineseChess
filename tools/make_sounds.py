"""Synthesize the three original mono effects. No downloaded audio or runtime dependencies."""
from math import exp, pi, sin, tanh
from pathlib import Path
from random import Random
from struct import pack
import wave

RATE = 44100
OUT = Path(__file__).resolve().parents[1] / 'app/src/main/res/raw'
OUT.mkdir(exist_ok=True)
rng = Random(259)

def render(name, length, hits):
    buf = [0.] * round(length*RATE)
    for start, gain, tones, noise in hits:
        first = round(start*RATE)
        smooth = 0.
        for i in range(first, len(buf)):
            t = (i-first) / RATE
            smooth = .58*smooth + .42*rng.uniform(-1., 1.)
            sound = noise*smooth*exp(-t/.003)
            for freq, level, decay in tones:
                sound += level*sin(2*pi*freq*t)*exp(-t/decay)
            buf[i] += gain * (1-exp(-t/.00045)) * sound
    buf = [tanh(x) * min(1., (len(buf)-i)/(.018*RATE)) for i,x in enumerate(buf)]
    norm = 26500 / max(map(abs,buf))
    with wave.open(str(OUT/(name+'.wav')), 'wb') as w:
        w.setparams((1,2,RATE,0,'NONE',''))
        w.writeframes(b''.join(pack('<h', round(x*norm)) for x in buf))

# A hardwood disc and the lower resonance of the board.
wood = [(285,.49,.036),(544,.65,.026),(864,.48,.021),(1422,.33,.014),(2550,.24,.007)]
click = [(492,.37,.029),(933,.68,.027),(1647,.55,.016),(2840,.38,.014)]
render('place', .235, [(0,1,wood,1.45),(.016,.18,click,.45)])
render('capture', .325, [(0,.86,click,1.22),(.079,1.16,wood,1.58),(.094,.3,click,.8)])

# Brief two-note bell for check, tuned to D5 and A5.
def bell(f):
    return [(f,.69,.165),(f*2.005,.36,.092),(f*2.74,.18,.068),(f*4.1,.06,.037)]
render('check_chime', .84, [(0,.76,bell(587.33),.09),(.153,.84,bell(880),.1)])

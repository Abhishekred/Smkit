"""Original 120 BPM electronic backing track, no samples or external music."""
import math, wave, array, random
rate=48000
rng=random.Random(15)
samples=array.array('h')
tau=2*math.pi
notes=[55,55,65.406,49]
for i in range(rate*30):
    t=i/rate
    beat=t%0.5
    half=t%0.25
    k=.45*math.sin(tau*(48*beat+5*(1-math.exp(-32*beat))))*math.exp(-12*beat)
    hat=.06*(rng.random()*2-1)*math.exp(-55*half)
    n=notes[int(t/2)%len(notes)]
    bass=.17*(math.sin(tau*n*t)+.2*math.sin(tau*n*2*t))*math.exp(-4*beat)
    chord=.055*sum(math.sin(tau*n*m*t) for m in (4,5,6))* (.6+.4*math.sin(tau*.5*t)**2)
    lift=0.65 if t<4 else 1
    fade=min(1,t/.06,(30-t)/.6)
    v=max(-1,min(1,(k+hat+bass+chord)*lift*fade))
    samples.append(int(v*28000))
with wave.open('music.wav','wb') as f:
    f.setnchannels(1);f.setsampwidth(2);f.setframerate(rate);f.writeframes(samples.tobytes())

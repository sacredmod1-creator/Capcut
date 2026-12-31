#!/usr/bin/env python3
"""Check actual FFmpeg volume parser against the bounded native linear envelope.
Synthetic 440Hz technical test signal, not music. No app or Android claim.
"""
import subprocess,struct,math
# Native volume_expr builds nested if with fractional clip time. Explicit
# 56-key ceiling (55 segments plus head test) stays within tested parser depth.
keys=[(i/55, .25 if i%2 else 1.0) for i in range(56)]
x="(t/2.000000)"
expr=f"{keys[-1][1]:.6f}"
for (a,ga),(b,gb) in reversed(list(zip(keys,keys[1:]))):
    span=b-a
    segment=f"({ga:.6f}+({gb-ga:.6f})*clip(({x}-{a:.6f})/{span:.6f},0,1))"
    expr=f"if(lte({x},{b:.6f}),{segment},{expr})"
expr=f"if(lte({x},{keys[0][0]:.6f}),{keys[0][1]:.6f},{expr})"
args=['ffmpeg','-hide_banner','-loglevel','error','-f','lavfi','-i','sine=frequency=440:sample_rate=48000:duration=2','-af',f"volume=volume='{expr}':eval=frame",'-f','f32le','-acodec','pcm_f32le','-']
run=subprocess.run(args,check=True,capture_output=True)
samples=struct.unpack('<'+'f'*(len(run.stdout)//4),run.stdout)
assert len(samples)==96000
rms=[math.sqrt(sum(v*v for v in samples[i:i+1024])/1024) for i in range(0,len(samples)-1024,1024)]
assert max(rms)>min(rms)*1.6 and min(rms)>0
print('PASS 56-key native-shaped FFmpeg volume expression; measured audio RMS varies without dropping samples.')

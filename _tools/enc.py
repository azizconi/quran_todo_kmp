# enc.py RAW OUT [crf] : cap idle (frozen) stretches, then encode for the site
import subprocess, sys, re
raw, out = sys.argv[1], sys.argv[2]; crf = sys.argv[3] if len(sys.argv) > 3 else "27"; top = float(sys.argv[4]) if len(sys.argv) > 4 else 0
LEAD, MID, TAIL = 1.2, 1.8, 2.5
dur = float(subprocess.check_output(["ffprobe","-v","error","-show_entries","format=duration","-of","csv=p=0",raw]))
log = subprocess.run(["ffmpeg","-i",raw,"-vf",f"crop=iw:ih*{1-top:.3f}:0:ih*{top:.3f},scale=200:-2,freezedetect=n=0.002:d=0.8","-f","null","-"],capture_output=True,text=True).stderr
starts = [float(x) for x in re.findall(r"freeze_start: ([\d.]+)", log)]
ends = [float(x) for x in re.findall(r"freeze_end: ([\d.]+)", log)]
cuts = []
for i, s in enumerate(starts):
    e = ends[i] if i < len(ends) else dur
    if s < 0.05: cap = LEAD; cuts.append((0, max(0, e - cap))); continue
    cap = TAIL if i >= len(ends) else MID
    if e - s > cap: cuts.append((s + cap, e))
import os
if os.environ.get('LEADONLY'): cuts = cuts[:1] if starts and starts[0] < 0.05 else []
cuts = [(a, b) for a, b in cuts if b - a > 0.05]
sel = "+".join(f"between(t,{a:.3f},{b:.3f})" for a, b in cuts)
vf = "fps=30," + (f"select='not({sel})',setpts=N/30/TB," if sel else "") + "scale=480:-2,tpad=stop_mode=clone:stop_duration=1.5"
subprocess.run(["ffmpeg","-v","error","-y","-i",raw,"-an","-vf",vf,"-c:v","libx264","-profile:v","high","-pix_fmt","yuv420p","-crf",crf,"-preset","slow","-movflags","+faststart",out],check=True)
d2 = subprocess.check_output(["ffprobe","-v","error","-show_entries","format=duration","-of","csv=p=0",out]).decode().strip()
import os; print(f"raw {dur:.1f}s -> {d2}s, {os.path.getsize(out)//1024} KB, cuts={[(round(a,1),round(b,1)) for a,b in cuts]}")

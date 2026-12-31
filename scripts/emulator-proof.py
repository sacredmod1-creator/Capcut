#!/usr/bin/env python3
"""Capture real Android app screenshots from an isolated fresh emulator.

No image composition of app screenshots: only adb exec-out screencap -p.
Pillow creates an original synthetic import image and verifies captured pixels.
UI XML + foreground application + fixture pixels are explicit proof gates.
"""
from __future__ import annotations
import argparse
import hashlib
import json
import math
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image, ImageDraw, ImageStat
from io import BytesIO

PACKAGE = "org.emocut.motion"
ACTIVITY = PACKAGE + "/io.github.artcraftandroid.capcraft.MainActivity"
COLORS = [(235,64,105),(25,206,196),(251,190,61),(116,77,212)]
SCREEN_W, SCREEN_H, DENSITY = 1080, 2400, 420

class ProofFailure(RuntimeError): pass

def fixture(path: Path):
    # Original colorful, asymmetrical 9:16 poster. Large color fields allow
    # the editor preview to be pixel-verified, rather than accepting a black
    # frame or a screenshot of a launcher. No external images/audio.
    w,h = 360,640
    image=Image.new("RGB",(w,h),(19,34,68));d=ImageDraw.Draw(image)
    d.rectangle((0,0,w//2,h//2),fill=COLORS[0])
    d.rectangle((w//2,0,w,h//2),fill=COLORS[1])
    d.rectangle((0,h//2,w//2,h),fill=COLORS[2])
    d.rectangle((w//2,h//2,w,h),fill=COLORS[3])
    d.ellipse((92,194,268,446),fill=(245,241,225),outline=(19,34,68),width=10)
    d.polygon([(28,602),(126,423),(180,494),(268,361),(341,602)],fill=(19,34,68))
    for x in (30,70,110,150,190,230,270,310):d.rectangle((x,22,x+12,38),fill=(245,241,225))
    image.save(path,format="PNG")

def parse_bounds(value):
    m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",value or "")
    if not m:return None
    x1,y1,x2,y2=map(int,m.groups())
    if x2<=x1 or y2<=y1:return None
    if x1<0 or y1<0 or x2>SCREEN_W or y2>SCREEN_H:return None
    return x1,y1,x2,y2

def find_node(root,label,contains=False,package=PACKAGE):
    matches=[]
    target=label.strip().casefold()
    for e in root.iter("node"):
        if package and e.get("package")!=package:continue
        if e.get("enabled")=="false":continue
        bounds=parse_bounds(e.get("bounds"))
        if bounds is None:continue
        fields=[e.get("text",""),e.get("content-desc","")]
        exact=any(target in [line.strip().casefold() for line in f.splitlines()] for f in fields)
        partial=contains and any(target in f.casefold() for f in fields)
        if exact or partial:
            x1,y1,x2,y2=bounds
            matches.append((0 if exact else 1,0 if e.get("clickable")=="true" else 1,(x2-x1)*(y2-y1),bounds,e))
    return sorted(matches,key=lambda x:x[:3])[0][3:] if matches else None

def png_image(data):
    if not data.startswith(b"\x89PNG\r\n\x1a\n"):raise ProofFailure("adb did not produce a PNG")
    im=Image.open(BytesIO(data)).convert("RGB");im.load()
    if im.size!=(SCREEN_W,SCREEN_H):raise ProofFailure(f"unexpected screenshot size {im.size}")
    if max(ImageStat.Stat(im.resize((108,240))).stddev)<8:raise ProofFailure("screenshot appears blank")
    return im

def preview_counts(im):
    # Only the preview region, above PlayBar and away from bars/timeline.
    # Four large fixture color areas must all be visibly present.
    region=im.crop((int(im.width*.23),int(im.height*.13),int(im.width*.77),int(im.height*.51)))
    region=region.resize((160,220))
    counts=[]
    px=list(region.getdata())
    for color in COLORS:
        counts.append(sum(1 for p in px if all(abs(a-b)<=38 for a,b in zip(p,color))))
    return counts

def fixture_visible(im):
    return all(n>=120 for n in preview_counts(im))

class Runner:
    def __init__(self, serial, output, commit):
        self.serial=serial;self.out=output;self.commit=commit
        self.shots=output/"screenshots";self.diag=output/"diagnostics"
        self.shots.mkdir(parents=True,exist_ok=True);self.diag.mkdir(parents=True,exist_ok=True)
        self.completed=[];self.optional=[];self.failed=None
        self.log=self.diag/"ui-steps.log"

    def note(self,message):
        print(message,flush=True)
        with self.log.open("a") as f:f.write(message+"\n")

    def adb(self,*args,timeout=45,check=True,binary=False):
        result=subprocess.run(["adb","-s",self.serial,*args],stdout=subprocess.PIPE,stderr=subprocess.PIPE,
                              timeout=timeout,check=False)
        if check and result.returncode:
            raise ProofFailure(f"adb {args[:2]} failed: {result.stderr.decode(errors='replace')[:500]}")
        return result.stdout if binary else result.stdout.decode(errors="replace")

    def shell(self,*args,**kwargs):return self.adb("shell",*args,**kwargs)
    def root(self):
        self.shell("uiautomator","dump","--compressed","/sdcard/emocut-proof-window.xml",timeout=30)
        return ET.fromstring(self.adb("exec-out","cat","/sdcard/emocut-proof-window.xml",binary=True))
    def foreground(self):
        report=self.shell("dumpsys","activity","activities",timeout=15)
        resumed=[line for line in report.splitlines() if "mResumedActivity" in line or "topResumedActivity" in line]
        return any(PACKAGE+"/" in line for line in resumed)
    def wait(self,labels,seconds=60,package=PACKAGE,contains=False):
        deadline=time.monotonic()+seconds;last=None
        while time.monotonic()<deadline:
            try:
                root=self.root();last=root
            except (ET.ParseError,subprocess.TimeoutExpired,ProofFailure):
                time.sleep(1.2);continue
            if all(find_node(root,label,contains,package) for label in labels):return root
            if find_node(root,"The editor could not start",True,PACKAGE):raise ProofFailure("Native engine launch failed")
            time.sleep(1.2)
        if last is not None:(self.diag/"last-window.xml").write_bytes(ET.tostring(last,encoding="utf-8"))
        raise ProofFailure("visible UI labels not found: "+", ".join(labels))

    def tap(self, label, seconds=45, contains=False, package=PACKAGE):
        root=self.wait([label],seconds,package,contains)
        bounds,_=find_node(root,label,contains,package)
        x1,y1,x2,y2=bounds
        self.note(f"Tap verified visible node {label!r} at {bounds}")
        self.shell("input","tap",str((x1+x2)//2),str((y1+y2)//2))
        time.sleep(.7)

    def raw_screen(self):
        return self.adb("exec-out","screencap","-p",binary=True,timeout=20)

    def shot(self,name,labels,seconds=60,needs_fixture=False):
        deadline=time.monotonic()+seconds
        root=self.wait(labels,seconds)
        while True:
            if not self.foreground():raise ProofFailure(f"{name}: Studio is not the foreground activity")
            data=self.raw_screen();im=png_image(data)
            if not needs_fixture or fixture_visible(im):break
            if time.monotonic()>=deadline:
                (self.diag/f"{name}-preview-unverified.png").write_bytes(data)
                raise ProofFailure(f"{name}: editor preview fixture pixels absent: {preview_counts(im)}")
            time.sleep(1)
        # Screenshot bytes are untouched; UI trees and hashes are separate.
        (self.shots/f"{name}.png").write_bytes(data)
        (self.diag/f"{name}.xml").write_bytes(ET.tostring(root,encoding="utf-8"))
        record={"stage":name,"file":f"screenshots/{name}.png","sha256":hashlib.sha256(data).hexdigest(),
                "required_ui":labels,"fixture_color_counts":preview_counts(im) if needs_fixture else None}
        self.completed.append(record);self.note("Verified "+name)
        return root,im

    def diagnostic(self,name):
        try:(self.diag/f"{name}-NOT-PROOF.png").write_bytes(self.raw_screen())
        except Exception:pass
        try:(self.diag/f"{name}-window.xml").write_bytes(ET.tostring(self.root(),encoding="utf-8"))
        except Exception:pass

    def import_fixture(self):
        local=self.diag/"synthetic-proof-input.png";fixture(local)
        remote="/sdcard/Pictures/EmoCut-Proof/EmoCut-Proof.png"
        self.shell("mkdir","-p","/sdcard/Pictures/EmoCut-Proof")
        self.adb("push",str(local),remote)
        self.shell("am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE",
                   "-d","file://"+remote,check=False)
        deadline=time.monotonic()+45
        while time.monotonic()<deadline:
            catalog=self.shell("content","query","--uri","content://media/external/images/media",
                               "--projection","_id:_display_name",check=False)
            if "EmoCut-Proof.png" in catalog:
                (self.diag/"synthetic-media-query.txt").write_text(catalog);return
            time.sleep(2)
        # Some API images no longer index a legacy scanner broadcast. Use
        # Android's MediaStore provider directly from the emulator's adb shell.
        row=self.shell("content","insert","--uri","content://media/external/images/media",
                       "--bind","_display_name:s:EmoCut-Proof.png","--bind","mime_type:s:image/png",
                       "--bind","relative_path:s:Pictures/EmoCut-Proof/",check=False)
        uri=re.search(r"content://media/[^\s]+/images/media/\d+",row)
        if not uri:raise ProofFailure("Synthetic image was not indexed and MediaStore insertion failed")
        written=subprocess.run(["adb","-s",self.serial,"shell","-T","content","write","--uri",uri.group(0)],
                               input=local.read_bytes(),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=30)
        if written.returncode or b"Exception" in written.stderr:raise ProofFailure("MediaStore image write failed")
        catalog=self.shell("content","query","--uri","content://media/external/images/media",
                           "--projection","_id:_display_name",check=False)
        if "EmoCut-Proof" not in catalog:raise ProofFailure("Synthetic image not visible after MediaStore writing")
        (self.diag/"synthetic-media-query.txt").write_text(catalog)


    def choose_clip(self):
        # The timeline is a Canvas rather than individual accessibility clip
        # nodes. Derive coordinates from the actually observed Play button
        # and source layout constants: 40dp PlayBar, 41dp to main row, 50dp
        # main row. New project's only clip begins at centered playhead 0.
        root=self.wait(["Play","Export"],60)
        if find_node(root,"Add keyframe") or find_node(root,"Remove keyframe"):
            self.note("Main clip already selected (keyframe control visible)");return
        bounds,_=find_node(root,"Play")
        scale=DENSITY/160.0
        cx=(bounds[0]+bounds[2])/2;cy=(bounds[1]+bounds[3])/2+86*scale
        x=int(cx+30*scale);y=int(cy)
        self.note(f"Tap sole main-track clip from observed Play bounds {bounds} and timeline constants at ({x}, {y})")
        self.shell("input","tap",str(x),str(y))
        # The keyframe control only appears with a selected non-layer clip.
        self.wait(["Add keyframe"],30)

    def effect_and_preset(self):
        # UI navigation starts from the selected *clip*, not layer Effects.
        self.choose_clip()
        self.tap("Effects")
        self.tap("Video effects")
        self.shot("04-effects",["My presets","Recent","Rainbow Glitter Drift"],90)
        self.tap("Rainbow Glitter Drift")
        self.wait(["Save preset"],45)
        self.tap("Save preset")
        self.wait(["Save effect preset","Save"],30)
        root=self.root()
        editable=next((e for e in root.iter("node") if e.get("package")==PACKAGE and e.get("class","").endswith("EditText") and parse_bounds(e.get("bounds"))),None)
        preset_name="Rainbow Glitter Drift"
        if editable is not None:
            x1,y1,x2,y2=parse_bounds(editable.get("bounds"))
            self.shell("input","tap",str((x1+x2)//2),str((y1+y2)//2))
            self.shell("input","keyevent","KEYCODE_MOVE_END")
            self.shell("input","keyevent",*(["KEYCODE_DEL"]*48))
            self.shell("input","text","Proof%spreset")
            self.shell("input","keyevent","KEYCODE_BACK")
            if find_node(self.root(),"Proof preset"):
                preset_name="Proof preset"
            else:
                raise ProofFailure("Naming field did not contain the requested synthetic preset name")
        self.tap("Save")
        self.shot("05-personal-preset",[preset_name,"Apply","Rename","Delete"],45)
        self.optional.append({"stage":"personal preset","status":"saved and shown","name":preset_name})

    def run(self):
        boot=self.shell("getprop","ro.product.cpu.abi").strip()
        sdk=self.shell("getprop","ro.build.version.sdk").strip()
        if boot!="x86_64":raise ProofFailure(f"Expected x86_64 emulator, found {boot}")
        self.note(f"Android emulator ABI={boot}, API={sdk}; checkout {self.commit}")
        self.shell("am","start","-W","-n",ACTIVITY,"-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",timeout=60)
        self.shot("01-home",["New project"],180)
        self.import_fixture()
        self.tap("New project")
        self.wait(["Photos"],60)
        self.tap("Photos")
        self.shot("02-media-picker",["Photos","Select media"],60)
        self.tap("Select media")
        self.tap("Add (1)")
        # Editor proof requires genuine synthetic poster pixels, not a black
        # render. Native init can take longer under software graphics.
        self.shot("03-editor",["Export","Play"],180,needs_fixture=True)
        try:self.effect_and_preset()
        except Exception as exc:
            self.note(f"Optional effect/preset journey not fully verified: {exc}")
            self.optional.append({"stage":"effects/presets","status":"not fully verified","reason":str(exc)})
            self.diagnostic("optional-journey-failure")

    def write_report(self):
        status="required UI and fixture proved" if not self.failed else "required proof incomplete"
        data={"source_commit":self.commit,"kind":"Actual Android x86_64 emulator screenshots",
              "not_arm64_physical_device":True,"no_device_performance_claim":True,"status":status,
              "verified_screenshots":self.completed,"optional_stages":self.optional,"failure":self.failed,
              "note":"Only screenshots listed in verified_screenshots are proof; diagnostics are not result pictures. Temporary x86 APK is not distributable."}
        (self.out/"proof-report.json").write_text(json.dumps(data,indent=2)+"\n")

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--output",type=Path,required=True)
    parser.add_argument("--serial",required=True)
    parser.add_argument("--commit",required=True)
    a=parser.parse_args()
    runner=Runner(a.serial,a.output,a.commit)
    try:runner.run()
    except Exception as exc:
        runner.failed=str(exc);runner.note("REQUIRED PROOF FAILED: "+str(exc));runner.diagnostic("required-journey-failure")
    finally:runner.write_report()
    return 1 if runner.failed else 0
if __name__=="__main__":raise SystemExit(main())

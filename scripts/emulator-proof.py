#!/usr/bin/env python3
"""Capture real Android app screenshots from an isolated fresh emulator.

No image composition of app screenshots: only adb exec-out screencap -p.
Pillow creates an original synthetic import image and verifies captured pixels.
UI XML + foreground application + fixture pixels are explicit proof gates.
"""
from __future__ import annotations
import argparse
import hashlib
from fractions import Fraction
import json
import math
import re
import subprocess
import time
import wave
import struct
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image, ImageDraw, ImageStat
from io import BytesIO

PACKAGE = "org.emocut.motion"
ACTIVITY = PACKAGE + "/io.github.artcraftandroid.capcraft.MainActivity"
COLORS = [(235,64,105),(25,206,196),(251,190,61),(116,77,212)]
SCREEN_W, SCREEN_H, DENSITY = 1080, 2400, 420
FIXTURE_NAME = "EmoCut-Proof.png"
SYSTEM_PICKERS = ("com.google.android.providers.media.module", "com.android.providers.media.module",
                  "com.google.android.documentsui", "com.android.documentsui")

class ProofFailure(RuntimeError): pass

def expected_version(props):
    values={}
    for line in props.splitlines():
        m=re.fullmatch(r"\s*(capcraft\.version(?:Code)?)\s*=\s*(\S+)\s*",line)
        if m:
            if m[1] in values:raise ProofFailure("Duplicate Gradle version property")
            values[m[1]]=m[2]
    name=values.get("capcraft.version","")
    match=re.fullmatch(r"(\d+)\.(\d+)\.(\d+)(?:-[0-9A-Za-z-]+?(?:\.(\d+))?)?",name)
    if not match:raise ProofFailure("Missing or malformed capcraft.version")
    major,minor,patch=map(int,match.groups()[:3])
    pre=int(match[4] or "1") if "-" in name else 99
    if minor>=100 or patch>=100 or not 1<=pre<=(98 if "-" in name else 99):
        raise ProofFailure("Gradle version components out of range")
    base=((major*100+minor)*100+patch)*100+pre
    if values.get("capcraft.versionCode")!=str(base):raise ProofFailure("Gradle versionCode does not match version")
    return name,base*10+3

def verify_apk_version(props,badging):
    name,code=expected_version(props)
    pkg=re.search(r"^package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'",badging,re.M)
    if not pkg or pkg.groups()!=(PACKAGE,str(code),name):
        raise ProofFailure(f"APK version mismatch: expected {PACKAGE} {name} ({code})")
    return {"package":PACKAGE,"version_name":name,"version_code":code,"abi":"x86_64"}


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

def audio_fixture(path: Path):
    # Non-musical measurement signal: one second of silence at both ends and
    # one internal quiet span. No soundtrack, speech, or protected material.
    rate=16000
    samples=(0 if i<rate or 3*rate<=i<4*rate or i>=7*rate
             else int(12000*math.sin(2*math.pi*440*i/rate)) for i in range(8*rate))
    with wave.open(str(path),"wb") as f:
        f.setparams((1,2,rate,0,"NONE","not compressed"))
        f.writeframes(b"".join(struct.pack("<h",v) for v in samples))

def quiet_measurement(root):
    text="\n".join(e.get("text","")+" "+e.get("content-desc","") for e in root.iter("node")
                   if e.get("package")==PACKAGE)
    edge=re.search(r"Start [−-](\d+\.\d+)s\s+End [−-](\d+\.\d+)s",text)
    keep=re.search(r"Retained: (\d+\.\d+)s of (\d+\.\d+)s",text)
    pause=re.search(r"(\d+) internal quiet span",text)
    if not (edge and keep and pause):raise ProofFailure("Quiet trim measurement labels absent")
    start,end=map(float,edge.groups());retained,duration=map(float,keep.groups())
    count=int(pause.group(1))
    if not (.55<=start<=1.05 and .55<=end<=1.05 and 7.95<=duration<=8.05
            and abs(retained+start+end-duration)<=.04 and count>=1):
        raise ProofFailure(f"Unexpected measured cuts: {start}, {end}, retained {retained}/{duration}, pauses {count}")
    return dict(start_seconds=start,end_seconds=end,retained_seconds=retained,duration_seconds=duration,internal_pauses=count)

def navigator_measurement(root):
    text="\n".join(e.get("text","")+" "+e.get("content-desc","") for e in root.iter("node")
                   if e.get("package")==PACKAGE)
    m=re.search(r"Frame (\d+) of (\d+) • (\d+(?:/\d+|\.\d{2})) fps",text)
    clock=re.search(r"(\d{2}:\d{2}:\d{2}\.\d{3}) / (\d{2}:\d{2}:\d{2}\.\d{3})",text)
    if not (m and clock):raise ProofFailure("Navigator frame/time display missing")
    frame,total=map(int,m.groups()[:2])
    try:rate=Fraction(m[3])
    except (ValueError,ZeroDivisionError):raise ProofFailure("Invalid navigator frame rate")
    num,den=rate.numerator,rate.denominator
    hh,mm,ss=clock[1].split(":")
    seconds=int(hh)*3600+int(mm)*60+float(ss)
    if not (frame==2 and total>1 and num>0 and den>0 and abs(seconds-den/num)<.0011):
        raise ProofFailure(f"Navigator did not step by one project frame: {m.group(0)}, {clock[1]}")
    return {"frame":frame,"total_frames":total,"fps_numerator":num,"fps_denominator":den,"position":clock[1]}

def navigator_clip_measurement(root):
    text="\n".join(e.get("text","")+" "+e.get("content-desc","") for e in root.iter("node")
                   if e.get("package")==PACKAGE)
    if not re.search(r"1 matching clips",text) or not re.search(r"Main • 00:00:00\.000 → ",text):
        raise ProofFailure("Navigator did not show the known single synthetic main-track clip")
    return {"matching_clips":1,"track":"main","starts_at":"00:00:00.000"}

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

def license_measurement(root, *, notices=False):
    # Actual app nodes must not render the raw development repository URL.
    # Source access remains a clearly labelled, actionable control in the
    # secondary notices screen; original copyright text stays accessible.
    if find_node(root, "https://github.com/sacredmod1-creator/Capcut", contains=True):
        raise ProofFailure("Raw repository URL still visible in license UI")
    if notices:
        source = find_node(root, "Get corresponding source")
        if source is None:
            raise ProofFailure("Corresponding source button label is not visible")
        bounds, node = source
        # Compose can expose a TextView child within the actual clickable Row.
        # Require either that exact label node, or its direct enclosing parent,
        # to be enabled, clickable and bounded in the same app.
        parent = next((p for p in root.iter("node") if node in list(p)), None)
        action = node if node.get("clickable") == "true" else parent
        action_bounds = parse_bounds(action.get("bounds")) if action is not None else None
        if (action is None or action.get("package") != PACKAGE or action.get("enabled") == "false"
                or action.get("clickable") != "true" or action_bounds is None
                or not inside(bounds, action_bounds)):
            raise ProofFailure("Corresponding source label is not inside an actionable control")
        if not find_node(root, "Free access to the corresponding source (AGPL)."):
            raise ProofFailure("Source access explanation is missing")
        if not (find_node(root, "Software notices") and find_node(root, "Upstream copyright notices")
                and find_node(root, "Copyright (c) 2026 ArtCraft Team", contains=True)
                and find_node(root, "Concat is copyright Jareer Abdullah", contains=True)):
            raise ProofFailure("Packaged upstream copyright notices not visible")
        return {"screen": "included software notices", "source_button_visible": True, "raw_source_url_visible": False, "upstream_copyright_visible": True}
    if not (find_node(root, "EmoCut License") and find_node(root, "Included software notices")
            and find_node(root, "Licenses, credits and source access")
            and find_node(root, "EmoCut Studio license statement")):
        raise ProofFailure("EmoCut license and its source/notices entry were not visible")
    if find_node(root, "CapCraft and Concat", contains=True) or find_node(root, "ArtCraft Team", contains=True):
        raise ProofFailure("Upstream copyright text leaked into primary license screen")
    return {"screen": "EmoCut License", "raw_source_url_visible": False, "notices_entry_visible": True}


def catalogue_search_box(root):
    # Compose exposes the blank BasicTextField, not its visual placeholder.
    # Require the actual effect shelf context and one unambiguous editable node.
    if not (find_node(root,"My presets") and find_node(root,"Recent")):
        raise ProofFailure("Not the effects catalogue")
    fields=[]
    for e in root.iter("node"):
        if e.get("package")!=PACKAGE or e.get("class")!="android.widget.EditText" or e.get("enabled")=="false" or e.get("focusable")!="true":continue
        bounds=parse_bounds(e.get("bounds"))
        if bounds:fields.append(bounds)
    if len(fields)!=1:raise ProofFailure("Effects catalogue does not have one unambiguous editable search field")
    return fields[0]

def catalogue_result_label(root, label):
    """Return the exact visible card's text bounds, never the matching search field.
    Real Compose accessibility can present an editable query and a separate
    TextView of identical text, with the latter inside a clickable tile."""
    catalogue_search_box(root)  # establish the actual catalogue context
    candidates=[]
    for e in root.iter("node"):
        if (e.get("package")!=PACKAGE or e.get("class")!="android.widget.TextView"
                or e.get("text")!=label or e.get("enabled")=="false"):
            continue
        b=parse_bounds(e.get("bounds"))
        parent=next((p for p in root.iter("node") if e in list(p)),None)
        action=e if e.get("clickable")=="true" else parent
        ab=parse_bounds(action.get("bounds")) if action is not None else None
        if (b and ab and inside(b,ab) and action.get("package")==PACKAGE and
                action.get("clickable")=="true" and action.get("enabled")!="false"):
            candidates.append(b)
    if len(candidates)!=1:raise ProofFailure("No unique actionable effect result text for "+label)
    return candidates[0]

def shape_tile_bounds(root, label):
    """Find a unique visible shape by description inside its actual clickable tile."""
    candidates=set()
    for e in root.iter("node"):
        if (e.get("package")!=PACKAGE or e.get("class")=="android.widget.EditText"
                or e.get("content-desc")!=label or e.get("enabled")=="false"):
            continue
        b=parse_bounds(e.get("bounds"))
        parent=next((p for p in root.iter("node") if e in list(p)),None)
        action=e if e.get("clickable")=="true" else parent
        ab=parse_bounds(action.get("bounds")) if action is not None else None
        if (b and ab and inside(b,ab) and action.get("package")==PACKAGE and
                action.get("clickable")=="true" and action.get("enabled")!="false"):
            candidates.add(ab)
    if len(candidates)!=1:raise ProofFailure("No unique actionable native shape tile for "+label)
    return next(iter(candidates))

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

def fixture_row(query, size, *, files):
    """Parse the exact unique fixture row, not a substring or an unrelated image."""
    matches=[]
    for line in query.splitlines():
        if not line.startswith("Row: "):continue
        values=dict(re.findall(r"(?:^Row: \d+ |, )([a-zA-Z_]+)=([^,]*)",line))
        if values.get("_display_name")==FIXTURE_NAME:matches.append(values)
    if len(matches)!=1:return None
    row=matches[0]
    if not re.fullmatch(r"[1-9][0-9]*",row.get("_id","")):return None
    if (row.get("_size")!=str(size) or row.get("mime_type")!="image/png"
        or row.get("is_pending")!="0" or row.get("volume_name")!="external_primary"):return None
    if files and row.get("media_type")!="1":return None
    return int(row["_id"])

def tile_counts(im,bounds):
    region=im.crop(bounds).resize((96,96))
    px=list(region.getdata())
    return [sum(1 for p in px if all(abs(a-b)<=38 for a,b in zip(p,color))) for color in COLORS]

def fixture_tile(root,im,package):
    """Only tap a visible, bounded clickable tile whose pixels match all four fixture colors."""
    candidates=[]
    for e in root.iter("node"):
        if e.get("package")!=package or e.get("enabled")=="false" or e.get("clickable")!="true":continue
        bounds=parse_bounds(e.get("bounds"))
        if bounds is None:continue
        x1,y1,x2,y2=bounds;w,h=x2-x1,y2-y1
        if w<90 or h<90 or w>720 or h>1000:continue
        colors=tile_counts(im,bounds)
        if all(n>=100 for n in colors):candidates.append((w*h,bounds,colors,e))
    if not candidates:return None
    candidates.sort(key=lambda v:v[0])
    _,bounds,colors,node=candidates[0]
    return bounds,colors,node

def inside(inner,outer):
    x1,y1,x2,y2=inner;a,b,c,d=outer
    return x1>=a and y1>=b and x2<=c and y2<=d

class Runner:
    def __init__(self, serial, output, commit):
        self.serial=serial;self.out=output;self.commit=commit
        self.shots=output/"screenshots";self.diag=output/"diagnostics"
        self.shots.mkdir(parents=True,exist_ok=True);self.diag.mkdir(parents=True,exist_ok=True)
        self.completed=[];self.optional=[];self.failed=None;self.apk_version=None
        self.media_route=None;self.media_catalog=None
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
    def resumed_packages(self):
        report=self.shell("dumpsys","activity","activities",timeout=15)
        resumed=[line for line in report.splitlines() if "mResumedActivity" in line or "topResumedActivity" in line]
        return {m.group(1) for line in resumed for m in re.finditer(r"\b([a-zA-Z][a-zA-Z0-9_.]+)/[^\s}]+",line)}
    def foreground(self):
        return PACKAGE in self.resumed_packages()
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

    def shot(self,name,labels,seconds=60,needs_fixture=False,validate=None):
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
        measured=validate(root) if validate else None
        # Screenshot bytes are untouched; UI trees and hashes are separate.
        (self.shots/f"{name}.png").write_bytes(data)
        (self.diag/f"{name}.xml").write_bytes(ET.tostring(root,encoding="utf-8"))
        record={"stage":name,"file":f"screenshots/{name}.png","sha256":hashlib.sha256(data).hexdigest(),
                "required_ui":labels,"fixture_color_counts":preview_counts(im) if needs_fixture else None}
        if measured is not None:record["measurement"]=measured
        self.completed.append(record);self.note("Verified "+name)
        return root,im

    def diagnostic(self,name):
        try:(self.diag/f"{name}-NOT-PROOF.png").write_bytes(self.raw_screen())
        except Exception:pass
        try:(self.diag/f"{name}-window.xml").write_bytes(ET.tostring(self.root(),encoding="utf-8"))
        except Exception:pass

    def prepare_storage(self):
        # Android's boot-complete property can precede external_primary MediaProvider
        # attachment. Never let the app take its first catalog snapshot before seeding.
        deadline=time.monotonic()+60
        while time.monotonic()<deadline:
            volumes=self.shell("sm","list-volumes","all",check=False)
            unlocked=self.shell("cmd","user","is-user-unlocked","0",check=False).strip()
            if unlocked!="true":
                # Some SDK images expose the user state only through dumpsys.
                users=self.shell("dumpsys","user",check=False)
                if re.search(r"\bRUNNING_UNLOCKED\b",users):unlocked="true"
            if unlocked=="true" and re.search(r"^emulated\S*\s+mounted(?:\s|$)",volumes,re.M):break
            time.sleep(2)
        else:raise ProofFailure("User storage did not become unlocked/mounted")
        (self.diag/"storage-volume-state.txt").write_text(volumes+"\nuser unlocked="+unlocked+"\n")
        for permission in ("READ_MEDIA_IMAGES","READ_MEDIA_VIDEO","READ_MEDIA_AUDIO"):
            self.shell("pm","grant","--user","0",PACKAGE,"android.permission."+permission)
        granted=self.shell("dumpsys","package",PACKAGE,timeout=20)
        (self.diag/"media-permissions.txt").write_text(granted)
        for permission in ("READ_MEDIA_IMAGES","READ_MEDIA_VIDEO","READ_MEDIA_AUDIO"):
            if not re.search(r"^\s*android\.permission\."+permission+r": granted=true\b",granted,re.M):
                raise ProofFailure("Full fixture media permission not granted: "+permission)
        ops=self.shell("cmd","appops","get","--user","0",PACKAGE,check=False)
        (self.diag/"media-appops.txt").write_text(ops)
        self.note("User storage mounted; fixture media permissions explicitly verified")

    def media_rows(self):
        image=self.shell("content","query","--uri","content://media/external/images/media",
            "--projection","_id:_display_name:_size:mime_type:is_pending:volume_name",check=False)
        files=self.shell("content","query","--uri","content://media/external/file",
            "--projection","_id:_display_name:_size:mime_type:is_pending:volume_name:media_type:duration:bucket_id:bucket_display_name",check=False)
        (self.diag/"synthetic-media-query.txt").write_text(image)
        (self.diag/"synthetic-files-query.txt").write_text(files)
        return image,files

    def fixture_bytes(self,media_id,expected):
        for volume in ("external","external_primary"):
            try:
                body=self.adb("exec-out","content","read","--uri",f"content://media/{volume}/images/media/{media_id}",
                              binary=True,timeout=15)
            except (ProofFailure,subprocess.TimeoutExpired):continue
            if hashlib.sha256(body).digest()==hashlib.sha256(expected).digest():return True
        return False

    def import_fixture(self):
        local=self.diag/"synthetic-proof-input.png";fixture(local);expected=local.read_bytes()
        remote="/sdcard/Pictures/EmoCut-Proof/"+FIXTURE_NAME
        self.shell("mkdir","-p","/sdcard/Pictures/EmoCut-Proof")
        self.adb("push",str(local),remote)
        self.shell("am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE",
                   "-d","file://"+remote,check=False)
        # Verify the *same* Files catalog and columns that the app uses,
        # the images collection and the exact bytes through the content URI.
        # Two consecutive observations avoid accepting a transient global row.
        deadline=time.monotonic()+60;previous=None;stable=0;image_only=None
        while time.monotonic()<deadline:
            image,files=self.media_rows()
            media_id=fixture_row(image,len(expected),files=False)
            file_id=fixture_row(files,len(expected),files=True)
            if media_id and self.fixture_bytes(media_id,expected):
                current=(media_id,file_id)
                stable=stable+1 if current==previous else 1;previous=current
                if stable>=2:
                    image_only=media_id
                    if file_id==media_id:
                        self.media_catalog={"image_id":media_id,"files_id":file_id,"sha256":hashlib.sha256(expected).hexdigest()}
                        self.note("Fixture bytes and stable matching Images/Files MediaStore rows verified before app launch")
                        return
            else:stable=0;previous=None;image_only=None
            time.sleep(2)
        if image_only is not None:
            # The system picker can legitimately access Images even when a
            # provider's aggregate Files collection is temporarily unavailable.
            self.media_catalog={"image_id":image_only,"files_id":None,"sha256":hashlib.sha256(expected).hexdigest()}
            self.note("Fixture image URI verified but matching aggregate Files row absent; native UI will be tried before Library fallback")
            return
        raise ProofFailure("Synthetic fixture did not reach a stable, byte-verified Images MediaStore row before launch")

    def tap_bounds(self,bounds,label):
        x1,y1,x2,y2=bounds
        self.note(f"Tap verified visible {label} at {bounds}")
        self.shell("input","tap",str((x1+x2)//2),str((y1+y2)//2))
        time.sleep(.7)

    def native_photo(self,capture):
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            root=self.root()
            if find_node(root,"No photos") or find_node(root,"Could not load media"):
                return False
            if not find_node(root,"Photos") or not find_node(root,"Select media") or not self.foreground():
                time.sleep(1.2);continue
            data=self.raw_screen();im=png_image(data)
            tile=fixture_tile(root,im,PACKAGE)
            if tile:
                bounds,colors,_=tile
                # The app uses a ring nested in the clickable thumbnail, rather
                # than the thumbnail itself (which opens a larger preview).
                ring=None
                for e in root.iter("node"):
                    if e.get("package")!=PACKAGE or e.get("enabled")=="false":continue
                    b=parse_bounds(e.get("bounds"))
                    if b and inside(b,bounds) and "Select media" in (e.get("content-desc",""),e.get("text","")):
                        ring=b;break
                if ring:
                    if capture:
                        (self.shots/"02-media-picker.png").write_bytes(data)
                        (self.diag/"02-media-picker.xml").write_bytes(ET.tostring(root,encoding="utf-8"))
                        self.completed.append({"stage":"02-media-picker","file":"screenshots/02-media-picker.png",
                            "sha256":hashlib.sha256(data).hexdigest(),"required_ui":["Photos","Select media"],
                            "foreground_package":PACKAGE,"route":"native-grid","fixture_bounds":bounds,"fixture_color_counts":colors})
                        self.note("Verified 02-media-picker (native grid fixture thumbnail)")
                    if capture or self.media_route is None:self.media_route="native-grid"
                    self.tap_bounds(ring,"fixture selection ring")
                    self.tap("Add (1)")
                    return True
            time.sleep(1.2)
        return False

    def library_photo(self,capture):
        self.tap("Library")
        deadline=time.monotonic()+90
        while time.monotonic()<deadline:
            root=self.root()
            packages=self.resumed_packages()
            active=next((pkg for pkg in SYSTEM_PICKERS if pkg in packages),None)
            if active:
                data=self.raw_screen();im=png_image(data)
                tile=fixture_tile(root,im,active)
                if tile:
                    bounds,colors,node=tile
                    # Record actual system picker as a separate proof stage,
                    # never label it as Studio's custom gallery.
                    if capture:
                        (self.shots/"02-system-library-picker.png").write_bytes(data)
                        (self.diag/"02-system-library-picker.xml").write_bytes(ET.tostring(root,encoding="utf-8"))
                        labels=[label for label in ("Photos","Albums","Recent","Select photos") if find_node(root,label,package=active)]
                        self.completed.append({"stage":"02-system-library-picker","file":"screenshots/02-system-library-picker.png",
                            "sha256":hashlib.sha256(data).hexdigest(),"required_ui":labels,
                            "foreground_package":active,"route":"system-library","fixture_bounds":bounds,"fixture_color_counts":colors})
                        self.note("Verified 02-system-library-picker (actual Android picker fixture thumbnail)")
                    if capture or self.media_route is None:self.media_route="system-library"
                    self.tap_bounds(bounds,"system Library fixture tile")
                    finish=time.monotonic()+45
                    while time.monotonic()<finish:
                        if self.foreground():return
                        selected=self.root()
                        for label in ("Add (1)","Add","Done","Select"):
                            hit=find_node(selected,label,package=active)
                            if hit:
                                self.tap_bounds(hit[0],"system Library "+label)
                                self.wait(["Export","Play"],180)
                                return
                        time.sleep(1.2)
                    raise ProofFailure("System Library fixture selected but no verified Add/return action")
            time.sleep(1.2)
        raise ProofFailure("System Library did not expose a visible, selectable matching fixture thumbnail")

    def select_fixture(self,capture=False):
        self.tap("New project")
        self.tap("Photos")
        if self.native_photo(capture):return
        self.diagnostic("native-picker-first-attempt")
        # Reopening forces a new app catalog snapshot; do not spin on stale state.
        self.tap("Close")
        self.wait(["New project"],30)
        self.tap("New project")
        self.tap("Photos")
        if self.native_photo(capture):return
        self.diagnostic("native-picker-retry")
        self.note("Native grid still lacks the fixture; using visible Android Library button")
        self.library_photo(capture)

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

    def type_catalogue_query(self,query,expected):
        root=self.wait(["My presets","Recent"],30)
        x1,y1,x2,y2=catalogue_search_box(root)
        self.note(f"Tap actual effects search EditText at {(x1,y1,x2,y2)}")
        self.shell("input","tap",str((x1+x2)//2),str((y1+y2)//2))
        self.shell("input","text",query)
        self.shell("input","keyevent","KEYCODE_ENTER")
        self.wait([expected],45)
        # If the keyboard remains open, dismiss only the observed IME.
        self.dismiss_catalogue_ime()

    def dismiss_catalogue_ime(self):
        # Recent Android versions may expose the IME through InsetsState
        # rather than the older InputMethodManagerService boolean.
        ime=self.shell("dumpsys","input_method",check=False)
        insets=self.shell("dumpsys","window","insets",check=False)
        if (re.search(r"\b(?:mInputShown|mShowRequested|isInputViewShown)=true\b",ime) or
            re.search(r"(?:type=ime|mType=ime)[^\n]*visible=true",insets,re.I)):
            self.shell("input","keyevent","KEYCODE_BACK")

    def tap_catalogue_result(self,label):
        root=self.wait(["1 result"],45)
        self.tap_bounds(catalogue_result_label(root,label),"effect card: "+label)
        self.dismiss_catalogue_ime()

    def catalogue_search_proof(self):
        # Exercise the actual effect shelf and clear action, not only a host search fixture.
        self.type_catalogue_query("zzq9noeffectstudy","0 results")
        self.shot("10-effect-search-empty", ["0 results", "No matching looks. Try a shorter name or category."], 45)
        self.tap("Clear search")
        self.type_catalogue_query("Rainbow%sGlitter%sDrift","1 result")
        self.shot("11-effect-search-result", ["1 result", "Rainbow Glitter Drift"], 45)
        # Keep the exact result visible for the following preset test; newer
        # effect cards may legitimately push this older look down the shelf.
        self.optional.append({"stage":"catalogue search","status":"actual empty and exact result verified"})

    def effect_and_preset(self):
        # UI navigation starts from the selected *clip*, not layer Effects.
        self.choose_clip()
        self.tap("Effects")
        self.tap("Video effects")
        self.shot("04-effects",["My presets","Recent"],90)
        self.catalogue_search_proof()
        self.tap_catalogue_result("Rainbow Glitter Drift")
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

    def fresh_feature_project(self):
        self.shell("am","force-stop",PACKAGE)
        self.shell("am","start","-W","-n",ACTIVITY,timeout=60)
        self.wait(["New project"],90)
        self.select_fixture()
        self.wait(["Export","Play"],180)

    def guide_proof(self):
        self.tap("Composition guides")
        self.tap("9:16 social")
        self.tap("Done")
        self.shot("06-composition-guides",["9:16 social • Guide only","Export","Play"],90,needs_fixture=True)
        self.tap("Composition guides")
        self.tap("Hide guides")

    def quiet_trim_proof(self):
        # Index a standalone 8-second WAV on the fresh emulator via Android's
        # own media scanner. Refuse to pick any other audio.
        local=self.diag/"EmoCut-Quiet-Proof.wav";audio_fixture(local)
        remote="/sdcard/Music/EmoCut-Quiet-Proof.wav"
        self.shell("mkdir","-p","/sdcard/Music")
        self.adb("push",str(local),remote)
        self.shell("am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+remote,check=False)
        deadline=time.monotonic()+50
        while time.monotonic()<deadline:
            rows=self.shell("content","query","--uri","content://media/external/audio/media",
                            "--projection","_id:_display_name:title:duration",check=False)
            if "EmoCut-Quiet-Proof.wav" in rows:break
            time.sleep(2)
        else:raise ProofFailure("Synthetic WAV not indexed in Android audio MediaStore")
        (self.diag/"quiet-media-query.txt").write_text(rows)
        self.tap("Audio")
        self.tap("Sounds")
        self.tap("Device")
        self.tap("EmoCut-Quiet-Proof",contains=True)
        self.tap("Use")
        self.wait(["Export","Play","Volume"],90)
        self.tap("Volume")
        self.tap("Smart quiet trim")
        self.tap("Analyze audio")
        self.wait(["Measured source waveform","Trim edges"],120)
        # Require meaningful native measurements, not just the dialog heading.
        self.shot("07-smart-quiet-trim",["Smart quiet trim","Measured source waveform","Trim edges"],90,validate=quiet_measurement)

    def navigator_proof(self):
        self.fresh_feature_project()
        if find_node(self.root(),"Timeline navigator"):
            self.tap("Timeline navigator")
        else:
            self.tap("AI Studio")
            self.tap("Timeline navigator")
        self.wait(["Precise time","Find clips","+1 frame"],60)
        self.wait(["Frame 1 of"],30,contains=True)
        self.tap("+1 frame")
        self.wait(["Frame 2 of"],30,contains=True)
        self.shot("08-timeline-navigator",["Timeline navigator","Precise time","Find clips","+1 frame"],60,validate=navigator_measurement)
        self.tap("Find clips")
        self.shot("09-navigator-clip-browser",["Timeline navigator","Find clips","Select + jump"],60,validate=navigator_clip_measurement)

    def creator_export_proof(self):
        self.fresh_feature_project()
        self.tap("Export settings")
        self.wait(["Quick export", "Quick share", "Short-form HD"], 60)
        self.tap("Quick share")
        self.wait(["Selected: 720p · 30fps"], 45, contains=True)
        self.tap("Short-form HD")
        self.wait(["Selected: 1080p · 30fps"], 45, contains=True)
        self.shot("12-creator-export", ["Quick export", "Quick share", "Short-form HD", "Selected: 1080p · 30fps • Balanced quality"], 45)
        self.optional.append({"stage":"creator export profiles","status":"actual settings changed from 720p to 1080p"})

    def starter_template_proof(self):
        self.shell("am", "force-stop", PACKAGE)
        self.shell("am", "start", "-W", "-n", ACTIVITY, timeout=60)
        self.wait(["New project"], 90)
        self.tap("Templates")
        self.shot("13-quick-creates", ["Quick creates", "Photo rhythm", "Gaming highlight"], 60)
        self.tap("Use Photo rhythm template", 60)
        self.shot("14-starter-slots", ["Use Photo rhythm", "0 of 6 slots selected", "Create video"], 45)
        self.optional.append({"stage":"quick creates","status":"offline starter shelf and actual six-slot replacement dialog verified"})

    def new_effect_proof(self):
        # Use a disposable real editor project. A new native effect must be
        # searchable from the actual shelf and selectable on a clip.
        self.fresh_feature_project()
        self.choose_clip()
        self.tap("Effects")
        self.tap("Video effects")
        self.type_catalogue_query("Procedural%sGrid%sOverlay", "1 result")
        self.shot("17-new-effect-search", ["1 result", "Procedural Grid Overlay"], 45)
        self.tap_catalogue_result("Procedural Grid Overlay")
        self.wait(["Save preset", "Procedural Grid Overlay"], 45)
        self.shot("18-new-effect-applied", ["Procedural Grid Overlay", "Save preset"], 45)
        self.optional.append({"stage":"new native effect","status":"Procedural Grid Overlay found and selected on an actual imported test clip"})

    def motion_graph_proof(self):
        self.fresh_feature_project()
        self.choose_clip()
        self.tap("Add keyframe")
        self.wait(["Remove keyframe"],45)
        if find_node(self.root(),"Timeline navigator"):
            self.tap("Timeline navigator")
        else:
            self.tap("AI Studio")
            self.tap("Timeline navigator")
        root=self.wait(["Precise time","Jump to time"],60)
        fields=[e for e in root.iter("node") if e.get("package")==PACKAGE
                and e.get("class","").endswith("EditText") and parse_bounds(e.get("bounds"))]
        if len(fields)!=1:raise ProofFailure("Expected one precise time input")
        self.tap_bounds(parse_bounds(fields[0].get("bounds")),"precise time input")
        self.shell("input","keyevent","KEYCODE_MOVE_END")
        self.shell("input","keyevent",*(["KEYCODE_DEL"]*30))
        self.shell("input","text","1.000")
        ime=self.shell("dumpsys","input_method",check=False)
        if re.search(r"\bmInputShown=true\b",ime):self.shell("input","keyevent","KEYCODE_BACK")
        self.tap("Jump to time")
        self.wait(["00:00:01.000"],45,contains=True)
        self.tap("Done")
        self.wait(["Add keyframe"],60)
        self.tap("Add keyframe")
        self.wait(["Remove keyframe"],45)
        # The clip toolbar scrolls horizontally; only swipe a real visible
        # accessibility scroll container near the bottom of the editor.
        for _ in range(8):
            root=self.root()
            if find_node(root,"Graphs"):
                self.tap("Graphs")
                break
            lanes=[parse_bounds(e.get("bounds")) for e in root.iter("node") if e.get("package")==PACKAGE
                   and e.get("scrollable")=="true" and parse_bounds(e.get("bounds"))]
            lanes=[b for b in lanes if b[1]>SCREEN_H*.72 and b[2]-b[0]>SCREEN_W*.55]
            if not lanes:raise ProofFailure("Scrollable editor toolbar not found")
            x1,y1,x2,y2=max(lanes,key=lambda b:b[1])
            y=(y1+y2)//2
            self.shell("input","swipe",str(int(x1+(x2-x1)*.87)),str(y),str(int(x1+(x2-x1)*.13)),str(y),"350")
            time.sleep(.5)
        else:raise ProofFailure("Graphs tool not found after toolbar scroll")
        self.wait(["Graphs","All properties","Scale"],45)
        self.tap("Scale")
        self.wait(["Editing Scale only","Ease in-out"],45)
        self.tap("Ease in-out")
        self.shot("19-motion-graph-property",["Graphs","Editing Scale only","Ease in-out"],45)
        self.optional.append({"stage":"motion graph property","status":"two real keyframes placed, Scale selected independently, easing preset applied through editor UI"})

    def editable_shape_proof(self):
        self.fresh_feature_project()
        if find_node(self.root(),"Stickers"):
            self.tap("Stickers")
        else:
            self.tap("Text")
            self.tap("Stickers")
        root=self.wait(["Shapes","Favorites","Done"],45)
        fields=[parse_bounds(e.get("bounds")) for e in root.iter("node")
                if e.get("package")==PACKAGE and e.get("class")=="android.widget.EditText"
                and e.get("enabled")!="false" and parse_bounds(e.get("bounds"))]
        if len(fields)!=1:raise ProofFailure("Expected one sticker/shape search input")
        self.tap_bounds(fields[0],"shape search input")
        self.shell("input","text","Rounded%sRectangle")
        # Select the shape tile's own clickable content description, not the
        # identical search field. Wait for the actual grid to become visible.
        deadline=time.monotonic()+45
        while True:
            root=self.root()
            try:
                tile=shape_tile_bounds(root,"Rounded Rectangle")
                break
            except ProofFailure:
                if time.monotonic()>deadline:raise
                time.sleep(.8)
        self.tap_bounds(tile,"native Rounded Rectangle shape")
        self.dismiss_catalogue_ime()
        root=self.root()
        if not find_node(root,"Style") and find_node(root,"Done"):
            self.tap("Done")
        self.wait(["Style"],45)
        self.tap("Style")
        self.wait(["Fill","Outline"],45)
        self.shot("20-editable-shape-fill",["Fill","Outline"],45)
        self.tap("Outline")
        self.shot("21-editable-shape-outline",["Fill","Outline","Thickness"],45)
        self.optional.append({"stage":"native editable shape","status":"Rounded Rectangle added from the actual native shape shelf and Fill/Outline controls opened"})

    def mcp_local_proof(self):
        # Synthetic test project only. Never make a public tunnel, copy a
        # capability, or connect to any external AI service from the emulator.
        self.fresh_feature_project()
        self.tap("AI Studio")
        self.tap("MCP Tunnel")
        self.wait(["MCP Tunnel","Cloudflare","Pinggy"],45)
        self.tap("Pinggy")
        self.shot("25-mcp-pinggy-choice",["MCP Tunnel","Pinggy","Start Pinggy"],45)
        self.tap("Cloudflare")
        root=self.wait(["MCP Tunnel","Permission to edit","I understand and authorize this session","Start local only"],45)
        self.shot("22-mcp-consent",["MCP Tunnel","Permission to edit","Start local only"],45)
        choices=[parse_bounds(e.get("bounds")) for e in root.iter("node")
                 if e.get("package")==PACKAGE and e.get("class")=="android.widget.CheckBox"
                 and e.get("checkable")=="true" and e.get("checked")=="false" and e.get("enabled")!="false"
                 and parse_bounds(e.get("bounds"))]
        if len(choices)!=1:raise ProofFailure("Native consent checkbox was not uniquely visible")
        self.tap_bounds(choices[0],"local MCP consent")
        self.tap("Start local only")
        self.shot("23-mcp-local-running",["MCP Tunnel","Local only","Copy local-only URL","Stop"],45)
        self.tap("Stop")
        self.shot("24-mcp-stopped",["MCP Tunnel","Disconnected","No outside access"],45)
        self.tap("Close")
        self.optional.append({"stage":"MCP local connection UI","status":"Real synthetic project, provider selection shown, explicit consent, local-only server started and stopped; no public tunnel or Claude-hosted connection attempted"})

    def license_proof(self):
        # Use the real Home/Me/About route; do not inject a test-only activity
        # or substitute a host copy of the notices file.
        self.shell("am", "force-stop", PACKAGE)
        self.shell("am", "start", "-W", "-n", ACTIVITY, timeout=60)
        self.wait(["New project"], 90)
        self.tap("Me")
        self.tap("About EmoCut Studio")
        self.tap("About options")
        self.tap("EmoCut License")
        self.shot("15-emocut-license", ["EmoCut License", "Included software notices", "EmoCut Studio license statement"],
                  60, validate=license_measurement)
        self.tap("Included software notices")
        self.wait(["Copyright (c) 2026 ArtCraft Team", "Concat is copyright Jareer Abdullah"], 60, contains=True)
        self.shot("16-software-notices", ["Software notices", "Get corresponding source", "Upstream copyright notices"], 45,
                  validate=lambda root: license_measurement(root, notices=True))
        self.tap("Back")
        self.wait(["EmoCut License", "Included software notices"], 45)
        self.tap("Back")
        self.wait(["About EmoCut Studio", "About options"], 45)
        self.optional.append({"stage":"EmoCut License","status":"branded entry without raw repository URL, actionable source button, upstream copyright text and back navigation verified"})

    def run(self):
        boot=self.shell("getprop","ro.product.cpu.abi").strip()
        sdk=self.shell("getprop","ro.build.version.sdk").strip()
        if boot!="x86_64":raise ProofFailure(f"Expected x86_64 emulator, found {boot}")
        if self.apk_version is not None:
            installed=self.shell("dumpsys","package",PACKAGE,timeout=20)
            code=re.search(r"^\s*versionCode=(\d+)\b",installed,re.M)
            name=re.search(r"^\s*versionName=(\S+)\s*$",installed,re.M)
            if not (code and name and int(code[1])==self.apk_version["version_code"] and name[1]==self.apk_version["version_name"]):
                raise ProofFailure("Installed emulator package version does not match verified proof APK")
            (self.diag/"installed-version.txt").write_text(f"versionName={name[1]}\nversionCode={code[1]}\n")
        self.note(f"Android emulator ABI={boot}, API={sdk}; checkout {self.commit}")
        self.prepare_storage()
        self.import_fixture()
        self.shell("am","start","-W","-n",ACTIVITY,"-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",timeout=60)
        self.shot("01-home",["New project"],180)
        self.select_fixture(capture=True)
        # Editor proof requires genuine synthetic poster pixels, not a black
        # render. Native init can take longer under software graphics.
        self.shot("03-editor",["Export","Play"],180,needs_fixture=True)
        try:self.effect_and_preset()
        except Exception as exc:
            self.note(f"Optional effect/preset journey not fully verified: {exc}")
            self.optional.append({"stage":"effects/presets","status":"not fully verified","reason":str(exc)})
            self.diagnostic("optional-journey-failure")
        # Separate fresh project to avoid changing the successfully captured
        # preset proof. Each feature is optional and independently reported.
        try:
            self.fresh_feature_project()
        except Exception as exc:
            self.optional.append({"stage":"beta24 feature project","status":"not fully verified","reason":str(exc)})
            self.diagnostic("feature-project-failure")
            return
        try:
            self.guide_proof()
            self.optional.append({"stage":"composition guides","status":"9:16 guide shown"})
        except Exception as exc:
            self.optional.append({"stage":"composition guides","status":"not fully verified","reason":str(exc)})
            self.diagnostic("guides-failure")
            # Start a fresh editor to ensure no guide dialog blocks audio work.
            try:self.fresh_feature_project()
            except Exception as restart:
                self.optional.append({"stage":"quiet trim","status":"not fully verified","reason":str(restart)})
                return
        try:
            self.quiet_trim_proof()
            self.optional.append({"stage":"quiet trim","status":"native measured review shown"})
        except Exception as exc:
            self.optional.append({"stage":"quiet trim","status":"not fully verified","reason":str(exc)})
            self.diagnostic("quiet-trim-failure")
        # Independent project; the new optional proof cannot invalidate the
        # existing seven UI screenshots or leave a modal over them.
        try:
            self.navigator_proof()
            self.optional.append({"stage":"timeline navigator","status":"one-frame step and clip browser verified"})
        except Exception as exc:
            self.optional.append({"stage":"timeline navigator","status":"not fully verified","reason":str(exc)})
            self.diagnostic("navigator-failure")
        try:
            self.creator_export_proof()
        except Exception as exc:
            self.optional.append({"stage":"creator export profiles","status":"not fully verified","reason":str(exc)})
            self.diagnostic("creator-export-failure")
        try:
            self.starter_template_proof()
        except Exception as exc:
            self.optional.append({"stage":"quick creates","status":"not fully verified","reason":str(exc)})
            self.diagnostic("quick-creates-failure")
        try:
            self.new_effect_proof()
        except Exception as exc:
            self.optional.append({"stage":"new native effect","status":"not fully verified","reason":str(exc)})
            self.diagnostic("new-effect-proof-failure")
        try:
            self.motion_graph_proof()
        except Exception as exc:
            self.optional.append({"stage":"motion graph property","status":"not fully verified","reason":str(exc)})
            self.diagnostic("motion-graph-proof-failure")
        try:
            self.editable_shape_proof()
        except Exception as exc:
            self.optional.append({"stage":"native editable shape","status":"not fully verified","reason":str(exc)})
            self.diagnostic("editable-shape-proof-failure")
        try:
            self.mcp_local_proof()
        except Exception as exc:
            self.optional.append({"stage":"MCP local connection UI","status":"not fully verified","reason":str(exc)})
            self.diagnostic("mcp-local-proof-failure")
        try:
            self.license_proof()
        except Exception as exc:
            self.optional.append({"stage":"EmoCut License","status":"not fully verified","reason":str(exc)})
            self.diagnostic("license-proof-failure")



    def write_report(self):
        status="required UI and fixture proved" if not self.failed else "required proof incomplete"
        data={"source_commit":self.commit,"kind":"Actual Android x86_64 emulator screenshots",
              "apk_version":self.apk_version,
              "not_arm64_physical_device":True,"no_device_performance_claim":True,"status":status,
              "verified_screenshots":self.completed,"optional_stages":self.optional,"failure":self.failed,
              "fixture_media_catalog":self.media_catalog,"media_import_route":self.media_route,
              "note":"Only screenshots listed in verified_screenshots are proof; diagnostics are not result pictures. Temporary x86 APK is not distributable."}
        (self.out/"proof-report.json").write_text(json.dumps(data,indent=2)+"\n")

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--output",type=Path,required=True)
    parser.add_argument("--serial",required=True)
    parser.add_argument("--commit",required=True)
    a=parser.parse_args()
    runner=Runner(a.serial,a.output,a.commit)
    version_file=runner.diag/"verified-apk-version.json"
    if version_file.is_file():runner.apk_version=json.loads(version_file.read_text())
    try:runner.run()
    except Exception as exc:
        runner.failed=str(exc);runner.note("REQUIRED PROOF FAILED: "+str(exc));runner.diagnostic("required-journey-failure")
    finally:runner.write_report()
    return 1 if runner.failed else 0
if __name__=="__main__":raise SystemExit(main())

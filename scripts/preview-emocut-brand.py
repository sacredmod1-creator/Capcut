#!/usr/bin/env python3
"""Generate an offline contact sheet from the real Android VectorDrawable paths.
Requires Python 3, Pillow, and Inkscape. This is a vector resource preview, not a device screenshot.
"""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import argparse, subprocess, tempfile
import xml.etree.ElementTree as ET
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1]
RES=Path("src/crates/capcraft-android/android/app/src/main/res/drawable")
NS="{http://schemas.android.com/apk/res/android}"
def paths(root,mono_color=None):
    def walk(node):
        out=""
        for child in node:
            tag=child.tag.split("}")[-1]
            if tag=="group":
                x=child.get(NS+"translateX","0");y=child.get(NS+"translateY","0")
                out+=f'<g transform="translate({x},{y})">'+walk(child)+"</g>"
            elif tag=="path":
                fill=mono_color or "#"+child.get(NS+"fillColor")[-6:]
                out+=f'<path fill="{fill}" d="{child.get(NS+"pathData")}"/>'
        return out
    return walk(root)
def raster(svg,width,height,tmp):
    f=tmp/"input.svg";p=tmp/"output.png";f.write_text(svg)
    subprocess.run(["inkscape",str(f),"--export-filename="+str(p),"--export-width="+str(width),"--export-height="+str(height)],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
    return Image.open(p).convert("RGBA").copy()
def draw_svg(root,body):
    w=root.get(NS+"viewportWidth");h=root.get(NS+"viewportHeight")
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}">{body}</svg>'
def main():
    a=argparse.ArgumentParser();a.add_argument("--out",type=Path,default=ROOT/"brand-preview.png");args=a.parse_args()
    res=ROOT/RES
    fg=ET.parse(res/"ic_launcher_foreground.xml").getroot();bg=ET.parse(res/"ic_launcher_background.xml").getroot()
    mono=ET.parse(res/"ic_launcher_monochrome.xml").getroot();mark=ET.parse(res/"ic_emocut_mark.xml").getroot()
    def icon(size,mask,theme=None):
        shape={"Circle":'<circle cx="54" cy="54" r="36"/>',"Squircle":'<rect x="18" y="18" width="72" height="72" rx="19"/>',"Rounded square":'<rect x="18" y="18" width="72" height="72" rx="11"/>',"Teardrop":'<path d="M54,18 C74,18 90,34 90,54 V90 H54 C34,90 18,74 18,54 C18,34 34,18 54,18 Z"/>'}[mask]
        body=('<rect width="108" height="108" fill="#D9C8EE"/>'+paths(mono,"#352454")) if theme else paths(bg)+paths(fg)
        svg=draw_svg(fg,'<defs><clipPath id="mask">'+shape+'</clipPath></defs><g clip-path="url(#mask)">'+body+'</g>')
        return raster(svg,size,size,tmp)
    args.out.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory() as t:
        tmp=Path(t);sheet=Image.new("RGB",(1050,720),(12,11,18));d=ImageDraw.Draw(sheet)
        font=ImageFont.truetype("DejaVuSans-Bold.ttf",32);sub=ImageFont.truetype("DejaVuSans.ttf",16);cap=ImageFont.truetype("DejaVuSans-Bold.ttf",14)
        d.text((34,20),"EmoCut Studio  /  Motion Flash",font=font,fill="#fff5da")
        d.text((34,62),"Native vector resource preview • same geometry in launcher, themed icon and startup",font=sub,fill="#bfb5d8")
        for i,mask in enumerate(("Circle","Squircle","Rounded square","Teardrop")):
            img=icon(218,mask);x=20+i*203;y=100;sheet.paste(img,(x,y),img)
            d.text((x+29,306),mask,font=cap,fill="#c7b9de")
        img=icon(218,"Circle",True);sheet.paste(img,(826,100),img)
        d.text((850,306),"Themed icon",font=cap,fill="#c7b9de")
        # Three startup contexts: launcher/light home, native centered splash, in-app loading.
        d.line((34,342,1016,342),fill="#352b48",width=2)
        # Brand mark at actual 42dp home header, plus large icon.
        head=(34,372,338,672);d.rounded_rectangle(head,radius=20,fill="#201b2e")
        small=raster(draw_svg(mark,paths(mark)),64,64,tmp);sheet.paste(small,(54,408),small)
        d.text((124,422),"EmoCut",font=font,fill="#fff5da")
        d.text((54,488),"Home / About mark",font=sub,fill="#c7b9de")
        large=raster(draw_svg(mark,paths(mark)),135,135,tmp);sheet.paste(large,(115,514),large)
        # Native OS splash simulation uses the same safe foreground.
        d.rounded_rectangle((362,372,669,672),radius=20,fill="#100e20")
        os_icon=raster(draw_svg(fg,paths(fg)),174,174,tmp);sheet.paste(os_icon,(429,432),os_icon)
        d.text((391,632),"System splash • light/dark",font=cap,fill="#c7b9de")
        # Compose loading stays visible only while engine awaits; no strobe/delay.
        d.rounded_rectangle((695,372,1015,672),radius=20,fill="#100e20")
        load=raster(draw_svg(mark,paths(mark)),100,100,tmp);sheet.paste(load,(807,415),load)
        d.text((752,523),"EmoCut Studio",font=ImageFont.truetype("DejaVuSans-Bold.ttf",24),fill="#ffffff")
        d.text((752,561),"Make every moment move.",font=sub,fill="#c7b9de")
        d.arc((841,600,869,628),20,270,fill="#61e2c9",width=3)
        sheet.save(args.out)
        print(args.out)
if __name__=="__main__":main()

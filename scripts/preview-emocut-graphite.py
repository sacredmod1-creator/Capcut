#!/usr/bin/env python3
"""Offline design/layout illustration from native Kotlin palette and actual logo SVG paths.
Not a device screenshot; only the palette and vector logo are rendered from native sources.
"""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import argparse,re,tempfile,subprocess
import xml.etree.ElementTree as ET
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[1]
APP=ROOT/"src/crates/capcraft-android/android/app/src/main"
palette={k:"#"+v for k,v in re.findall(r'val (\w+) = Color\(0xFF([0-9A-F]{6})\)',(APP/"java/io/github/artcraftandroid/capcraft/ui/Theme.kt").read_text())}
NS="{http://schemas.android.com/apk/res/android}"
def mark():
    xml=ET.parse(APP/"res/drawable/ic_emocut_mark.xml").getroot()
    paths="".join('<path fill="#'+p.get(NS+"fillColor")[-6:]+'" d="'+p.get(NS+"pathData")+'"/>' for p in xml.find("group").findall("path"))
    with tempfile.TemporaryDirectory() as t:
        a=Path(t)/"mark.svg";b=Path(t)/"mark.png"
        a.write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72"><g transform="translate(-18 -18)">'+paths+'</g></svg>')
        subprocess.run(["inkscape",str(a),"--export-width=256","--export-height=256","--export-filename="+str(b)],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        return Image.open(b).convert("RGBA").copy()
def main():
    a=argparse.ArgumentParser();a.add_argument("--out",type=Path,default=ROOT/"graphite-preview.png");args=a.parse_args()
    P=palette;logo=mark();W,H=360,738;gap=20
    result=Image.new("RGB",(4*W+5*gap,832),P["Chrome"]);d=ImageDraw.Draw(result)
    def ft(n,b=False):return ImageFont.truetype("DejaVuSans-Bold.ttf" if b else "DejaVuSans.ttf",n)
    d.text((20,14),"EMOCUT STUDIO / GRAPHITE",font=ft(28,True),fill=P["Text"])
    d.text((20,50),"Source-colour layout illustration. Native brand mark. No device screenshot or customer media.",font=ft(15),fill=P["TextSecondary"])
    for index,title in enumerate(("HOME","EDITOR","SETTINGS","ABOUT")):
        ix=gap+index*(W+gap);p=Image.new("RGB",(W,H),P["Black"]);q=ImageDraw.Draw(p)
        def text(x,y,s,n=14,color="Text",bold=False):q.text((x,y),s,font=ft(n,bold),fill=P.get(color,color))
        def card(x,y,w,h,fill="Card",r=12):q.rounded_rectangle((x,y,x+w,y+h),radius=r,fill=P[fill])
        def line(x,y,x2,y2,c="Divider",width=1):q.line((x,y,x2,y2),fill=P[c],width=width)
        def icon(x,y,s,c="Accent"):
            q.rounded_rectangle((x,y,x+24,y+24),radius=6,outline=P[c],width=2)
            if s=="+":
                line(x+5,y+12,x+19,y+12,c,2);line(x+12,y+5,x+12,y+19,c,2)
            elif s=="play":q.polygon([(x+8,y+6),(x+8,y+18),(x+18,y+12)],fill=P[c])
            else:
                q.ellipse((x+7,y+7,x+16,y+16),outline=P[c],width=2)
        text(16,15,"9:41",12,"TextSecondary",True);text(286,15,"◒  ▮▮",11,"TextSecondary")
        if title=="HOME":
            m=logo.resize((42,42));p.paste(m,(14,34),m);text(59,44,"EmoCut",24,bold=True);card(302,38,42,42);icon(312,48,"q","Text")
            text(16,96,"YOUR STUDIO",11,"Accent",True);text(16,117,"Create something new.",25,bold=True)
            card(16,161,199,96,"Accent",14);icon(30,176,"+","OnAccent");text(30,216,"New video",16,"OnAccent",True)
            card(225,161,119,96,"Card",14);icon(239,176,"q");text(239,216,"Edit photo",15,bold=True)
            text(16,287,"Recent projects",17,bold=True);text(278,289,"View all",13,"Accent")
            for j in range(4):
                card(16+j*83,320,73,70,"Card",7);icon(40+j*83,338,"play","TextTertiary")
                text(21+j*83,371,"Draft "+str(j+1),10,"TextSecondary")
            text(16,413,"Quick tools",17,bold=True)
            labels=["AutoCut","Retouch","Photo tools","Shoot & record","Auto enhance","Cover maker","Auto captions","Remove BG","Adjust speed"]
            for j,name in enumerate(labels):
                x=12+(j%3)*114;y=445+(j//3)*87
                card(x,y,106,79);icon(x+41,y+12,"q");text(x+(106-q.textlength(name,font=ft(11)))/2,y+49,name,11)
        elif title=="EDITOR":
            text(15,51,"‹",24);card(50,42,93,36);text(62,52,"AI Studio",14,"Accent",True);card(206,42,64,36);text(219,52,"1080p",12);card(278,42,67,36,"Accent");text(289,52,"Export",13,"OnAccent",True)
            card(59,103,242,311,"Chrome",8)
            # Original abstract reference scene, not a pretend rendered user video.
            q.rectangle((76,121,285,394),fill="#1D3036");q.ellipse((184,151,259,226),fill="#F4D49B")
            q.polygon([(76,297),(124,240),(160,281),(225,215),(285,284),(285,394),(76,394)],fill="#263F45")
            q.polygon([(76,325),(144,293),(192,310),(285,271),(285,394),(76,394)],fill="#101C23")
            text(92,374,"Preview",12,"TextSecondary")
            text(15,437,"00:08 / 00:24",12,"TextSecondary");card(163,426,34,34,"Accent",16);icon(168,431,"play","OnAccent")
            line(0,471,360,471);q.rectangle((0,472,W,666),fill=P["Timeline"])
            for i,x in enumerate(range(23,360,50)):text(x,482,str(i*2)+":00",9,"TextTertiary")
            for j in range(4):card(13+j*86,514,79,42,"OverlayClip",4);text(21+j*86,527,"Clip "+str(j+1),10)
            card(13,565,223,29,"EffectClip",5);text(22,572,"Pulse ring",11)
            card(76,605,268,30,"AudioClip",5)
            for j in range(44):
                y=620;hh=3+(j*13)%11;line(83+j*5,y-hh,83+j*5,y+hh,"AudioWave")
            line(175,480,175,640,"Text",2)
            for j,n in enumerate(["Edit","Audio","Text","Effects","Filters"]):icon(20+j*69,682,"q","TextSecondary");text(20+j*69,713,n,10,"TextSecondary")
        elif title=="SETTINGS":
            text(16,54,"Settings",24,bold=True)
            rows=[("AI Connection","›"),("Clear cache","0 MB"),("About EmoCut","›"),("Version","Beta.7"),("INFORMATION",""),("Third-party notices","›")]
            for j,(left,right) in enumerate(rows):
                yy=104+j*63
                text(20,yy,left,15 if j!=4 else 11,"Text" if j!=4 else "TextSecondary",j==4);text(300,yy,right,12,"TextSecondary")
                if j!=4:line(20,yy+42,340,yy+42)
        else:
            text(15,49,"‹",24);text(122,52,"About EmoCut",16,bold=True)
            card(126,121,108,108,"Panel",24);m=logo.resize((104,104));p.paste(m,(128,123),m)
            text(67,252,"EmoCut Studio",27,bold=True)
            text(140,291,"Version Beta.7",13,"TextSecondary")
            text(38,340,"Your projects stay on your device",14,"TextSecondary")
            text(72,362,"unless you choose to share them.",14,"TextSecondary")
        if title in ("HOME","SETTINGS"):
            # Scroll viewport ends before pinned navigation; no content bleeds under it.
            q.rectangle((0,669,W,H),fill=P["Black"])
            line(0,669,360,669)
            for j,n in enumerate(["Edit","Templates","Projects","Me"]):
                c="Accent" if (title=="HOME" and j==0) or (title=="SETTINGS" and j==3) else "TextSecondary"
                icon(j*90+33,685,"q",c);text(j*90+(90-q.textlength(n,font=ft(11)))/2,715,n,11,c)
        result.paste(p,(ix,78));d.text((ix,817),title,font=ft(13,True),fill=P["TextSecondary"])
    args.out.parent.mkdir(parents=True,exist_ok=True);result.save(args.out)
    print(args.out)
if __name__=="__main__":main()

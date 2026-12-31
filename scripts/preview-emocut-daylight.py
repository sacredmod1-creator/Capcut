#!/usr/bin/env python3
"""Source-colour layout illustration; actual licensed packaged photo/brand mark, not a device screenshot."""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import argparse, re, tempfile, subprocess
import xml.etree.ElementTree as ET
from PIL import Image, ImageDraw, ImageFont, ImageOps
ROOT=Path(__file__).resolve().parents[1]
APP=ROOT/"src/crates/capcraft-android/android/app/src/main"
s=(APP/"java/io/github/artcraftandroid/capcraft/ui/Theme.kt").read_text()
dark,light=s.split("object HomePalette",1)
P={k:"#"+v for k,v in re.findall(r'val (\w+) = Color\(0xFF([0-9A-F]{6})\)',dark)}
H={k:"#"+v for k,v in re.findall(r'val (\w+) = Color\(0xFF([0-9A-F]{6})\)',light)}
NS="{http://schemas.android.com/apk/res/android}"
def font(n,b=False):return ImageFont.truetype("DejaVuSans-Bold.ttf" if b else "DejaVuSans.ttf",n)
def mark():
    xml=ET.parse(APP/"res/drawable/ic_emocut_mark.xml").getroot();parts="".join('<path fill="#'+p.get(NS+"fillColor")[-6:]+'" d="'+p.get(NS+"pathData")+'"/>' for p in xml.find("group").findall("path"))
    with tempfile.TemporaryDirectory() as t:
        a=Path(t)/"m.svg";b=Path(t)/"m.png";a.write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72"><g transform="translate(-18 -18)">'+parts+'</g></svg>')
        subprocess.run(["inkscape",str(a),"--export-width=256","--export-height=256","--export-filename="+str(b)],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,check=True)
        return Image.open(b).convert("RGBA").copy()
def rounded_photo(im,r):
    mask=Image.new("L",im.size,0);ImageDraw.Draw(mask).rounded_rectangle((0,0,im.width-1,im.height-1),radius=r,fill=255);return mask
def grad(w,h,a,b):
    a=tuple(int(a[i:i+2],16) for i in (1,3,5));b=tuple(int(b[i:i+2],16) for i in (1,3,5));im=Image.new("RGB",(w,h));d=ImageDraw.Draw(im)
    for i in range(h):
        t=i/max(1,h-1);d.line((0,i,w,i),fill=tuple(round(x+(y-x)*t) for x,y in zip(a,b)))
    return im
def icon(d,x,y,kind,c,scale=1):
    # Small line pictograms only for layout illustration, not extracted screenshots.
    l=x;t=y;r=x+20;b=y+20;w=2
    if kind in ("plus","search","photo","camera","grid","folder","user","caption","remove","retouch","auto","quality","wand","scissors","template"):
        if kind=="plus":d.line((x+10,y+3,x+10,y+17),fill=c,width=w);d.line((x+3,y+10,x+17,y+10),fill=c,width=w)
        elif kind=="search":d.ellipse((x+2,y+2,x+14,y+14),outline=c,width=w);d.line((x+13,y+13,x+19,y+19),fill=c,width=w)
        elif kind=="camera":d.rounded_rectangle((l,t+4,r,b-2),radius=3,outline=c,width=w);d.ellipse((x+6,y+6,x+14,y+14),outline=c,width=w)
        elif kind=="grid":
            for dx in (1,11):
                for dy in (1,11):d.rounded_rectangle((x+dx,y+dy,x+dx+7,y+dy+7),radius=2,outline=c,width=w)
        elif kind=="folder":d.polygon([(x+1,y+5),(x+8,y+5),(x+10,y+8),(x+19,y+8),(x+19,y+18),(x+1,y+18)],outline=c)
        elif kind=="user":
            d.ellipse((x+6,y+1,x+14,y+9),outline=c,width=w);d.arc((x+1,y+10,x+19,y+24),180,360,fill=c,width=w)
        elif kind=="caption":d.rounded_rectangle((l,t+1,r,b-1),radius=3,outline=c,width=w);d.text((x+3,y+5),"CC",font=font(9,True),fill=c)
        elif kind=="quality":d.rounded_rectangle((l,t+2,r,b-2),radius=3,outline=c,width=w);d.text((x+3,y+5),"HD",font=font(9,True),fill=c)
        elif kind=="scissors":
            d.ellipse((x+1,y+1,x+7,y+7),outline=c,width=w);d.ellipse((x+1,y+13,x+7,y+19),outline=c,width=w);d.line((x+6,y+5,x+19,y+17),fill=c,width=w);d.line((x+6,y+15,x+19,y+3),fill=c,width=w)
        elif kind=="wand":d.line((x+3,y+17,x+16,y+4),fill=c,width=3);d.line((x+5,y+2,x+5,y+9),fill=c,width=w);d.line((x+1,y+5,x+9,y+5),fill=c,width=w)
        elif kind=="photo":d.rounded_rectangle((l,t+1,r,b-1),radius=3,outline=c,width=w);d.ellipse((x+4,y+4,x+8,y+8),fill=c);d.line((x+3,y+15,x+8,y+10,x+12,y+14,x+16,y+8),fill=c,width=w)
        elif kind=="auto":d.rounded_rectangle((l,t+2,r-2,b-3),radius=3,outline=c,width=w);d.polygon([(x+6,y+6),(x+6,y+13),(x+12,y+9.5)],fill=c)
        elif kind=="template":d.rectangle((x+2,y+2,x+8,y+18),outline=c,width=w);d.rectangle((x+11,y+2,x+17,y+18),outline=c,width=w)
        else:
            d.ellipse((x+4,y+1,x+16,y+12),outline=c,width=w);d.arc((x+1,y+10,x+19,y+25),180,360,fill=c,width=w)
def main():
    ap=argparse.ArgumentParser();ap.add_argument("--out",type=Path,default=ROOT/"daylight-preview.png");args=ap.parse_args()
    W,Hh=360,800;gap=22;sheet=Image.new("RGB",(3*W+4*gap,890),"#F1F4F9");d=ImageDraw.Draw(sheet);logo=mark()
    d.text((22,14),"EMOCUT STUDIO / DAYLIGHT",font=font(26,True),fill=H["Ink"])
    d.text((22,49),"Native colour/layout illustration • licensed real photograph • not an Android device screenshot",font=font(14),fill=H["Muted"])
    for i,screen in enumerate(("HOME","AI STUDIO","EDITOR")):
        dark=screen=="EDITOR";C=P if dark else H;p=Image.new("RGB",(W,Hh),P["Black"] if dark else H["Background"]);q=ImageDraw.Draw(p)
        fg=P["Text"] if dark else H["Ink"];muted=P["TextSecondary"] if dark else H["Muted"]
        def txt(x,y,z,n=14,b=False,c=fg):q.text((x,y),z,font=font(n,b),fill=c)
        def card(x,y,w,h,fill,rad=12):q.rounded_rectangle((x,y,x+w,y+h),radius=rad,fill=fill)
        if screen=="HOME":
            p.paste(grad(W,222,H["HeroTop"],H["HeroMiddle"]),(0,0));p.paste(grad(W,117,H["HeroMiddle"],H["HeroBottom"]),(0,222));q=ImageDraw.Draw(p)
            # Real angled torso photo; retain a near-square upper-body crop with softly blended edges.
            portrait=Image.open(APP/"res/drawable-nodpi/home_hero_portrait.webp").convert("RGB")
            portrait=ImageOps.fit(portrait,(198,198),Image.Resampling.LANCZOS)
            p.paste(portrait,(162,24))
            left=Image.new("RGBA",(50,198));ld=ImageDraw.Draw(left)
            mid=tuple(int(H["HeroMiddle"][n:n+2],16) for n in (1,3,5))
            for x in range(50):ld.line((x,0,x,198),fill=(*mid,round(255*(1-x/49))))
            p.paste(left,(162,24),left)
            top=Image.new("RGBA",(198,26));td=ImageDraw.Draw(top)
            blue=tuple(int(H["HeroTop"][n:n+2],16) for n in (1,3,5))
            for y in range(26):td.line((0,y,198,y),fill=(*blue,round(255*(1-y/25))))
            p.paste(top,(162,24),top)
            bottom=Image.new("RGBA",(198,30));bd=ImageDraw.Draw(bottom)
            for y in range(30):bd.line((0,y,198,y),fill=(*mid,round(255*y/29)))
            p.paste(bottom,(162,192),bottom);q=ImageDraw.Draw(p)
            txt(14,153,"Motion studio",12,c=H["HeroCaption"]);txt(14,174,"Make it move.",18,True,H["HeroCaption"])
            card(14,32,80,32,H["HeroNav"],16);m=logo.resize((20,20));p.paste(m,(21,38),m)
            txt(45,41,"EmoCut",12,True,H["HeroCaption"]);card(306,27,40,40,H["HeroNav"],20);icon(q,316,37,"search",H["HeroCaption"])
            c=grad(100,332,H["ActionFill"],H["HeroActionEnd"]).rotate(90,expand=True);p.paste(c,(14,231),rounded_photo(c,15));q=ImageDraw.Draw(p)
            card(99,267,28,28,H["ActionInk"],8);icon(q,103,271,"plus","#FFFFFF");txt(138,269,"New project",20,True,H["ActionInk"])
            p.paste(grad(W,178,H["HeroBottom"],H["Background"]),(0,339));q=ImageDraw.Draw(p)
            tools=[("AutoCut","auto"),("Retouch","retouch"),("Enhance\nquality","quality"),("Auto\ncaptions","caption"),("Photo\neditor","photo"),("Remove\nbackground","remove"),("Camera","camera"),("All tools","grid")]
            for j,(label,ic) in enumerate(tools):
                x=14+(j%4)*85;y=344+(j//4)*82
                card(x,y,77,50,H["Card"],12);icon(q,x+28,y+15,ic,fg)
                for k,line in enumerate(label.splitlines()):txt(x+(77-q.textlength(line,font=font(11)))/2,y+53+k*13,line,11)
            txt(16,526,"Projects",18,True);txt(282,529,"View all",13,True,H["Accent"])
            card(16,557,328,80,H["Tile"],12);txt(31,568,"No drafts yet",15,True);txt(31,591,"Select New project to import",13,c=muted);txt(31,607,"photos or videos.",13,c=muted)
        elif screen=="AI STUDIO":
            txt(16,53,"AI Studio",24,True);txt(16,84,"Start with a photo or video.",14,c=muted)
            rows=[("AutoCut","auto"),("Retouch","retouch"),("Enhance quality","quality"),("Auto captions","caption"),("Remove background","remove"),("Audio tools","wand")]
            for j,(n,ic) in enumerate(rows):
                y=122+73*j;card(16,y,328,62,H["Tile"],13);icon(q,31,y+21,ic,H["Accent"]);txt(68,y+19,n,16,True);txt(312,y+19,"›",18,c=muted)
            card(16,575,328,124,H["More"],14);txt(32,592,"AI connection",16,True);txt(32,619,"Open a project, then connect from",13,c=muted);txt(32,636,"the editor's AI Studio.",13,c=muted);txt(32,666,"Open projects",14,True,H["Accent"])
        else:
            txt(14,51,"‹",24);card(48,42,92,36,P["Card"]);txt(60,51,"AI Studio",14,True,P["Accent"]);card(208,42,65,36,P["Chip"]);txt(220,51,"1080p",12);card(279,42,66,36,P["Accent"]);txt(290,51,"Export",13,True,P["OnAccent"])
            card(60,103,240,340,P["Chrome"],8);q.rectangle((74,117,286,429),fill="#1E343B");q.ellipse((183,155,264,236),fill=P["Gold"]);q.polygon([(74,310),(134,248),(173,283),(236,224),(286,295),(286,429),(74,429)],fill="#2E5961");txt(90,400,"Preview",12,c=muted)
            txt(14,466,"00:08 / 00:24",12,c=muted);card(164,456,34,34,P["Accent"],17);q.polygon([(177,463),(177,482),(190,472)],fill=P["OnAccent"])
            q.rectangle((0,505,360,733),fill=P["Timeline"])
            for j in range(4):card(12+j*86,544,78,44,P["OverlayClip"],4);txt(19+j*86,559,"Clip "+str(j+1),11)
            card(13,601,222,29,P["EffectClip"],5);txt(21,609,"Pulse ring",12);card(77,641,269,30,P["AudioClip"],5)
            for j in range(40):q.line((84+j*6,656-(j*11%10),84+j*6,656+(j*11%10)),fill=P["AudioWave"],width=1)
            q.line((175,514,175,699),fill=P["Text"],width=2)
        txt(16,12,"9:41",12,True,H["HeroCaption"] if screen=="HOME" else fg);txt(303,12,"▮▮ •",12,c=H["HeroCaption"] if screen=="HOME" else fg)
        if not dark:
            # Pinned navigation is outside the scroll viewport.
            q.rectangle((0,739,W,Hh),fill=H["Background"]);q.line((0,739,W,739),fill=H["Divider"],width=1)
            for j,(name,ic) in enumerate([("Edit","scissors"),("Templates","template"),("AI Studio","wand"),("Projects","folder"),("Me","user")]):
                active=j==(0 if screen=="HOME" else 2);c=H["Accent"] if active else H["Muted"];x=j*72+26
                icon(q,x,751,ic,c);txt(j*72+(72-q.textlength(name,font=font(10)))/2,778,name,10,active,c)
        else:
            for j,n in enumerate(("Edit","Audio","Text","Effects","Filters")):
                icon(q,j*72+25,747,"grid",P["TextSecondary"]);txt(j*72+17,777,n,11,c=muted)
        sheet.paste(p,(gap+i*(W+gap),78))
    args.out.parent.mkdir(parents=True,exist_ok=True);sheet.save(args.out);print(args.out)
if __name__=="__main__":main()

#!/usr/bin/env python3
"""Source-derived layout review of the native media picker (not an Android screenshot).
Uses only locally generated geometric photo/video sample cards. No reference image copied.
"""
from pathlib import Path
import argparse,re,math,random
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[1]
SRC=ROOT/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/common/MediaPicker.kt'
s=SRC.read_text()
def token(name):
    return '#'+re.search(r'val '+name+r' = Color\(0xFF([0-9A-Fa-f]{6})\)',s)[1]
def dim(expr):return int(re.search(expr,s)[1])
BG=token('Surface');ACCENT=token('Accent');INK=token('Ink');MUTED=token('Secondary')
HDR=dim(r'private fun PickerHeader[\s\S]+?height\((\d+)\.dp\)')
TAB=dim(r'Row\(Modifier.fillMaxWidth\(\).height\((\d+)\.dp\)\) \{\s+tabs.forEachIndexed')
COLS=dim(r'GridCells.Fixed\((\d+)\)')
W,H=360,780
font=lambda n,b=False:ImageFont.truetype('DejaVuSans'+('-Bold' if b else '')+'.ttf',n)
def thumb(i,size):
    rng=random.Random(729+i)
    im=Image.new('RGB',(size,size),[(68,106,125),(154,81,95),(150,119,70),(63,106,85),(116,93,150),(73,95,135)][i%6]);d=ImageDraw.Draw(im)
    d.ellipse((size*.52,size*.06,size*.9,size*.44),fill=(231,201,146))
    d.polygon([(0,size*.65),(size*.32,size*.22),(size*.54,size*.59),(size*.80,size*.34),(size,size*.68),(size,size),(0,size)],fill=(23,44,63))
    for k in range(12):
        x=rng.randrange(size);y=rng.randrange(size//2,size);d.rectangle((x,y,x+2,y+5),fill=(198,174,133))
    d.ellipse((size*.3,size*.20,size*.58,size*.47),fill=(212,156,123))
    d.polygon([(size*.25,size*.49),(size*.62,size*.49),(size*.82,size*.98),(size*.13,size*.98)],fill=(33,42,54))
    return im
def layout(out,selected=1,empty=False):
    im=Image.new('RGB',(W,H),BG);d=ImageDraw.Draw(im)
    d.text((18,14),'17:38',font=font(13,True),fill='white');d.text((285,14),'●  ▰  80%',font=font(11),fill='white')
    top=38
    d.line((18,top+21,29,top+32),fill='white',width=1);d.line((29,top+21,18,top+32),fill='white',width=1)
    d.text((W//2,top+HDR//2),'Recents  ⌄',font=font(14,True),anchor='mm',fill='white')
    d.text((W-15,top+HDR//2),'Library',font=font(13),anchor='rm',fill=MUTED)
    d.line((0,top+HDR,W,top+HDR),fill=token('Hairline'))
    y=top+HDR
    for i,t in enumerate(('Videos','Photos')):
        d.text(((i+.5)*W/2,y+TAB/2),t,font=font(15,i==0),anchor='mm',fill=ACCENT if i==0 else MUTED)
        if i==0:d.rectangle((W/4-13,y+TAB-2,W/4+13,y+TAB),fill=ACCENT)
    y+=TAB+2;size=(W-2*(COLS-1))//COLS
    if empty:
        d.text((W/2,H/2),'No videos',font=font(15,True),anchor='mm',fill='white')
        d.text((W/2,H/2+24),'Choose from Library or another album.',font=font(11),anchor='mm',fill=MUTED)
    else:
        for i,dur in enumerate(['00:35','00:03','00:11','00:29','00:10','02:01']):
            x=i%COLS*(size+2);yy=y+i//COLS*(size+2);im.paste(thumb(i,size),(x,yy));d=ImageDraw.Draw(im)
            cx=x+size-16;cy=yy+16
            if i<selected:
                d.ellipse((cx-9,cy-9,cx+9,cy+9),fill=ACCENT);d.text((cx,cy),str(i+1),font=font(10,True),anchor='mm',fill=INK)
            else:d.ellipse((cx-9,cy-9,cx+9,cy+9),outline='white',width=1)
            d.text((x+size-5,yy+size-5),dur,font=font(12),anchor='rs',fill='white',stroke_width=1,stroke_fill='#292929')
    if not empty:
        for i in range(selected):
            x=14+i*66;im.paste(thumb(i,56),(x,H-144));d=ImageDraw.Draw(im)
            d.ellipse((x+47,H-147,x+65,H-129),fill='white');d.text((x+56,H-138),'−',font=font(11,True),anchor='mm',fill=INK)
    d.text((16,H-44),f'{0 if empty else selected} selected',font=font(12),anchor='lm',fill=MUTED)
    ready=not empty and selected>0;d.rounded_rectangle((W-102,H-63,W-16,H-25),radius=6,fill=ACCENT if ready else token('Disabled'))
    d.text((W-59,H-44),f'Add ({0 if empty else selected})',anchor='mm',font=font(14,True),fill=INK if ready else MUTED)
    d.rounded_rectangle((W//2-56,H-10,W//2+56,H-6),radius=2,fill='white')
    im.save(out)
def main():
    p=argparse.ArgumentParser();p.add_argument('--out',type=Path,default=Path('/tmp/emocut-beta8-picker-preview'));a=p.parse_args();a.out.mkdir(parents=True,exist_ok=True)
    layout(a.out/'media-picker-selected.png',1);layout(a.out/'media-picker-empty.png',empty=True)
    # Verify source-based invariants (not a runtime test).
    assert COLS==3
    assert '16 * 1024 * 1024' in s and 'limitedParallelism(3)' in s and 'CancellationSignal()' in s
    assert 'PickMultipleVisualMedia(50)' in s and 'if(it.isNotEmpty()&&MediaPick.request===req)' in s
    assert 'if((tabs[tab]=="Collage")!=(t=="Collage"))chosen.clear()' in s
    assert 'if (req.kinds != MediaKinds.IMAGE || req.onCollage != null)' in s
    assert 'if (req.kinds != MediaKinds.VIDEO || req.onCollage != null)' in s
    assert 'previousStatus' in s and 'previousNav' in s
    assert 'Live Photos' not in s
    assert 'value=withContext(thumbnailIo)' in s and 'continuation.invokeOnCancellation' in s
    assert 'PickerColor.Ink' in s and 'PickerAction("Add (${validSelection.size})"' in s
    print('PASS 10 source/layout invariants; native Android runtime not exercised.')
if __name__=='__main__':main()

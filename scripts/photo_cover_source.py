"""Licensed portrait cover fixture; the existing photo stays byte-identical."""
import hashlib,json
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw,ImageOps,ImageFilter
PHOTO=Path("src/crates/capcraft-android/android/app/src/main/res/drawable-nodpi/home_hero_portrait.webp")
PHOTO_HASH="c67e0362a9cf83dbe896afba90947ddafad5261ca2759206f7fd50052e488347"

def selected(root,eid):
    path=root/"docs/beta21-new-effect-ids.json"
    return path.exists() and eid in json.loads(path.read_text())

def photo(root,sz,n):
    """Editorial studio composites with the actual unretouched photo silhouette.
    Complementary local studio backgrounds and framing, not invented faces.
    """
    raw=(root/PHOTO).read_bytes();assert hashlib.sha256(raw).hexdigest()==PHOTO_HASH
    from io import BytesIO
    person=Image.open(BytesIO(raw)).convert("RGBA")
    n2=sz*3;x,y=np.meshgrid(np.linspace(0.,1.,n2),np.linspace(0.,1.,n2))
    a=np.array((11,25,48) if n==0 else (55,13,39),float);b=np.array((31,134,158) if n==0 else (224,104,85),float)
    f=np.clip(.17+x*.41+y*.23,.05,.9);light=np.exp(-((x-(.25 if n==0 else .7))**2+(y-.35)**2)/.07)
    rgb=a[None,None,:]*(1-f[:,:,None])+b[None,None,:]*f[:,:,None]+light[:,:,None]*np.array((27.,34.,37.))
    bg=Image.fromarray(np.uint8(np.clip(rgb,0,255))).convert("RGBA")
    # Deliberately subtle original soft studio light, behind the person.
    halo=Image.new("RGBA",(n2,n2));d=ImageDraw.Draw(halo)
    for cx,cy,r,col in [(.10,.18,.11,(135,213,228,90)),(.87,.26,.10,(253,205,166,74)),(.14,.81,.16,(133,111,216,45))]:
        d.ellipse(((cx-r)*n2,(cy-r)*n2,(cx+r)*n2,(cy+r)*n2),fill=col)
    bg=Image.alpha_composite(bg,halo.filter(ImageFilter.GaussianBlur(n2*.05)))
    cropped=person.crop((0,0,430,492 if n==0 else 455))
    if n:cropped=ImageOps.mirror(cropped)
    scale=n2/(cropped.height)*1.04
    cropped=cropped.resize((round(cropped.width*scale),round(cropped.height*scale)),Image.Resampling.LANCZOS)
    bg.alpha_composite(cropped,((n2-cropped.width)//2+(int(n2*.025) if n==0 else -int(n2*.03)),int(n2*.015)))
    return bg.resize((sz,sz),Image.Resampling.LANCZOS)


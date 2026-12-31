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


# Beta.22: whole catalogue. A deterministic family chooses art direction;
# each card's source is a real portrait, except technically required title
# layers. No generator embellishment after the native shader render.
def fixture(root,sz,n,eid,category,screen=None):
    import math,random
    raw=(root/PHOTO).read_bytes();assert hashlib.sha256(raw).hexdigest()==PHOTO_HASH
    from io import BytesIO
    p=Image.open(BytesIO(raw)).convert("RGBA")
    N=sz*3
    if category=="Text":
        # A transparent title is the actual input expected by word reveal,
        # text shadow/glow/curve/outline. It is not a photo-manipulation tool.
        from PIL import ImageFont
        layer=Image.new("RGBA",(N,N));d=ImageDraw.Draw(layer)
        font=ImageFont.truetype("DejaVuSans-Bold.ttf",int(N*.18))
        d.text((N*.07,N*.15),"EMO",font=font,fill=(255,225,160,255))
        d.text((N*.07,N*.54),"CUT",font=font,fill=(112,218,255,255))
        return layer.resize((sz,sz),Image.Resampling.LANCZOS)
    families={
        "Sparkle":((47,13,61),(201,95,130)),
        "Love":((58,20,36),(239,122,141)), "Nature":((7,40,36),(82,145,122)),
        "Dreamy":((31,24,78),(159,119,209)), "Light":((44,25,36),(227,137,74)),
        "Space":((9,21,58),(87,75,158)), "Neon":((27,12,66),(161,59,163)),
        "Glitch":((18,26,52),(60,158,174)), "Screen":((16,29,53),(44,126,161)),
        "Retro":((49,33,34),(172,119,76)), "Film":((45,29,42),(190,136,107)),
        "Texture":((26,31,53),(147,127,145)), "Comics":((36,24,58),(184,144,81)),
        "Blur":((16,33,53),(71,137,162)), "Lens":((24,25,65),(83,135,185)),
        "Motion":((14,36,58),(44,138,159)), "Zoom":((22,26,59),(77,109,189)),
        "Distort":((31,33,63),(124,115,181)), "Split":((41,18,53),(139,81,179)),
        "Party":((43,21,55),(199,78,144)), "Celebrate":((46,19,49),(205,108,125)),
        "Stylize":((25,23,66),(115,90,174)), "Cinema":((12,24,42),(87,126,160)),
    }
    h=int.from_bytes(hashlib.sha256(eid.encode()).digest()[:4],"little")
    a,b=families.get(category,((19,34,56),(91,140,161)))
    if n:
        a,b=(53,17,37),(222,108,99)
    # Deterministic crop/background variation, not a fabricated subject.
    tint=(h%5-2)*6;a=np.array(a,float);b=np.array(b,float)+np.array([tint,-tint*.45,tint*.3])
    x,y=np.meshgrid(np.linspace(0.,1.,N),np.linspace(0.,1.,N))
    f=np.clip(.12+x*.42+y*.35,.02,.94);cx=.22+.14*(h%3) if not n else .76
    light=np.exp(-((x-cx)**2+(y-.31)**2)/.075)
    rgb=a[None,None,:]*(1-f[:,:,None])+b[None,None,:]*f[:,:,None]+light[:,:,None]*np.array((29.,31.,37.))
    bg=Image.fromarray(np.uint8(np.clip(rgb,0,255))).convert("RGBA")
    halo=Image.new("RGBA",(N,N));d=ImageDraw.Draw(halo);rng=random.Random(h+n)
    for j in range(4):
        xx=rng.uniform(.02,.98);yy=rng.uniform(.07,.95);r=rng.uniform(.055,.13)
        d.ellipse(((xx-r)*N,(yy-r)*N,(xx+r)*N,(yy+r)*N),fill=(225,216,245,32+j*7))
    bg=Image.alpha_composite(bg,halo.filter(ImageFilter.GaussianBlur(N*.045)))
    if eid=="capcraft.star-glints":
        # Bright practical studio lamps supply real highlight regions for the
        # diffraction shader; movement comes only from the native effect.
        lamps=Image.new("RGBA",(N,N));ld=ImageDraw.Draw(lamps)
        for cx,cy,r in ((.07,.15,.10),(.12,.40,.085),(.91,.17,.10),(.90,.45,.11),(.07,.69,.07),(.88,.78,.075)):
            ld.ellipse(((cx-r)*N,(cy-r)*N,(cx+r)*N,(cy+r)*N),fill=(255,246,218,255))
        bg=Image.alpha_composite(bg,lamps.filter(ImageFilter.GaussianBlur(N*.007)))
    if screen:bg=Image.new("RGBA",(N,N),screen)
    # These two shaders are defined on an existing alpha cutout.
    transparent=eid in {"capcraft.outline","capcraft.feather-edge"}
    if transparent:bg=Image.new("RGBA",(N,N))
    crop=492+(h%4)*28 if not n else 450+(h%3)*35
    p=p.crop((0,0,430,crop))
    if bool(h%2)^bool(n):p=ImageOps.mirror(p)
    scale=N/p.height*(1.02+(h%3)*.02)
    p=p.resize((round(p.width*scale),round(p.height*scale)),Image.Resampling.LANCZOS)
    x0=(N-p.width)//2+int(N*((h%3-1)*.055));y0=int(N*.012)
    bg.alpha_composite(p,(x0,y0))
    return bg.resize((sz,sz),Image.Resampling.LANCZOS)

def body_art(root,sz,eid,label):
    """Photo-based semantic body preview, not a run of the runtime mask model.
    Uses the exact precomputed photo alpha and original studio graphic layers."""
    import math,random
    from PIL import ImageEnhance,ImageChops,ImageFilter,ImageOps
    from io import BytesIO
    N=sz*3;h=int.from_bytes(hashlib.sha256(eid.encode()).digest()[:4],"little")
    rng=random.Random(h);low=label.lower()
    raw=(root/PHOTO).read_bytes();assert hashlib.sha256(raw).hexdigest()==PHOTO_HASH
    p=Image.open(BytesIO(raw)).convert("RGBA");p=p.crop((0,0,430,492+(h%4)*28))
    if h%2:p=ImageOps.mirror(p)
    scale=N/p.height*(1.02+(h%3)*.02);p=p.resize((round(p.width*scale),round(p.height*scale)),Image.Resampling.LANCZOS)
    cut=Image.new("RGBA",(N,N));cut.alpha_composite(p,((N-p.width)//2+int(N*((h%3-1)*.055)),int(N*.012)))
    mask=cut.getchannel("A")
    # Category-specific background, with an original abstract studio design.
    palettes=[((15,29,62),(80,137,186)),((42,18,59),(156,75,172)),((50,26,37),(190,116,74)),((9,41,42),(58,153,134))]
    if "ember" in low or "velvet" in low or "aura" in low:pair=palettes[2]
    elif "aurora" in low:pair=palettes[3]
    elif "neon" in low or "trippy" in low or "glow lines" in low:pair=palettes[1]
    else:pair=palettes[h%len(palettes)]
    x,y=np.meshgrid(np.linspace(0,1,N),np.linspace(0,1,N))
    a,b=np.array(pair[0],float),np.array(pair[1],float)
    f=np.clip(.15+x*.4+y*.25,0.,1.)
    rgb=a+(b-a)*f[:,:,None]+np.exp(-((x-.2)**2+(y-.28)**2)/.05)[:,:,None]*np.array((24,35,42))
    bg=Image.fromarray(np.uint8(np.clip(rgb,0,255))).convert("RGBA")
    design=Image.new("RGBA",(N,N));d=ImageDraw.Draw(design)
    if "background" in low or "focus" in low or "dream" in low:
        for i in range(15):
            cx=rng.uniform(.02,.98);cy=rng.uniform(.02,.98);r=rng.uniform(.03,.09)
            d.ellipse(((cx-r)*N,(cy-r)*N,(cx+r)*N,(cy+r)*N),fill=(235,219,242,rng.randrange(32,115)))
        if "swing" in low:
            for i in range(7):d.line((i*N*.26-.5*N,0,i*N*.26+.55*N,N),fill=(151,217,244,110),width=12)
        bg=Image.alpha_composite(bg,design.filter(ImageFilter.GaussianBlur(N*.026 if "focus" not in low else N*.012)))
    elif "pop" in low:
        for i in range(7):d.rectangle((i*N*.18,0,i*N*.18+N*.08,N),fill=(220,220,220,45))
        bg=ImageOps.grayscale(Image.alpha_composite(bg,design)).convert("RGBA")
    elif "spot" in low:
        d.ellipse((N*.15,N*.04,N*.85,N*.89),fill=(255,239,211,130));bg=Image.alpha_composite(ImageEnhance.Brightness(bg).enhance(.36),design.filter(ImageFilter.GaussianBlur(N*.055)))
    elif "trippy" in low:
        for i in range(8):d.arc((N*.05+i*N*.035,N*.05+i*N*.035,N*.95-i*N*.035,N*.95-i*N*.035),0,359,fill=((60+i*24)%255,(210-i*17)%255,(80+i*29)%255,180),width=9)
        bg=Image.alpha_composite(bg,design)
    elif "glitch" in low:
        for i in range(24):
            xx=rng.randrange(N);yy=rng.randrange(N);ww=rng.randrange(9,88);hh=rng.randrange(3,27)
            d.rectangle((xx,yy,min(N,xx+ww),min(N,yy+hh)),fill=[(68,208,248,110),(242,78,151,145),(120,74,240,135)][i%3])
        bg=Image.alpha_composite(bg,design)
    elif "comic" in low:
        bg=Image.new("RGBA",(N,N),(224,182,121,255))
        for yy in range(0,N,12):
            for xx in range(0,N,12):d.ellipse((xx,yy,xx+3,yy+3),fill=(67,44,44,110))
        bg=Image.alpha_composite(bg,design)
        poster=ImageOps.posterize(cut.convert("RGB"),3).convert("RGBA");poster.putalpha(mask);cut=poster
    elif "ember" in low:
        for i in range(32):
            xx=rng.randrange(N);yy=rng.randrange(N);r=rng.randrange(2,7)
            d.ellipse((xx-r,yy-r,xx+r,yy+r),fill=(255,173+r*8,58,150))
        bg=Image.alpha_composite(bg,design)
    elif "velvet" in low:
        d.line((0,N*.23,N,N*.55),fill=(255,205,119,140),width=25)
        bg=Image.alpha_composite(bg,design.filter(ImageFilter.GaussianBlur(12)))
    elif "aurora" in low:
        for i in range(3):
            pts=[(j*N/50,N*(.23+i*.16+.12*math.sin(j*.23+i))) for j in range(51)]
            d.line(pts,fill=(65,248,185,115),width=19)
        bg=Image.alpha_composite(bg,design.filter(ImageFilter.GaussianBlur(6)))
    elif "velocity" in low:
        for i in range(18):
            a=i*math.pi/9;d.line((N*.50+N*.25*math.cos(a),N*.48+N*.25*math.sin(a),N*.5+N*.79*math.cos(a),N*.48+N*.79*math.sin(a)),fill=(255,207,103,150),width=4)
        bg=Image.alpha_composite(bg,design)
    elif "prism" in low:
        for i in range(8):d.rectangle((i*N/8,0,i*N/8+N*.045,N),fill=(145,179,249,85))
        bg=Image.alpha_composite(bg,design)
    if "neon" in low or "aura" in low or "lines" in low or "ember" in low or "velvet" in low or "aurora" in low or "velocity" in low or "prism" in low or "phantom" in low:
        width=19 if "aura" in low else 9 if "lines" in low else 13
        outer=mask.filter(ImageFilter.MaxFilter(width));rim=ImageChops.subtract(outer,mask)
        color=(255,187,74) if any(q in low for q in ("aura","ember","velvet","velocity")) else (70,231,255) if any(q in low for q in ("neon","phantom")) else (83,254,188) if "aurora" in low else (247,102,230)
        glow=Image.new("RGBA",(N,N),color+(0,));glow.putalpha(rim.filter(ImageFilter.GaussianBlur(5)));bg=Image.alpha_composite(bg,glow)
        sharp=Image.new("RGBA",(N,N),color+(0,));sharp.putalpha(rim.point(lambda v:int(v*.65)));bg=Image.alpha_composite(bg,sharp)
    if "mosaic" in low:
        pix=cut.resize((18,18),Image.Resampling.BILINEAR).resize((N,N),Image.Resampling.NEAREST);pix.putalpha(mask);cut=pix
    elif "gaussian" in low:
        cut=cut.filter(ImageFilter.GaussianBlur(N*.022))
    elif "phantom" in low:
        gray=ImageOps.grayscale(cut).convert("RGBA");gray.putalpha(mask);cut=gray
    return Image.alpha_composite(bg,cut).convert("RGB").resize((sz,sz),Image.Resampling.LANCZOS)

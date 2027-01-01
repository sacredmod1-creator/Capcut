#!/usr/bin/env python3
"""EmoCut Community: media-free, authenticated style template registry."""
# SPDX-License-Identifier: AGPL-3.0-or-later
import re, argparse, collections, hashlib, hmac, json, os, secrets, sqlite3, threading, time, uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlsplit, parse_qs

LIMIT=32768
EFFECTS={"none","capcraft.beat-punch","capcraft.perspective-swing","capcraft.embers","capcraft.directional-streak","concat.vignette","capcraft.pulse-ring","capcraft.speed-rays","capcraft.anamorphic-flare","capcraft.crystal-bokeh","capcraft.aurora-veil","capcraft.echo-fan"}
TRANSITIONS={"none","capcraft.flash-zoom","concat.blur-dissolve","concat.light-leak-flash","concat.fade-black","concat.zoom-transition","concat.dissolve"}
CATEGORIES={"Beat","Cinematic","Motion"}
def exact(obj, keys):
    if type(obj) is not dict or set(obj)!=set(keys): raise ValueError("Unexpected fields")
def label(value,limit):
    if type(value) is not str or not value.strip() or len(value.encode("utf-16-le"))//2>limit or any(ord(c)<32 or ord(c)==127 or 0x202a<=ord(c)<=0x202e or 0x2066<=ord(c)<=0x2069 for c in value): raise ValueError("Invalid text")
    return value.strip()
def integer(v,low,high):
    if type(v) is not int or not low<=v<=high: raise ValueError("Invalid number")
SLOT_EFFECTS=EFFECTS|{
    "capcraft.accordion-bend","capcraft.acrylic-liquid-edges","capcraft.adaptive-contrast-breathe","capcraft.amber-silver-film","capcraft.analog-cream","capcraft.analog-dust-flicker",
    "capcraft.analog-projector","capcraft.analog-rgb-roller","capcraft.anamorphic-bars","capcraft.anamorphic-flare","capcraft.anamorphic-focus","capcraft.anamorphic-shear",
    "capcraft.angel-dust","capcraft.animated-halftone-grid","capcraft.aurora-horizon","capcraft.aurora-spectrum-fog","capcraft.aurora-veil","capcraft.autumn-leaves",
    "capcraft.autumnal-amber","capcraft.background-swing-plane","capcraft.barrel-edge-bloom","capcraft.beat-color-stamp","capcraft.beat-dolly","capcraft.beat-echo-outline",
    "capcraft.beat-gold-curtain","capcraft.beat-iris-vignette","capcraft.beat-lens-squeeze","capcraft.beat-mirror-crash","capcraft.beat-orbit-zoom","capcraft.beat-punch",
    "capcraft.beat-shard-burst","capcraft.beat-snap-turn","capcraft.beat-tunnel-pulse","capcraft.berry","capcraft.blink","capcraft.blockbuster",
    "capcraft.blue-hour","capcraft.blue-hue-isolation","capcraft.blur-in","capcraft.blur-out","capcraft.bubble-lens","capcraft.bubbles",
    "capcraft.butterfly-drift","capcraft.cafe-amber","capcraft.carousel-panels","capcraft.cel-pulse-outline","capcraft.channel-tiles","capcraft.cherry-blossom",
    "capcraft.cherry-chrome","capcraft.chroma-pixel-crease","capcraft.chromatic-shear","capcraft.chrome-tunnel-sweep","capcraft.cinema-rain-reflection","capcraft.cinematic-highlight-shoulder",
    "capcraft.cinematic-prism-curtain","capcraft.city-lights","capcraft.clean-porcelain-mono","capcraft.close-down","capcraft.cold-future","capcraft.color-neg-edge",
    "capcraft.comic-ink","capcraft.comic-panel","capcraft.confetti","capcraft.contour-isoline-trace","capcraft.copper-dawn","capcraft.copper-relief",
    "capcraft.corner-flash","capcraft.corner-gradient-compass","capcraft.corner-mosaic","capcraft.cross-split","capcraft.cross-split-mirror","capcraft.cross-star-diffusion",
    "capcraft.crt","capcraft.crt-bend","capcraft.crumpled-paper","capcraft.crystal-bokeh","capcraft.cube-viewport","capcraft.cyan-laser-ribbons",
    "capcraft.cyanotype","capcraft.cylinder-roll","capcraft.datamosh-cells","capcraft.deep-blue-night","capcraft.deep-sea-bubbles","capcraft.desert",
    "capcraft.diagonal-drift-echo","capcraft.diamond-rain-prism","capcraft.diamond-warp","capcraft.diamond-zoom","capcraft.digital-bitplane-scan","capcraft.directional-streak",
    "capcraft.disco-lights","capcraft.double-exposure","capcraft.dreamy","capcraft.drifting-frost-glass","capcraft.dual-axis-punch","capcraft.dust-motes",
    "capcraft.echo-fan","capcraft.echo-negative-ring","capcraft.echo-zoom-stack","capcraft.edge-prism-scanner","capcraft.elastic-punch","capcraft.elastic-segment-track",
    "capcraft.electric-grid","capcraft.embers","capcraft.engraved-halftone-lines","capcraft.engraved-lines","capcraft.etch-hatch","capcraft.fabric-silk-folds",
    "capcraft.facet-glass","capcraft.fade-in","capcraft.fade-out","capcraft.festival-pop","capcraft.figure-eight-camera-route","capcraft.film-chemistry-bloom",
    "capcraft.film-gate","capcraft.film-perf","capcraft.firefly-garden","capcraft.flash","capcraft.flash-in","capcraft.flash-out",
    "capcraft.floating-diamond","capcraft.floating-lotus","capcraft.fluted-glass","capcraft.focal-tilt-strips","capcraft.focus-band","capcraft.focus-rack",
    "capcraft.folded-card","capcraft.folded-glass-slide","capcraft.folding-fan","capcraft.forest","capcraft.fractal-ridge-texture","capcraft.frame-stack",
    "capcraft.fresh-air","capcraft.fresnel-orbit-lens","capcraft.glare-rose-cross","capcraft.glass-bricks","capcraft.glitch","capcraft.glitch-analog-latch",
    "capcraft.glitch-checker-collapse","capcraft.glitch-packet-cascade","capcraft.glowing-orbs","capcraft.gold-dust-vortex","capcraft.gold-hue-isolation","capcraft.golden-noir",
    "capcraft.gouache-paper","capcraft.grain-sweep","capcraft.graphite-sketch","capcraft.halation-ring","capcraft.hearts","capcraft.heat-haze",
    "capcraft.hex-bokeh","capcraft.highlight-halo-roll","capcraft.hollow-panel-constellation","capcraft.holo-ribbon","capcraft.hologram-scan","capcraft.holographic-mesh-fold",
    "capcraft.honey-film","capcraft.honeycomb-rotation-relay","capcraft.ice-crystals","capcraft.impact-jolt","capcraft.indie","capcraft.ink",
    "capcraft.ink-wash-tide","capcraft.instant-print","capcraft.interlace-break","capcraft.invert","capcraft.inward-shutter-curtain","capcraft.iris-in",
    "capcraft.iris-out","capcraft.iris-silver","capcraft.ivory-lift","capcraft.jade-matte-film","capcraft.kaleidoscope","capcraft.lagoon-glass",
    "capcraft.lantern-paper","capcraft.lantern-sparks","capcraft.latte","capcraft.lens-dew","capcraft.lens-iris-bokeh","capcraft.lens-spin-smear",
    "capcraft.lenticular-gold-flare","capcraft.letterbox","capcraft.light-leak","capcraft.light-sweep","capcraft.light-vortex","capcraft.lightning-field",
    "capcraft.linear-repeat-strip","capcraft.linen-print","capcraft.liquid-metal","capcraft.liquid-pigment-flow","capcraft.liquid-swirl","capcraft.long-exposure-rays",
    "capcraft.luma-shadow-cast","capcraft.macro-loupe","capcraft.magnetic-ribbon-twist","capcraft.magnifier-wave-pass","capcraft.meteor-rain","capcraft.microlens-grid",
    "capcraft.midnight-indigo","capcraft.mint-editorial","capcraft.mirror","capcraft.mirror-shutter","capcraft.mirror-tube","capcraft.mist-drift",
    "capcraft.monochrome-infrared","capcraft.moon-gobo","capcraft.moonlight","capcraft.mosaic-stained-glass","capcraft.moving-cloudlight","capcraft.moving-crosshatch",
    "capcraft.moving-prism-light","capcraft.moving-spark-curtain","capcraft.negative-chromatic-echo","capcraft.negative-pixels","capcraft.negative-pulse","capcraft.neon-chalk-trace",
    "capcraft.neon-confetti","capcraft.neon-edge-spectrum","capcraft.neon-edges","capcraft.neon-night","capcraft.neon-orbit","capcraft.neon-outline-pulse",
    "capcraft.newsprint-contrast","capcraft.night-drive","capcraft.night-vision-scope","capcraft.ocean-afterglow","capcraft.ocean-foam","capcraft.offset-lattice-array",
    "capcraft.old-film","capcraft.open-up","capcraft.orbit-focus","capcraft.orbit-lantern","capcraft.orbital-clone-array","capcraft.oscilloscope",
    "capcraft.packet-freeze","capcraft.panorama-perspective-view","capcraft.panorama-sphere-reorient","capcraft.paper","capcraft.paper-collage-rip","capcraft.paper-cut",
    "capcraft.paper-fold","capcraft.parallax-card-zoom","capcraft.party-confetti-rings","capcraft.pastel","capcraft.pastel-chalk","capcraft.pendulum-lens",
    "capcraft.perspective-bounce","capcraft.perspective-page-curl","capcraft.perspective-swing","capcraft.petal-ribbon","capcraft.petal-spin-macro","capcraft.phosphor-mask",
    "capcraft.photo-contact-sheet","capcraft.pinch-bulge-lens","capcraft.pixel-drop","capcraft.pixel-ribbon-swipe","capcraft.pixel-sort-ribbons","capcraft.pointillist",
    "capcraft.polar-canvas-unwrap","capcraft.polarized-glass","capcraft.porcelain","capcraft.portrait-poster-tiles","capcraft.prism-dolly","capcraft.prism-gyroscope",
    "capcraft.prism-lens-smear","capcraft.prism-rainbow-halo","capcraft.prism-scan","capcraft.prismatic-halo","capcraft.prismatic-inset-panels","capcraft.procedural-checker-weave",
    "capcraft.procedural-grid-overlay","capcraft.procedural-starfield-flight","capcraft.pulse","capcraft.pulse-ring","capcraft.radial-repeat-sector","capcraft.radial-shake-surround",
    "capcraft.radial-shutter","capcraft.rain","capcraft.rain-window-rivulets","capcraft.rainbow","capcraft.rainbow-glitter-drift","capcraft.rainbow-oil-film",
    "capcraft.rainbow-prism-slice","capcraft.rainbow-sunburst","capcraft.raster-fold","capcraft.receding-floor","capcraft.rectilinear-dewarp","capcraft.red-hue-isolation",
    "capcraft.retro-pixel-grid","capcraft.rgb-fault","capcraft.ribbon-wrap","capcraft.ripple-fold","capcraft.risograph","capcraft.rolling-scan",
    "capcraft.rolling-shutter","capcraft.rose-confetti","capcraft.rose-light-leak","capcraft.rose-matte","capcraft.rosewood-editorial","capcraft.rubber-frame",
    "capcraft.ruby-night","capcraft.sakura-petal-shadows","capcraft.satin-diffusion","capcraft.satin-ribbon-bloom","capcraft.scope-overlay","capcraft.scramble-strips",
    "capcraft.screen-tear","capcraft.seaside","capcraft.selective-hue-pop","capcraft.sequin-rain","capcraft.shadow-accent","capcraft.shadow-echo-frame",
    "capcraft.shake","capcraft.shake-impact-recoil","capcraft.shake-side-wobble","capcraft.shooting-stars","capcraft.shutter-trail","capcraft.shutter-vector-blur",
    "capcraft.signal-broken-mirror","capcraft.signal-lock","capcraft.signal-matrix","capcraft.signal-ripple-tear","capcraft.signal-snow","capcraft.silk-wave",
    "capcraft.silver-noir-crisp","capcraft.silver-rain","capcraft.sine-ribbon-parade","capcraft.sliced-mirror","capcraft.snow","capcraft.snow-glass-swirl",
    "capcraft.soft-day","capcraft.soft-glare-sweep","capcraft.soft-gold-haze","capcraft.soft-luma-contour","capcraft.soft-mono","capcraft.solar-spectrum",
    "capcraft.solar-trace","capcraft.spectral-gobo-dance","capcraft.spectrum-diffusion","capcraft.speed-rays","capcraft.spiral-zoom","capcraft.split-diopter",
    "capcraft.split-screen","capcraft.split-toned-coral","capcraft.spotlight","capcraft.spring-leaf","capcraft.spring-roll","capcraft.stage-spotlight-pair",
    "capcraft.stained-pigment","capcraft.star-glints","capcraft.starlight-edge-refraction","capcraft.step-panels","capcraft.storm-bolt","capcraft.storm-cloud",
    "capcraft.streak-gold-dust","capcraft.streaking-star","capcraft.streetlamp","capcraft.subject-mosaic-grid","capcraft.sugar-stars","capcraft.summer-98",
    "capcraft.sunbeam-dust","capcraft.sunset-glow","capcraft.sunset-slat","capcraft.super16-splice","capcraft.sweeping-gold-curves","capcraft.swing",
    "capcraft.switchback-spatial-trail","capcraft.teal-orange-soft","capcraft.teal-rose-editorial","capcraft.thermal-palette","capcraft.thriller","capcraft.tile-reveal",
    "capcraft.tilt-miniature","capcraft.tracking-rgb-separation","capcraft.triad-triptych","capcraft.twin-portal","capcraft.twinkle","capcraft.velocity-bend",
    "capcraft.velocity-tilt","capcraft.velocity-whip-smear","capcraft.velvet","capcraft.velvet-plum","capcraft.vhs","capcraft.vhs-color-bleed",
    "capcraft.vhs-head-switch","capcraft.vhs-tracking","capcraft.vintage-faded-print","capcraft.vintage-film-jam","capcraft.violet-leak","capcraft.volumetric-fog-bands",
    "capcraft.voronoi-glass-etude","capcraft.water-caustic-dance","capcraft.watercolor-wash","capcraft.wave","capcraft.western","capcraft.white-orchid",
    "capcraft.windblown-grass","capcraft.window-caustics","capcraft.woodcut-print","capcraft.zoom-away","capcraft.zoom-in","capcraft.zoom-out",
    "capcraft.zoom-prism-diamond","capcraft.zoom-smear","concat.autumn","concat.bleach-bypass","concat.bloom-pulse","concat.bronze",
    "concat.chromatic-aberration","concat.classic-chrome","concat.clean","concat.cloudless-sky","concat.contrast-pop","concat.cool",
    "concat.cool-blue","concat.corona","concat.cyberpunk","concat.daydream","concat.delicious","concat.digicam",
    "concat.dreamy","concat.fair","concat.falling-dust","concat.film","concat.film-grain","concat.fisheye",
    "concat.fresh","concat.gaussian-blur","concat.glow","concat.golden-hour","concat.halation","concat.halftone",
    "concat.high-contrast-mono","concat.ivory","concat.lagoon","concat.landscape-pop","concat.marquee","concat.matcha",
    "concat.midnight","concat.milk","concat.mono","concat.moody","concat.motion-blur","concat.natural",
    "concat.neon","concat.night","concat.noir","concat.peach","concat.pink-fuzz","concat.pixelate",
    "concat.polaroid","concat.posterize","concat.rain","concat.retro-70s","concat.retro-cartoon","concat.rosy",
    "concat.sage","concat.sci-fi","concat.silver","concat.soft-light","concat.spooky","concat.super-8",
    "concat.teal-orange","concat.tropical","concat.umber","concat.vaporwave","concat.vhs","concat.vibrance",
    "concat.vignette","concat.vintage","concat.vivid","concat.warm","concat.winter-cool","concat.zoom-blur",
}
SLOT_TRANSITIONS=TRANSITIONS|{
    "capcraft.beat-card-snap","capcraft.beat-neon-trace","capcraft.beat-panels-punch","capcraft.beat-photo-stack","capcraft.beat-split-glass","capcraft.beat-tilt-slam",
    "capcraft.blinds","capcraft.brush-curtain","capcraft.camera-shake","capcraft.checker-flip","capcraft.cross-split-cut","capcraft.diagonal-slice",
    "capcraft.diamond","capcraft.diamond-zoom-cut","capcraft.doors","capcraft.exposure-negative-cut","capcraft.fade-black","capcraft.fade-white",
    "capcraft.filmstrip-scroll","capcraft.flash-zoom","capcraft.focus-pull-cut","capcraft.glare-band-cut","capcraft.heart","capcraft.kaleido-fold-cut",
    "capcraft.letterbox-cut","capcraft.luma-dissolve","capcraft.mosaic-reveal","capcraft.orbit-gate-cut","capcraft.overlap-envelope","capcraft.page-peel",
    "capcraft.petal-reveal-cut","capcraft.prismatic-fold-reveal","capcraft.prismatic-shift","capcraft.pull-in","capcraft.pulse-exposure","capcraft.rgb-prism-cut",
    "capcraft.ribbon-curtain-cut","capcraft.ring-prism-cut","capcraft.ripple","capcraft.roll","capcraft.rose-leak-dissolve","capcraft.scanline-rush-cut",
    "capcraft.shutter-slice","capcraft.slow-negative-dissolve","capcraft.soft-focus-swap","capcraft.soft-mix","capcraft.solar-luma-cut","capcraft.spiral-gate",
    "capcraft.split","capcraft.squeeze","capcraft.star","capcraft.star-shutter-reveal","capcraft.swing-cut","capcraft.tile-ribbon-cut",
    "capcraft.tilt-shutter-merge","capcraft.tunnel-recede","capcraft.water-drop-reveal","capcraft.wave-cut","capcraft.whip-motion-blur-cut","concat.blur-dissolve",
    "concat.clock-wipe","concat.cube","concat.dissolve","concat.fade-black","concat.fade-white","concat.film-burn",
    "concat.glitch-transition","concat.glitch-warp","concat.iris","concat.light-leak-flash","concat.light-leak-transition","concat.linear-wipe",
    "concat.push","concat.rgb-split-wipe","concat.shape-wipe","concat.slide","concat.spin","concat.swirl",
    "concat.whip-pan","concat.zoom-blur-transition","concat.zoom-transition",
}
BOUNDS=[(50000,8000000),(-3000000,3000000),(-3000000,3000000),(-180000000,180000000),(100000,10000000),(100000,10000000),(0,1000000)]
PROPS=["scale","offsetX","offsetY","rotation","opacity"]
def knob_params(v):
    if type(v) is not dict or len(v)>16:raise ValueError("Invalid params")
    for k,n in v.items():
        if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]{0,31}",k) or k.lower() in {"path","url","file","source","name","media","font","script","command"}:raise ValueError("Invalid param")
        integer(n,-10000000000,10000000000)
def slots_recipe(t):
    exact(t,["schema","title","author","description","category","width","height","fps","slots","cover"])
    integer(t["schema"],2,2)
    for k,n in [("title",64),("author",48),("description",240)]:t[k]=label(t[k],n)
    if t["category"] not in CATEGORIES:raise ValueError("Invalid category")
    for k in ("width","height"):
        integer(t[k],64,2160)
        if t[k]%2:raise ValueError("Invalid dimension")
    integer(t["fps"],15,60)
    if t["cover"] is not None and (type(t["cover"]) is not str or not re.fullmatch(r"[A-Za-z0-9+/]{24576}",t["cover"])):raise ValueError("Invalid public cover")
    if type(t["slots"]) is not list or not 1<=len(t["slots"])<=16:raise ValueError("Invalid slots")
    total=0
    for i,s in enumerate(t["slots"]):
        exact(s,["duration_us","transform","effects","transition","keys","flip_h","flip_v","speed"])
        integer(s["duration_us"],100000,30000000);total+=s["duration_us"]
        integer(s["speed"],62500,16000000)
        if type(s["flip_h"]) is not bool or type(s["flip_v"]) is not bool:raise ValueError("Invalid flip")
        if type(s["transform"]) is not list or len(s["transform"])!=7:raise ValueError("Invalid transform")
        for n,(a,b) in zip(s["transform"],BOUNDS):integer(n,a,b)
        if type(s["effects"]) is not list or len(s["effects"])>8:raise ValueError("Invalid effects")
        for e in s["effects"]:
            exact(e,["id","params","enabled"])
            if e["id"] not in SLOT_EFFECTS-{"none"} or type(e["enabled"]) is not bool:raise ValueError("Unsupported effect")
            knob_params(e["params"])
        if s["transition"] is not None:
            e=s["transition"];exact(e,["id","duration_us","params"])
            if i==0 or e["id"] not in SLOT_TRANSITIONS-{"none"}:raise ValueError("Invalid transition")
            integer(e["duration_us"],1,min(s["duration_us"],t["slots"][i-1]["duration_us"]));knob_params(e["params"])
        if type(s["keys"]) is not list or len(s["keys"])>32:raise ValueError("Invalid keys")
        for k in s["keys"]:
            exact(k,["property","at","value","ease"]);j=PROPS.index(k["property"])
            integer(k["at"],0,1000000);integer(k["value"],*BOUNDS[6 if j==4 else j])
            if type(k["ease"]) is not list or len(k["ease"])!=4:raise ValueError("Invalid ease")
            for n in k["ease"]:integer(n,0,1000000)
    if total>180000000:raise ValueError("Too long")
    return t
def validate(t):
    if type(t) is dict and t.get("schema")==2:return slots_recipe(t)
    exact(t,["schema","title","author","description","category","shots"])
    integer(t["schema"],1,1)
    for k,n in [("title",64),("author",48),("description",240)]: t[k]=label(t[k],n)
    if t["category"] not in CATEGORIES: raise ValueError("Invalid category")
    if type(t["shots"]) is not list or not 1<=len(t["shots"])<=8: raise ValueError("Use 1-8 shots")
    for s in t["shots"]:
        exact(s,["effect","strength","bpm","transition","transition_ms"])
        if s["effect"] not in EFFECTS or s["transition"] not in TRANSITIONS: raise ValueError("Unsupported preset")
        integer(s["strength"],10,100);integer(s["bpm"],60,180);integer(s["transition_ms"],100,500)
    return t
def strict_json(data):
    def pairs(items):
        d={}
        for k,v in items:
            if k in d: raise ValueError("Duplicate field")
            d[k]=v
        return d
    return json.loads(data,object_pairs_hook=pairs,parse_constant=lambda _: (_ for _ in ()).throw(ValueError("Invalid JSON")))
class Registry(ThreadingHTTPServer):
    daemon_threads=True
    def __init__(self, addr, database, token, admin, open_signup=False):
        self.db=database;self.token=token;self.admin=admin;self.open_signup=open_signup
        self.lock=threading.Lock();self.recent=collections.OrderedDict()
        with sqlite3.connect(self.db) as c:
            c.executescript("PRAGMA journal_mode=WAL; CREATE TABLE IF NOT EXISTS templates(id TEXT PRIMARY KEY,created INTEGER NOT NULL,recipe TEXT NOT NULL); CREATE TABLE IF NOT EXISTS reports(id INTEGER PRIMARY KEY,template TEXT NOT NULL,reason TEXT NOT NULL,created INTEGER NOT NULL); CREATE TABLE IF NOT EXISTS publishers(id TEXT PRIMARY KEY,digest TEXT UNIQUE NOT NULL,created INTEGER NOT NULL);")
        super().__init__(addr,Handler)
    def limit(self,ip,kind,maximum):
        now=time.monotonic();key=(ip,kind)
        with self.lock:
            q=self.recent.setdefault(key,collections.deque());self.recent.move_to_end(key)
            while q and q[0]<now-60:q.popleft()
            if len(q)>=maximum:return False
            q.append(now)
            while len(self.recent)>4096:self.recent.popitem(last=False)
            return True
class Handler(BaseHTTPRequestHandler):
    server_version="EmoCutCommunity/1"
    def log_message(self,*args): pass # no bearer tokens, body, aliases or IP in app logs
    def response(self,status,obj):
        data=json.dumps(obj,ensure_ascii=False,separators=(",",":")).encode()
        self.send_response(status);self.send_header("Content-Type","application/json; charset=utf-8")
        self.send_header("Content-Length",str(len(data)));self.send_header("Cache-Control","no-store")
        self.send_header("X-Content-Type-Options","nosniff");self.end_headers();self.wfile.write(data)
    def fail(self,status,msg):self.response(status,{"error":msg})
    def publisher(self):
        supplied=self.headers.get("Authorization","")
        if not supplied.startswith("Bearer ") or not 31<=len(supplied)<=519:return None
        if self.server.token and hmac.compare_digest(supplied.encode(),("Bearer "+self.server.token).encode()):return "invite"
        digest=hashlib.sha256(supplied[7:].encode()).hexdigest()
        with sqlite3.connect(self.server.db) as c:
            row=c.execute("SELECT id FROM publishers WHERE digest=?",(digest,)).fetchone()
        return row[0] if row else None
    def auth(self,admin=False):
        if not admin:return self.publisher() is not None
        return bool(self.server.admin and hmac.compare_digest(self.headers.get("Authorization","").encode(),("Bearer "+self.server.admin).encode()))
    def body(self):
        if self.headers.get("Content-Type","").split(";")[0]!="application/json":raise ValueError("Expected JSON")
        n=int(self.headers.get("Content-Length","0"))
        if not 0<n<=LIMIT:raise ValueError("Body too large or empty")
        self.connection.settimeout(10)
        return strict_json(self.rfile.read(n).decode("utf-8"))
    def do_GET(self):
        if not self.server.limit(self.client_address[0],"read",120):return self.fail(429,"Rate limit")
        p=urlsplit(self.path)
        if p.path=="/health":return self.response(200,{"status":"ok","schema":1,"open_signup":self.server.open_signup})
        if p.path=="/v1/templates":
            q=parse_qs(p.query)
            if set(q)-{"category","limit","offset","schema"} or any(len(x)!=1 for x in q.values()):return self.fail(400,"Invalid query")
            cat=q.get("category",[""])[0]
            schema=q.get("schema",["1"])[0]
            if schema not in ("1","2"):return self.fail(400,"Invalid schema")
            if cat and cat not in CATEGORIES:return self.fail(400,"Invalid category")
            try: limit=int(q.get("limit",["10" if schema=="2" else "30"])[0]);offset=int(q.get("offset",["0"])[0])
            except ValueError:return self.fail(400,"Invalid pagination")
            if not 1<=limit<=(10 if schema=="2" else 50) or not 0<=offset<=10000:return self.fail(400,"Invalid pagination")
            with sqlite3.connect(self.server.db) as c:
                rows=c.execute("SELECT id,created,recipe FROM templates WHERE json_extract(recipe,'$.schema')=? ORDER BY created DESC,id DESC LIMIT ? OFFSET ?",(int(schema),limit+1,offset)).fetchall() if not cat else c.execute("SELECT id,created,recipe FROM templates WHERE json_extract(recipe,'$.schema')=? AND json_extract(recipe,'$.category')=? ORDER BY created DESC,id DESC LIMIT ? OFFSET ?",(int(schema),cat,limit+1,offset)).fetchall()
            return self.response(200,{"templates":[{"id":i,"created":created,"recipe":json.loads(recipe)} for i,created,recipe in rows[:limit]],"next_offset":offset+limit if len(rows)>limit else None})
        if p.path=="/v1/admin/reports":
            if not self.auth(True):return self.fail(403,"Admin token required")
            with sqlite3.connect(self.server.db) as c: rows=c.execute("SELECT id,template,reason,created FROM reports ORDER BY id DESC LIMIT 100").fetchall()
            return self.response(200,{"reports":[dict(zip(("id","template","reason","created"),r)) for r in rows]})
        return self.fail(404,"Not found")
    def do_POST(self):
        p=urlsplit(self.path).path
        if p=="/v1/publishers":
            if not self.server.open_signup:return self.fail(403,"Open publisher signup disabled")
            if not self.server.limit(self.client_address[0],"signup",4):return self.fail(429,"Rate limit")
            try: exact(self.body(),[])
            except (ValueError,TypeError,UnicodeError):return self.fail(400,"Invalid registration")
            token=secrets.token_urlsafe(32);digest=hashlib.sha256(token.encode()).hexdigest();i=uuid.uuid4().hex
            with sqlite3.connect(self.server.db) as c:
                if c.execute("SELECT count(*) FROM publishers").fetchone()[0]>=10000:return self.fail(507,"Publisher registry full")
                c.execute("INSERT INTO publishers VALUES(?,?,?)",(i,digest,int(time.time())))
            return self.response(201,{"publisher_id":i,"token":token})
        if p=="/v1/templates":
            publisher=self.publisher()
            if publisher is None:return self.fail(403,"Publisher credential required")
            if not self.server.limit(self.client_address[0],"publish",12) or not self.server.limit(publisher,"publisher",12):return self.fail(429,"Rate limit")
            try: t=validate(self.body())
            except (ValueError,TypeError,KeyError,UnicodeError,OverflowError):return self.fail(400,"Invalid template")
            i=uuid.uuid4().hex;created=int(time.time())
            with sqlite3.connect(self.server.db) as c:
                if c.execute("SELECT count(*) FROM templates").fetchone()[0]>=10000:return self.fail(507,"Registry is full")
                c.execute("INSERT INTO templates VALUES(?,?,?)",(i,created,json.dumps(t,ensure_ascii=False,separators=(",",":"))))
            return self.response(201,{"id":i,"created":created,"recipe":t})
        if p=="/v1/reports":
            if not self.server.limit(self.client_address[0],"report",6):return self.fail(429,"Rate limit")
            try:
                t=self.body();exact(t,["id","reason"]);i=label(t["id"],32);reason=label(t["reason"],240)
                with sqlite3.connect(self.server.db) as c:
                    if not c.execute("SELECT 1 FROM templates WHERE id=?",(i,)).fetchone():return self.fail(404,"Template not found")
                    if c.execute("SELECT count(*) FROM reports").fetchone()[0]>=10000:return self.fail(507,"Reports full")
                    c.execute("INSERT INTO reports(template,reason,created) VALUES(?,?,?)",(i,reason,int(time.time())))
                return self.response(201,{"status":"reported"})
            except (ValueError,TypeError,UnicodeError):return self.fail(400,"Invalid report")
        return self.fail(404,"Not found")
    def do_DELETE(self):
        p=urlsplit(self.path).path
        if not p.startswith(("/v1/templates/","/v1/admin/publishers/")):return self.fail(404,"Not found")
        if not self.auth(True):return self.fail(403,"Admin token required")
        if p.startswith("/v1/admin/publishers/"):
            with sqlite3.connect(self.server.db) as c:
                n=c.execute("DELETE FROM publishers WHERE id=?",(p.rsplit("/",1)[-1],)).rowcount
            return self.response(200,{"revoked":True}) if n else self.fail(404,"Publisher not found")
        i=p.rsplit("/",1)[-1]
        with sqlite3.connect(self.server.db) as c:
            n=c.execute("DELETE FROM templates WHERE id=?",(i,)).rowcount
            if n:c.execute("DELETE FROM reports WHERE template=?",(i,))
        return self.response(200,{"deleted":True}) if n else self.fail(404,"Template not found")
def main():
    p=argparse.ArgumentParser();p.add_argument("--bind",default="127.0.0.1");p.add_argument("--port",type=int,default=8787);p.add_argument("--db",default="templates.sqlite3");a=p.parse_args()
    token=os.environ.get("EMOCUT_PUBLISH_TOKEN","");admin=os.environ.get("EMOCUT_ADMIN_TOKEN","")
    if len(token)<24 or len(admin)<24 or token==admin:raise SystemExit("Set distinct publishing/admin tokens (24+ characters)")
    Registry((a.bind,a.port),a.db,token,admin,os.environ.get("EMOCUT_OPEN_SIGNUP")=="1").serve_forever()
if __name__=="__main__":main()

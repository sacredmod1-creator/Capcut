// SPDX-License-Identifier: AGPL-3.0-or-later
export const MAX_BODY = 32768;
export const EFFECTS = new Set(["none","capcraft.beat-punch","capcraft.perspective-swing","capcraft.embers","capcraft.directional-streak","concat.vignette","capcraft.pulse-ring","capcraft.speed-rays","capcraft.anamorphic-flare","capcraft.crystal-bokeh","capcraft.aurora-veil","capcraft.echo-fan"]);
export const TRANSITIONS = new Set(["none","capcraft.flash-zoom","concat.blur-dissolve","concat.light-leak-flash","concat.fade-black","concat.zoom-transition","concat.dissolve"]);
export const CATEGORIES = new Set(["Beat","Cinematic","Motion"]);

export function exact(v, keys){
    if(v===null || typeof v!=="object" || Array.isArray(v) || Object.keys(v).length!==keys.length || keys.some(k=>!Object.hasOwn(v,k))) throw Error("Unexpected fields");
}
export function label(v,max){
    if(typeof v!=="string" || !v.trim() || v.length>max || /[\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/.test(v)) throw Error("Invalid text");
    // Unpaired surrogates are ambiguous across Kotlin, Python, JSON, SQLite.
    if(!v.isWellFormed()) throw Error("Invalid Unicode");
    return v.trim();
}
function integer(v,min,max){
    if(!Number.isSafeInteger(v)||v<min||v>max)throw Error("Invalid integer");
    return v;
}
const slotEffects=new Set([...EFFECTS,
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
]);
const slotTransitions=new Set([...TRANSITIONS,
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
]);
const bounds=[[50000,8000000],[-3000000,3000000],[-3000000,3000000],[-180000000,180000000],[100000,10000000],[100000,10000000],[0,1000000]];
const props=["scale","offsetX","offsetY","rotation","opacity"];
function knobs(v){
    if(!v||typeof v!=="object"||Array.isArray(v)||Object.keys(v).length>16)throw Error("Invalid params");
    for(const [k,n] of Object.entries(v)){
        if(!/^[A-Za-z][A-Za-z0-9_]{0,31}$/.test(k)||["path","url","file","source","name","media","font","script","command"].includes(k.toLowerCase()))throw Error("Invalid param");
        integer(n,-10000000000,10000000000);
    }
}
function slotRecipe(t){
    exact(t,["schema","title","author","description","category","width","height","fps","slots","cover"]);
    integer(t.schema,2,2);if(!CATEGORIES.has(t.category))throw Error("Invalid category");
    for(const k of ["width","height"])if(integer(t[k],64,2160)%2)throw Error("Invalid dimension");
    integer(t.fps,15,60);if(t.cover!==null&&(typeof t.cover!=="string"||!(/^[A-Za-z0-9+/]{24576}$/).test(t.cover)))throw Error("Invalid cover");
    if(!Array.isArray(t.slots)||t.slots.length<1||t.slots.length>16)throw Error("Invalid slots");
    let total=0;
    for(const [i,s] of t.slots.entries()){
        exact(s,["duration_us","transform","effects","transition","keys","flip_h","flip_v","speed"]);
        total+=integer(s.duration_us,100000,30000000);integer(s.speed,62500,16000000);
        if(typeof s.flip_h!=="boolean"||typeof s.flip_v!=="boolean")throw Error("Invalid flip");
        if(!Array.isArray(s.transform)||s.transform.length!==7)throw Error("Invalid transform");
        s.transform.forEach((v,j)=>integer(v,...bounds[j]));
        if(!Array.isArray(s.effects)||s.effects.length>8)throw Error("Invalid effects");
        for(const e of s.effects){exact(e,["id","params","enabled"]);if(e.id==="none"||!slotEffects.has(e.id)||typeof e.enabled!=="boolean")throw Error("Unsupported effect");knobs(e.params);}
        if(s.transition!==null){const e=s.transition;exact(e,["id","duration_us","params"]);if(i===0||e.id==="none"||!slotTransitions.has(e.id))throw Error("Invalid transition");integer(e.duration_us,1,Math.min(s.duration_us,t.slots[i-1].duration_us));knobs(e.params);}
        if(!Array.isArray(s.keys)||s.keys.length>32)throw Error("Invalid keys");
        for(const k of s.keys){exact(k,["property","at","value","ease"]);const j=props.indexOf(k.property);if(j<0)throw Error("Invalid property");integer(k.at,0,1000000);integer(k.value,...bounds[j===4?6:j]);if(!Array.isArray(k.ease)||k.ease.length!==4)throw Error("Invalid ease");k.ease.forEach(v=>integer(v,0,1000000));}
    }
    if(total>180000000)throw Error("Too long");
    return {...t,title:label(t.title,64),author:label(t.author,48),description:label(t.description,240)};
}
export function validateRecipe(t){
    if(t?.schema===2)return slotRecipe(t);
    exact(t,["schema","title","author","description","category","shots"]);
    if(integer(t.schema,1,1)!==1 || !CATEGORIES.has(t.category)) throw Error("Invalid schema");
    if(!Array.isArray(t.shots)||t.shots.length<1||t.shots.length>8)throw Error("Use 1–8 shots");
    const shots=t.shots.map(s=>{
        exact(s,["effect","strength","bpm","transition","transition_ms"]);
        if(!EFFECTS.has(s.effect)||!TRANSITIONS.has(s.transition))throw Error("Unsupported preset");
        return{effect:s.effect,strength:integer(s.strength,10,100),bpm:integer(s.bpm,60,180),transition:s.transition,transition_ms:integer(s.transition_ms,100,500)};
    });
    return{schema:1,title:label(t.title,64),author:label(t.author,48),description:label(t.description,240),category:t.category,shots};
}

/** Strict bounded JSON parser; rejects duplicate keys, invalid escapes, non-integer
 * numbers, non-finite values and excessive nesting. No dynamic code evaluation. */
export function parseStrictJson(raw){
    let i=0;
    function ws(){while(i<raw.length&&/[\t\n\r ]/.test(raw[i]))i++;}
    function string(){
        if(raw[i]!=='"')throw Error("Expected string");
        const start=i++;
        while(i<raw.length){const c=raw[i++];if(c==='"')return JSON.parse(raw.slice(start,i));if(c==='\\'){if(i===raw.length)throw Error("Invalid escape");i++;}else if(c.charCodeAt(0)<32)throw Error("Invalid control");}
        throw Error("Unclosed string");
    }
    function value(depth){
        if(depth>12)throw Error("Too deep");
        ws();const c=raw[i];
        if(c==='"')return string();
        if(c==='{'){
            i++;ws();const out=Object.create(null);const keys=new Set();
            if(raw[i]==='}'){i++;return out;}
            while(true){ws();const k=string();if(keys.has(k))throw Error("Duplicate key");keys.add(k);ws();if(raw[i++]!==':')throw Error("Expected colon");out[k]=value(depth+1);ws();const sep=raw[i++];if(sep==='}')return out;if(sep!==',')throw Error("Expected comma");}
        }
        if(c==='['){i++;ws();const out=[];if(raw[i]===']'){i++;return out;}while(true){out.push(value(depth+1));ws();const sep=raw[i++];if(sep===']')return out;if(sep!==',')throw Error("Expected comma");}}
        for(const [word,v] of [["true",true],["false",false],["null",null]])if(raw.startsWith(word,i)){i+=word.length;return v;}
        const m=/^-?(?:0|[1-9]\d*)(?:\.\d+)?(?:[eE][+-]?\d+)?/.exec(raw.slice(i));
        if(!m)throw Error("Invalid value");
        i+=m[0].length;
        // Python backend rejects 1.0, 1e0, boolean as integer, and oversized numbers.
        if(!/^-?(?:0|[1-9]\d*)$/.test(m[0])||!Number.isSafeInteger(Number(m[0])))throw Error("Invalid integer");
        return Number(m[0]);
    }
    ws();const v=value(0);ws();if(i!==raw.length)throw Error("Trailing data");return v;
}

export async function readJson(request){
    if((request.headers.get("content-type")||"").split(";")[0].trim().toLowerCase()!=="application/json")throw Error("Expected JSON");
    const length=request.headers.get("content-length");
    if(length!==null&&(!/^\d+$/.test(length)||Number(length)<=0||Number(length)>MAX_BODY))throw Error("Body too large or empty");
    const reader=request.body?.getReader();if(!reader)throw Error("Empty body");
    const chunks=[];let total=0;
    try{
        while(true){const{done,value}=await reader.read();if(done)break;total+=value.length;if(total>MAX_BODY){await reader.cancel();throw Error("Body too large");}chunks.push(value);}
    }finally{reader.releaseLock();}
    if(total===0||(length!==null&&Number(length)!==total))throw Error("Body length mismatch");
    const bytes=new Uint8Array(total);let offset=0;for(const chunk of chunks){bytes.set(chunk,offset);offset+=chunk.length;}
    return parseStrictJson(new TextDecoder("utf-8",{fatal:true}).decode(bytes));
}

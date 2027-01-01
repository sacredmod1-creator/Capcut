// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.roundToLong

/** Creator timeline recipes contain no original media, filenames, IDs or paths.
 * All fractional engine values are encoded as millionths for portable strict JSON. */
object SlotTemplate {
    const val PREFIX = "emocut-slots:"
    const val MAX_BYTES = 32768
    private val slotEffects=TemplateCodec.effects.keys + setOf(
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
    )
    private val slotTransitions=TemplateCodec.transitions.keys + setOf(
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
    )
    private const val UNIT = 1_000_000.0
    private val transform = listOf("scale","offsetX","offsetY","rotation","stretchX","stretchY","opacity")
    private val bounds = listOf(0.05..8.0,-3.0..3.0,-3.0..3.0,-180.0..180.0,0.1..10.0,0.1..10.0,0.0..1.0)
    private val props = listOf("scale","offsetX","offsetY","rotation","opacity")
    private val forbiddenKeys = setOf("path","url","file","source","name","media","font","script","command")
    private fun exact(o:JSONObject,vararg ks:String){require(o.keys().asSequence().toSet()==ks.toSet()){"Unexpected template fields"}}
    private fun integer(v:Any?,minimum:Long,maximum:Long):Long{
        require(v is Int || v is Long){"Invalid integer"}
        return (v as Number).toLong().also{require(it in minimum..maximum){"Out of range"}}
    }
    private fun number(v:Any?,min:Double,max:Double):Long{
        val n=(v as? Number)?.toDouble()?:error("Invalid setting")
        require(n.isFinite()&&n in min..max){"Setting outside supported range"}
        return (n*UNIT).roundToLong()
    }
    private fun real(v:Any)= (v as Number).toDouble()/UNIT
    private fun text(o:JSONObject,k:String,max:Int):String{
        val s=o.opt(k) as? String?:error("Invalid label")
        require(s.isNotBlank()&&s.length<=max&&s.none{it.code<32||it.code==127||it.code in 0x202a..0x202e||it.code in 0x2066..0x2069}){"Invalid label"}
        return s.trim()
    }
    private fun params(o:JSONObject,encode:Boolean):JSONObject{
        require(o.length()<=16)
        return JSONObject().apply{o.keys().forEach{k->
            require(k.matches(Regex("[A-Za-z][A-Za-z0-9_]{0,31}"))&&k.lowercase() !in forbiddenKeys)
            put(k,if(encode)number(o.get(k),-10000.0,10000.0) else real(integer(o.get(k),-10000000000L,10000000000L)))
        }}
    }
    fun decode(raw:String):JSONObject{
        require(raw.toByteArray(Charsets.UTF_8).size<=MAX_BYTES){"Template is too large"}
        val o=JSONObject(raw)
        exact(o,"schema","title","author","description","category","width","height","fps","slots","cover")
        integer(o.get("schema"),2,2);text(o,"title",64);text(o,"author",48);text(o,"description",240)
        require(o.getString("category") in TemplateCodec.categories)
        for(k in listOf("width","height"))require(integer(o.get(k),64,2160)%2==0L)
        integer(o.get("fps"),15,60)
        if(!o.isNull("cover")){val cover=o.opt("cover") as? String?:error("Invalid cover");require(cover.length==24576&&cover.matches(Regex("[A-Za-z0-9+/]{24576}"))){"Invalid public cover"}}
        val slots=o.getJSONArray("slots"); require(slots.length() in 1..16)
        var total=0L
        for(i in 0 until slots.length()){
            val s=slots.getJSONObject(i)
            exact(s,"duration_us","transform","effects","transition","keys","flip_h","flip_v","speed")
            total+=integer(s.get("duration_us"),100000,30000000)
            integer(s.get("speed"),62500,16000000)
            require(s.get("flip_h") is Boolean&&s.get("flip_v") is Boolean)
            val t=s.getJSONArray("transform");require(t.length()==7)
            bounds.forEachIndexed{j,r->integer(t.get(j),(r.start*UNIT).roundToLong(),(r.endInclusive*UNIT).roundToLong())}
            val effects=s.getJSONArray("effects");require(effects.length()<=8)
            for(j in 0 until effects.length()){
                val e=effects.getJSONObject(j);exact(e,"id","params","enabled")
                require(e.getString("id") in slotEffects&&e.getString("id")!="none"&&e.get("enabled") is Boolean){"Unsupported effect"}
                params(e.getJSONObject("params"),false)
            }
            if(!s.isNull("transition")){
                val e=s.getJSONObject("transition");exact(e,"id","duration_us","params")
                require(i>0&&e.getString("id") in slotTransitions&&e.getString("id")!="none")
                integer(e.get("duration_us"),1,minOf(s.getLong("duration_us"),slots.getJSONObject(i-1).getLong("duration_us")))
                params(e.getJSONObject("params"),false)
            }
            val keys=s.getJSONArray("keys");require(keys.length()<=32)
            for(j in 0 until keys.length()){
                val k=keys.getJSONObject(j);exact(k,"property","at","value","ease")
                val p=props.indexOf(k.getString("property"));require(p>=0)
                val r=bounds[if(p==4)6 else p]
                integer(k.get("at"),0,1000000);integer(k.get("value"),(r.start*UNIT).roundToLong(),(r.endInclusive*UNIT).roundToLong())
                val ease=k.getJSONArray("ease");require(ease.length()==4)
                for(q in 0..3)integer(ease.get(q),0,1000000)
            }
        }
        require(total<=180000000L){"Template cannot exceed 3 minutes"}
        return o
    }

    fun capture(title:String,author:String,description:String,width:Int,height:Int,fps:Int,clips:List<Pair<Long,JSONObject>>):JSONObject {
        val slots=JSONArray()
        clips.forEachIndexed{i,(duration,c)->
            val bad=listOf("crop","mask","cutout","stabilize","enhanced","background","speedCurve")
            require(bad.none{c.has(it)&&!c.isNull(it)}&&c.optJSONArray("filters")?.length().let{it==null||it==0}&&c.optString("blend").let{it.isBlank()||it=="normal"}){"Remove masks, crops, speed curves, custom backgrounds or audio filters before publishing this template."}
            val fx=JSONArray();val list=c.optJSONArray("videoEffects")?:JSONArray()
            for(j in 0 until list.length()){
                val e=list.getJSONObject(j)
                require(e.optJSONObject("keys")?.length().let{it==null||it==0}&&e.optJSONArray("keys")?.length().let{it==null||it==0}){"Animated effect controls are not supported in shared templates."}
                fx.put(JSONObject().put("id",e.getString("id")).put("enabled",e.optBoolean("enabled",true)).put("params",params(e.optJSONObject("params")?:JSONObject(),true)))
            }
            val t=c.optJSONObject("transitionIn")
            val tr=if(t!=null&&i>0)JSONObject().put("id",t.getString("id")).put("duration_us",number(t.opt("duration"),0.000001,30.0)).put("params",params(t.optJSONObject("params")?:JSONObject(),true)) else JSONObject.NULL
            val values=JSONArray();transform.forEachIndexed{j,k->values.put(number(c.opt(k)?:if(j in listOf(0,4,5,6))1 else 0,bounds[j].start,bounds[j].endInclusive))}
            val keys=JSONArray();val old=c.optJSONArray("keys")?:JSONArray()
            for(j in 0 until old.length()){
                val k=old.getJSONObject(j);val p=props.indexOf(k.getString("property"));require(p>=0){"Unsupported key property"}
                val r=bounds[if(p==4)6 else p];val ease=k.optJSONArray("ease")?:JSONArray("[0,0,1,1]")
                val out=JSONArray();for(q in 0..3)out.put(number(ease.get(q),0.0,1.0))
                keys.put(JSONObject().put("property",k.getString("property")).put("at",number(k.get("at"),0.0,1.0)).put("value",number(k.get("value"),r.start,r.endInclusive)).put("ease",out))
            }
            slots.put(JSONObject().put("duration_us",duration).put("transform",values).put("effects",fx).put("transition",tr).put("keys",keys).put("flip_h",c.optBoolean("flipH")).put("flip_v",c.optBoolean("flipV")).put("speed",number(c.opt("speed")?:1,0.0625,16.0)))
        }
        return decode(JSONObject().put("schema",2).put("title",title).put("author",author).put("description",description).put("category","Motion").put("width",width).put("height",height).put("fps",fps).put("slots",slots).put("cover",JSONObject.NULL).toString())
    }

    fun commands(slot:JSONObject,id:String):JSONArray{
        val t=slot.getJSONArray("transform")
        val trans=JSONObject().put("op","setClipTransform").put("clipId",id)
        transform.take(6).forEachIndexed{i,k->trans.put(k,real(t.get(i)))}
        val effects=JSONArray();val list=slot.getJSONArray("effects")
        for(i in 0 until list.length()){
            val e=list.getJSONObject(i)
            effects.put(JSONObject().put("id",e.getString("id")).put("enabled",e.getBoolean("enabled")).put("params",params(e.getJSONObject("params"),false)))
        }
        val patch=JSONObject().put("muted",true).put("opacity",real(t.get(6))).put("flipH",slot.getBoolean("flip_h")).put("flipV",slot.getBoolean("flip_v")).put("videoEffects",effects)
        slot.optJSONObject("transition")?.let{e->patch.put("transitionIn",JSONObject().put("id",e.getString("id")).put("duration",real(e.get("duration_us"))).put("params",params(e.getJSONObject("params"),false)))}
        val out=JSONArray().put(trans).put(JSONObject().put("op","updateClip").put("clipId",id).put("patch",patch))
        val keys=slot.getJSONArray("keys")
        for(i in 0 until keys.length()){
            val k=keys.getJSONObject(i);val ease=JSONArray();for(q in 0..3)ease.put(real(k.getJSONArray("ease").get(q)))
            out.put(JSONObject().put("op","setClipKey").put("clipId",id).put("property",k.getString("property")).put("at",real(k.get("at"))).put("value",real(k.get("value"))).put("ease",ease))
        }
        return out
    }
}

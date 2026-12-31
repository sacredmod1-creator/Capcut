package io.github.artcraftandroid.capcraft.templates
import org.json.JSONArray
import org.json.JSONObject
fun main(){
    var passed=0
    fun ok(name:String,condition:Boolean){check(condition){name};println("PASS "+name);passed++}
    fun rejects(name:String,block:()->Unit){ok(name,runCatching(block).isFailure)}
    val built=TemplateCodec.builtIns()
    ok("seven reusable offline styles",built.size==7)
    built.forEach{ok("roundtrip "+it.title,TemplateCodec.decode(TemplateCodec.encode(it))==it)}
    val original=built.first()
    val shock=TemplatePlanner.commands(built[3],(1..3).map{TemplateClip(it.toString(),2_000_000L,JSONArray(),false)})
    ok("new rhythmic presets pass BPM to their shaders",(0..2).all{shock.getJSONObject(it).getJSONObject("patch").getJSONArray("videoEffects").getJSONObject(0).getJSONObject("params").getInt("bpm")==128})
    val flare=TemplatePlanner.commands(built[4],listOf(TemplateClip("a",2_000_000L,JSONArray(),false)))
    ok("cinematic flare does not pass unsupported BPM",!flare.getJSONObject(0).getJSONObject("patch").getJSONArray("videoEffects").getJSONObject(0).getJSONObject("params").has("bpm"))
    val existing=JSONArray().put(JSONObject().put("id","concat.brightness").put("params",JSONObject().put("amount",20)))
    val clips=listOf(TemplateClip("first",4_000_000L,existing,false),TemplateClip("second",2_000_000L,JSONArray(),false),TemplateClip("third",2_000_000L,JSONArray(),true))
    val b=TemplatePlanner.commands(original,clips)
    ok("one clip-local patch each",b.length()==3 && (0 until b.length()).all{ b.getJSONObject(it).getString("op")=="updateClip"})
    val p=b.getJSONObject(0).getJSONObject("patch")
    ok("unrelated effect preserved",p.getJSONArray("videoEffects").getJSONObject(0).getString("id")=="concat.brightness")
    ok("first clip no incoming transition",!p.has("transitionIn"))
    ok("second clip native transition",b.getJSONObject(1).getJSONObject("patch").getJSONObject("transitionIn").getString("id")=="concat.zoom-transition")
    ok("authored transition untouched",!b.getJSONObject(2).getJSONObject("patch").has("transitionIn"))
    val rerun=TemplatePlanner.commands(original,listOf(TemplateClip("first",4_000_000L,p.getJSONArray("videoEffects"),false))).getJSONObject(0).getJSONObject("patch")
    ok("same id not duplicated",rerun.getJSONArray("videoEffects").length()==2)
    ok("local input not modified",existing.length()==1)
    rejects("unknown private field"){TemplateCodec.fromJson(TemplateCodec.json(original).put("path","/private.jpg"))}
    rejects("unknown effect"){TemplateCodec.fromJson(TemplateCodec.json(original).also{it.getJSONArray("shots").getJSONObject(0).put("effect","https://example.com/x")})}
    rejects("excessive BPM"){TemplateCodec.fromJson(TemplateCodec.json(original).also{it.getJSONArray("shots").getJSONObject(0).put("bpm",900)})}
    rejects("numeric string"){TemplateCodec.fromJson(TemplateCodec.json(original).also{it.getJSONArray("shots").getJSONObject(0).put("strength","80")})}
    rejects("invalid origin path"){TemplateCommunity.origin("https://example.com/api")}
    rejects("no cleartext"){TemplateCommunity.origin("http://example.com")}
    rejects("no token in URL"){TemplateCommunity.origin("https://secret@example.com")}
    ok("HTTPS origin normalized",TemplateCommunity.origin("https://example.com/")=="https://example.com")
    println("PASS total: "+passed)
}

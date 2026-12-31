package io.github.artcraftandroid.capcraft.ui.editor.panels
import io.github.artcraftandroid.capcraft.core.*
import org.json.JSONArray

fun main(){
    var count=0
    fun expect(ok:Boolean,label:String){check(ok){label};count++;println("PASS $label")}
    val a=ClipView("voice","sound","rec","file.wav",speed=1.5,sourceStartUs=1_000_000,startUs=2_000_000)
    val b=ClipView("other","sound","other-rec","other.wav",startUs=9_000_000)
    fun doc(c:ClipView,kind:RowKind=RowKind.AUDIO,other:ClipView=b,muted:Boolean=false)=TimelineView(42uL,14_000_000,listOf(RowView(kind,muted,listOf(c,other))))
    fun analyze(v:TimelineView)=NativeQuietTrim.analyze(v,"project",a.id,.025,500_000,150_000,true,true)
    val v=doc(a)
    val p=analyze(v)
    expect(WaveformFixture.request==listOf("file.wav","project",1_000_000L,8_500_000L,100u),"exact source trim + speed mapping")
    val s=MobileSession(v);NativeQuietTrim.apply(s,p)
    val batch=JSONArray(s.batch)
    expect(batch.length()==2&&s.current.revision==43uL,"single native batch")
    val h=batch.getJSONObject(0);val t=batch.getJSONObject(1)
    expect(h.getString("op")=="trimClip"&&h.getString("edge")=="start"&&h.getDouble("delta")==.85,"head positive timeline delta")
    expect(t.getString("edge")=="end"&&t.getDouble("delta")==-.85,"tail negative timeline delta")
    expect((0..1).all{!batch.getJSONObject(it).getBoolean("ripple")&&batch.getJSONObject(it).getString("clipId")==a.id},"only selected clip, explicit no-ripple")
    expect(runCatching{NativeQuietTrim.apply(s,p)}.isFailure,"stale revision refused")
    expect(runCatching{analyze(doc(a,RowKind.MAIN))}.isFailure,"main track protected")
    expect(runCatching{analyze(doc(a.copy(json="""{"detachedFrom":"video"}""")))}.isFailure,"linked audio protected")
    expect(runCatching{analyze(doc(a.copy(keysUs=listOf(1000))))}.isFailure,"existing keyframes protected")
    expect(runCatching{analyze(doc(a.copy(fadeInUs=100_000)))}.isFailure,"existing fades protected")
    expect(runCatching{analyze(doc(a.copy(json="""{"filters":[{"id":"denoise"}]}""")))}.isFailure,"processed audio protected")
    expect(runCatching{analyze(doc(a,other=b.copy(startUs=3_000_000)))}.isFailure,"overlap protected")
    expect(runCatching{analyze(doc(a,muted=true))}.isFailure,"muted row protected")
    expect(runCatching{analyze(doc(a.copy(curved=true)))}.isFailure,"speed curves protected")
    expect(runCatching{analyze(doc(a.copy(mediaDurationUs=601_000_000)))}.isFailure,"source decode duration bounded")
    println("$count native adapter fixture checks (not Android runtime)")
}

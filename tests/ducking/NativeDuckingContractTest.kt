package io.github.artcraftandroid.capcraft.ui.editor.panels
import io.github.artcraftandroid.capcraft.core.*
import org.json.JSONArray

fun main(){
    fun checkLabel(ok:Boolean,label:String){check(ok){label};println("PASS $label")}
    val voice=ClipView("voice","voice-row","voice-file","voice.wav",speed=1.5,sourceStartUs=1_000_000,startUs=1_000_000)
    val music=ClipView("music","music-row","music-file","music.wav",volume=.8,durationUs=8_000_000)
    fun doc(a:ClipView,b:ClipView)=TimelineView(11uL,8_000_000,listOf(RowView(RowKind.AUDIO,false,listOf(a)),RowView(RowKind.AUDIO,false,listOf(b))))
    val v=doc(voice,music)
    val plan=NativeDucking.analyze(v,"project",voice.id,music.id,.6,.04)
    checkLabel(WaveformFixture.request==listOf("voice.wav","project",1_000_000L,7_000_000L,50u),"trim speed maps actual source waveform range")
    val session=MobileSession(v)
    val changed=NativeDucking.apply(session,plan)
    val cmds=JSONArray(session.batch)
    checkLabel(changed.revision==12uL&&cmds.length()>2,"one batch reaches binding")
    checkLabel((0 until cmds.length()).all{val o=cmds.getJSONObject(it);o.getString("op")=="setClipKey"&&o.getString("clipId")=="music"&&o.getString("property")=="volume"},"only target volume is touched")
    checkLabel(runCatching{NativeDucking.apply(session,plan)}.isFailure,"stale revision rejected before native edit")
    val keyed=music.copy(json="""{"keys":[{"property":"volume","at":0.5,"value":0.3}]}""")
    checkLabel(runCatching{NativeDucking.analyze(doc(voice,keyed),"project",voice.id,music.id,.6,.04)}.isFailure,"existing volume keys protected")
    val other=music.copy(json="""{"keys":[{"property":"opacity","at":0.5,"value":0.3}]}""")
    checkLabel(NativeDucking.analyze(doc(voice,other),"project",voice.id,music.id,.6,.04).envelope.keys.isNotEmpty(),"unrelated key property retained")
    checkLabel(runCatching{NativeDucking.analyze(doc(voice,music.copy(trackId=voice.trackId)),"project",voice.id,music.id,.6,.04)}.isFailure,"same row rejected")
    checkLabel(runCatching{NativeDucking.analyze(doc(voice,music.copy(mediaId=voice.mediaId)),"project",voice.id,music.id,.6,.04)}.isFailure,"same source media rejected")
    println("8 adapter contract checks (host binding fixture, not Android runtime)")
}

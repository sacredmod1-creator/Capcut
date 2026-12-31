package io.github.artcraftandroid.capcraft.ui.editor.panels
fun main(){
    var checks=0
    fun expect(ok:Boolean,label:String){check(ok){label};checks++;println("PASS $label")}
    val duration=5_000_000L
    // 1s quiet leading, two active words, 0.5s internal gap, 1s quiet tail.
    val peaks=List(100){if(it in 20..39||it in 50..79).4f else .001f}
    val p=QuietTrimPlanner.analyze(duration,peaks,1.0,.025,500_000,150_000)
    expect(p.headUs==850_000L&&p.tailUs==850_000L,"edge trim preserves 150ms padding")
    expect(p.retainedUs==3_300_000L,"retained exact timeline length")
    expect(p.pauses==listOf(QuietTrimPlanner.Pause(2_000_000,2_500_000)),"internal pause detected, left intact")
    expect(p.headUs+p.retainedUs+p.tailUs==duration,"partition preserves source timeline")
    expect(QuietTrimPlanner.analyze(duration,peaks,1.0,.025,500_000,150_000,false,true).headUs==0L,"head toggle")
    expect(QuietTrimPlanner.analyze(duration,peaks,1.0,.025,500_000,150_000,true,false).tailUs==0L,"tail toggle")
    val quiet=QuietTrimPlanner.analyze(duration,List(100){0f},1.0,.025,500_000,150_000)
    expect(quiet.entirelyQuiet&&quiet.headUs==0L&&quiet.tailUs==0L,"all quiet no deletion")
    val loud=QuietTrimPlanner.analyze(duration,List(100){.5f},1.0,.025,500_000,150_000)
    expect(!loud.entirelyQuiet&&loud.headUs==0L&&loud.tailUs==0L,"continuous activity no trim")
    val click=QuietTrimPlanner.analyze(duration,peaks.toMutableList().apply{this[3]=.2f},1.0,.025,500_000,150_000)
    expect(click.headUs==0L,"isolated peak protects earlier content")
    val single=QuietTrimPlanner.analyze(duration,List(100){if(it==50).5f else 0f},1.0,.025,500_000,50_000)
    expect(single.retainedUs>=QuietTrimPlanner.MIN_RETAIN_US,"short activity cannot erase clip")
    expect(QuietTrimPlanner.analyze(duration,peaks,.01,.025,500_000,150_000).entirelyQuiet,"gain reflected")
    expect(runCatching{QuietTrimPlanner.analyze(duration,listOf(Float.NaN),1.0,.025,500_000,150_000)}.isFailure,"malformed peak rejected")
    expect(runCatching{QuietTrimPlanner.analyze(duration,peaks,1.0,1.0,500_000,150_000)}.isFailure,"unsafe threshold rejected")
    expect(runCatching{QuietTrimPlanner.analyze(120_000_001L,peaks,1.0,.025,500_000,150_000)}.isFailure,"two-minute cap")
    val dense=QuietTrimPlanner.analyze(120_000_000,List(2400){if(it%12==0).5f else 0f},1.0,.025,250_000,50_000)
    expect(dense.pauses.size<=80&&dense.totalPauses>80,"bounded pause preview with accurate total")
    expect(dense.waveform.size<=200,"bounded waveform preview")
    println("$checks quiet trim planner checks")
}

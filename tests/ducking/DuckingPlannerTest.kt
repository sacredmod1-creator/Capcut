package io.github.artcraftandroid.capcraft.ui.editor.panels

fun main(){
    var tests=0
    fun expect(b:Boolean,label:String){check(b){label};tests++;println("PASS $label")}
    val v=DuckingPlanner.Span(2_000_000,8_000_000)
    val b=DuckingPlanner.Span(0,10_000_000)
    val peaks=List(75){if(it in 20..39) .3f else .001f}
    val plan=DuckingPlanner.plan(v,b,peaks,1.0,.8,.65,.04)
    expect(plan.ranges.size==1,"measured contiguous activity")
    expect(plan.keys.first().at==0.0&&plan.keys.first().gain==.8,"base at bed start")
    expect(plan.keys.last().at==1.0&&plan.keys.last().gain==.8,"base restored at bed end")
    expect(plan.keys.minOf{it.gain}<.29&&plan.keys.minOf{it.gain}>.27,"duck depth follows existing gain")
    expect(plan.keys.zipWithNext().all{(a,b)->b.at-a.at>.002},"keys distinct under native epsilon")
    expect(plan.keys.any{it.gain in .29.. .79},"attack/release intermediate gains")
    expect(DuckingPlanner.plan(v,b,List(75){0f},1.0,1.0,.6,.04).keys.isEmpty(),"silence no-op")
    expect(DuckingPlanner.plan(v,b,List(75){if(it==30)1f else 0f},1.0,1.0,.6,.04).keys.isEmpty(),"single click rejected")
    expect(DuckingPlanner.plan(v,DuckingPlanner.Span(9_000_000,10_000_000),peaks,1.0,1.0,.6,.04).keys.isEmpty(),"no overlap no-op")
    expect(DuckingPlanner.plan(v,b,peaks,.01,1.0,.6,.04).keys.isEmpty(),"voice fader respected")
    val long=DuckingPlanner.plan(DuckingPlanner.Span(0,120_000_000),DuckingPlanner.Span(0,120_000_000),List(1500){if(it%300<100).8f else 0f},1.0,1.0,.8,.04)
    expect(long.keys.size<=DuckingPlanner.MAX_KEYS&&long.keys.zipWithNext().all{(a,b)->b.at-a.at>.002},"bounded long project")
    expect(long.keys.first().gain<.3,"voice beginning with music ducks immediately")
    expect(runCatching{DuckingPlanner.plan(DuckingPlanner.Span(0,120_000_000),DuckingPlanner.Span(0,120_000_000),List(1500){if(it%30<10).8f else 0f},1.0,1.0,.8,.04)}.isFailure,"overcomplex envelope safely refused")
    expect(runCatching{DuckingPlanner.plan(v,b,listOf(Float.NaN),1.0,1.0,.6,.04)}.isFailure,"invalid waveform rejected")
    expect(runCatching{DuckingPlanner.plan(v,b,peaks,1.0,1.0,1.0,.04)}.isFailure,"unsafe depth rejected")
    println("$tests ducking planner checks")
}

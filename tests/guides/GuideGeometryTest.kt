package io.github.artcraftandroid.capcraft.ui.editor

import kotlin.math.abs

fun main(){
    var count=0
    fun expect(ok:Boolean,label:String){check(ok){label};count++;println("PASS $label")}
    fun near(a:Double,b:Double)=abs(a-b)<1e-6
    val portrait=GuideGeometry.fitCanvas(500.0,300.0,1080.0,1920.0)!!
    expect(near(portrait.width,168.75)&&near(portrait.height,300.0)&&near(portrait.left,165.625),"portrait monitor pillarbox")
    val landscape=GuideGeometry.fitCanvas(360.0,600.0,1920.0,1080.0)!!
    expect(near(landscape.width,360.0)&&near(landscape.height,202.5)&&near(landscape.top,198.75),"landscape monitor letterbox")
    val social=GuideGeometry.layout(1920.0,1080.0,GuideMode.SOCIAL)!!
    expect(near(social.frame.width,607.5)&&near(social.frame.left,656.25)&&near(social.frame.height,1080.0),"9:16 centered crop in landscape")
    val safe=social.title!!
    expect(near(safe.left,social.frame.left+social.frame.width*.08)&&near(safe.right,social.frame.right-social.frame.width*.18),"social asymmetrical horizontal clearance")
    expect(near(safe.top,118.8)&&near(safe.bottom,842.4),"social extra bottom clearance")
    val square=GuideGeometry.layout(1080.0,1920.0,GuideMode.SQUARE)!!
    expect(near(square.frame.width,1080.0)&&near(square.frame.height,1080.0)&&near(square.frame.top,420.0),"square centered within portrait")
    val wide=GuideGeometry.layout(1080.0,1920.0,GuideMode.WIDE)!!
    expect(near(wide.frame.height,607.5)&&near(wide.frame.top,656.25),"16:9 crop within portrait")
    val feed=GuideGeometry.layout(1080.0,1920.0,GuideMode.FEED)!!
    expect(near(feed.frame.height,1350.0)&&near(feed.frame.top,285.0),"4:5 crop within portrait")
    val current=GuideGeometry.layout(720.0,1280.0,GuideMode.CURRENT)!!
    expect(near(current.action!!.left,36.0)&&near(current.title!!.left,72.0),"5% action and 10% title safe")
    expect(near(current.title!!.bottom,1152.0),"title safe uses content height")
    expect(GuideGeometry.layout(800.0,800.0,GuideMode.THIRDS)!!.thirds,"thirds mode follows full canvas")
    expect(GuideGeometry.layout(1080.0,1920.0,GuideMode.OFF)==null,"off hides overlay")
    expect(GuideMode.fromWire("not-a-guide")==GuideMode.OFF&&GuideMode.fromWire(null)==GuideMode.OFF,"unknown persisted value safe off")
    expect(GuideMode.fromWire("social916")==GuideMode.SOCIAL,"persisted mode round-trip")
    expect(GuideGeometry.fitCanvas(0.0,100.0,10.0,10.0)==null,"zero monitor rejected")
    expect(GuideGeometry.fitCanvas(Double.NaN,100.0,10.0,10.0)==null,"nonfinite monitor rejected")
    expect(GuideGeometry.layout(100.0,-10.0,GuideMode.CURRENT)==null,"invalid canvas rejected")
    expect(GuideGeometry.fitCanvas(Double.MAX_VALUE,Double.MAX_VALUE,Double.MIN_VALUE,Double.MIN_VALUE)==null,"overflow dimensions rejected")
    for(mode in GuideMode.entries.filter{it!=GuideMode.OFF}){
        for((w,h) in listOf(160.0 to 300.0,300.0 to 160.0,640.0 to 640.0)){
            val g=GuideGeometry.layout(w,h,mode)!!
            expect(g.frame.left>=-.00001&&g.frame.top>=-.00001&&g.frame.right<=w+.00001&&g.frame.bottom<=h+.00001,
                "${mode.wire} content bounds ${w.toInt()}×${h.toInt()}")
            if(g.title!=null)expect(g.title.left>=g.frame.left&&g.title.top>=g.frame.top&&g.title.right<=g.frame.right&&g.title.bottom<=g.frame.bottom,
                "${mode.wire} safe rect inside crop")
        }
    }
    println("$count geometry checks")
}

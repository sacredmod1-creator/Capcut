package io.github.artcraftandroid.capcraft.ui

fun main(){
    var count=0
    fun expect(ok:Boolean,label:String){check(ok){label};count++;println("PASS $label")}
    expect(catalogueDisplayName("capcraft.beat-punch",null)=="Beat Punch","legacy internal prefix not shown in missing-name UI")
    expect(catalogueDisplayName("concat.blur-dissolve"," ")=="Blur Dissolve","upstream internal prefix not shown as fallback")
    expect(catalogueDisplayName("capcraft.neon-orbit","Neon Orbit")=="Neon Orbit","normal published label unchanged")
    expect(catalogueDisplayName("capcraft.beat-punch","capcraft.beat-punch")=="Beat Punch","raw id accidentally given as display label humanized")
    expect(catalogueDisplayName("user.8f9-a","CapCraft-inspired personal look")=="CapCraft-inspired personal look","user-entered display names not rewritten")
    expect(catalogueDisplayName("user.8f9-a",null)=="Custom effect","unknown custom id not exposed")
    expect(catalogueDisplayName("other.engine-id",null)=="Unavailable effect","unknown namespace not exposed")
    expect(catalogueDisplayName("capcraft.\n/path",null)=="Unavailable effect","malformed id safe fallback")
    expect(catalogueDisplayName("capcraft."+"a".repeat(81),null)=="Unavailable effect","fallback length bounded")
    println("$count branding display checks")
}

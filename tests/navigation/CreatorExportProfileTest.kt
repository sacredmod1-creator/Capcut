// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor
fun main() {
    check(CreatorExportProfile.entries.size==3)
    check(CreatorExportProfile.QUICK.shortEdge==720 && CreatorExportProfile.QUICK.fps==30)
    check(CreatorExportProfile.SHORTS.shortEdge==1080 && CreatorExportProfile.SHORTS.fps==30)
    check(CreatorExportProfile.SMOOTH.shortEdge==1080 && CreatorExportProfile.SMOOTH.fps==60)
    for(profile in CreatorExportProfile.entries) {
        check(profile.isSelected(profile.shortEdge,profile.fps,null))
        check(!profile.isSelected(profile.shortEdge,profile.fps,10))
        check(!profile.isSelected(profile.shortEdge,24,null))
    }
    for((w,h) in listOf(1080 to 1920,720 to 1280,2160 to 3840,1081 to 1920)) check(CreatorExportProfile.isVerticalShort(w,h))
    for((w,h) in listOf(1920 to 1080,1080 to 1080,720 to 1080,0 to 1920,1 to Int.MAX_VALUE,Int.MAX_VALUE to 1)) check(!CreatorExportProfile.isVerticalShort(w,h))
    check(CreatorExportProfile.guidance(1920,1080).contains("Keeps your 1920×1080"))
    check(CreatorExportProfile.guidance(720,1280).contains("9:16 portrait"))
    check(CreatorExportProfile.guidance(0,0)=="Canvas size unavailable")
    println("PASS creator export profiles, custom settings, exact ratio tolerance and honest canvas guidance")
}

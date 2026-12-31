// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

/** Original preview-only composition modes; social margins are illustrative,
 * not a claim about any particular app's changing interface or device. */
enum class GuideMode(val wire:String,val label:String,val detail:String,val ratio:Double?) {
    OFF("off","Off","Hide all guides",null),
    CURRENT("current","Canvas safe","Action (5%) and title (10%) margins on this canvas",null),
    SOCIAL("social916","9:16 social","Portrait crop and conservative social UI clearance",9.0/16),
    FEED("feed45","4:5 feed","Centered feed crop and title-safe inset",4.0/5),
    SQUARE("square11","1:1 square","Centered square crop and title-safe inset",1.0),
    WIDE("wide169","16:9 landscape","Centered wide crop, action and title safety",16.0/9),
    THIRDS("thirds","Rule of thirds","Two horizontal and two vertical composition lines",null);
    companion object {fun fromWire(wire:String?)=entries.firstOrNull{it.wire==wire}?:OFF}
}

internal object GuideGeometry {
    data class Rect(val left:Double,val top:Double,val right:Double,val bottom:Double) {
        val width get()=right-left
        val height get()=bottom-top
        fun inset(leftFraction:Double,topFraction:Double,rightFraction:Double,bottomFraction:Double)=
            Rect(left+width*leftFraction,top+height*topFraction,right-width*rightFraction,bottom-height*bottomFraction)
    }
    data class Layout(val frame:Rect,val action:Rect?,val title:Rect?,val thirds:Boolean)
    /** Fit the real video canvas into the monitor. Margins/letterbox outside
     * this rectangle do not belong to composition guides. */
    fun fitCanvas(viewWidth:Double,viewHeight:Double,canvasWidth:Double,canvasHeight:Double):Rect? {
        if(listOf(viewWidth,viewHeight,canvasWidth,canvasHeight).any{!it.isFinite()||it<=0})return null
        val s=minOf(viewWidth/canvasWidth,viewHeight/canvasHeight)
        val w=canvasWidth*s;val h=canvasHeight*s
        if(!w.isFinite()||!h.isFinite()||w<=0||h<=0)return null
        return Rect((viewWidth-w)/2,(viewHeight-h)/2,(viewWidth+w)/2,(viewHeight+h)/2)
    }
    fun layout(width:Double,height:Double,mode:GuideMode):Layout? {
        if(!width.isFinite()||!height.isFinite()||width<=0||height<=0||mode==GuideMode.OFF)return null
        val content=Rect(0.0,0.0,width,height)
        if(mode==GuideMode.THIRDS)return Layout(content,null,null,true)
        val frame=mode.ratio?.let{fitCanvas(width,height,it,1.0)}?:content
        val action=if(mode==GuideMode.SOCIAL)null else frame.inset(.05,.05,.05,.05)
        // Reserve extra bottom/right space on a portrait social mock guide.
        // Not official platform specifications; safe zones remain approximate.
        val title=if(mode==GuideMode.SOCIAL)frame.inset(.08,.11,.18,.22)
            else frame.inset(.10,.10,.10,.10)
        return Layout(frame,action,title,false)
    }
}

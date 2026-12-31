// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type

/** Canvas is a visual overlay only: no pointer handling, no project commands;
 * it is never passed to the renderer, thumbnail pipeline, or export. */
@Composable
internal fun CompositionGuideOverlay(mode:GuideMode,modifier:Modifier=Modifier) {
    if(mode==GuideMode.OFF)return
    Box(modifier) {
        Canvas(Modifier.fillMaxSize().clipToBounds()) {
            val g=GuideGeometry.layout(size.width.toDouble(),size.height.toDouble(),mode)?:return@Canvas
            fun left(r:GuideGeometry.Rect)=Offset(r.left.toFloat(),r.top.toFloat())
            fun extent(r:GuideGeometry.Rect)=Size(r.width.toFloat(),r.height.toFloat())
            fun outline(r:GuideGeometry.Rect,color:Color,dashed:Boolean=false){
                val style=Stroke(width=1.6.dp.toPx(),pathEffect=if(dashed)PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),4.dp.toPx()),0f)else null)
                drawRect(Color.Black.copy(alpha=.6f),left(r),extent(r),style=Stroke(3.dp.toPx()))
                drawRect(color,left(r),extent(r),style=style)
            }
            if(g.thirds){
                for(i in 1..2){
                    val x=size.width*i/3f;val y=size.height*i/3f
                    drawLine(Color.Black.copy(alpha=.6f),Offset(x,0f),Offset(x,size.height),3.dp.toPx())
                    drawLine(Palette.Mint,Offset(x,0f),Offset(x,size.height),1.2.dp.toPx())
                    drawLine(Color.Black.copy(alpha=.6f),Offset(0f,y),Offset(size.width,y),3.dp.toPx())
                    drawLine(Palette.Mint,Offset(0f,y),Offset(size.width,y),1.2.dp.toPx())
                }
            }else{
                val r=g.frame
                // Shade only the part of the *actual canvas* outside the
                // chosen centered crop. Native video is never cropped.
                val shade=Color.Black.copy(alpha=.28f)
                if(r.left>0){drawRect(shade,size=Size(r.left.toFloat(),size.height));drawRect(shade,Offset(r.right.toFloat(),0f),Size((size.width-r.right.toFloat()).coerceAtLeast(0f),size.height))}
                if(r.top>0){drawRect(shade,size=Size(size.width,r.top.toFloat()));drawRect(shade,Offset(0f,r.bottom.toFloat()),Size(size.width,(size.height-r.bottom.toFloat()).coerceAtLeast(0f)))}
                outline(r,Color.White)
                g.action?.let{outline(it,Color.White.copy(alpha=.8f),true)}
                g.title?.let{outline(it,Palette.Mint)}
            }
        }
        Text(mode.label+" • Guide only",style=Type.Tiny.copy(color=Color.White),
            modifier=Modifier.align(Alignment.TopStart).padding(3.dp)
                .clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha=.67f)).padding(horizontal=5.dp,vertical=3.dp),
            maxLines=1)
    }
}

@Composable
internal fun CompositionGuideDialog(mode:GuideMode,onChange:(GuideMode)->Unit,onDismiss:()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={Text("Composition guides",style=Type.Title)},
        text={
            Column(Modifier.heightIn(max=500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(7.dp)){
                Text("Preview-only framing guides. No video dimensions, crop or export data will be changed.",style=Type.Body)
                GuideMode.entries.forEach{item->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Palette.Card)
                        .selectable(selected=mode==item,onClick={onChange(item)},role=Role.RadioButton).padding(horizontal=10.dp,vertical=9.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        RadioButton(selected=mode==item,onClick=null)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)){
                            Text(item.label,style=Type.BodyStrong)
                            Text(item.detail,style=Type.Small)
                        }
                    }
                }
                Text("White outline = centered frame; dashed = action safe; mint = title/social safe. Social clearance is illustrative, not an official platform specification. Guides hide while editing a tool panel.",style=Type.Small)
            }
        },
        confirmButton={TextButton(onClick=onDismiss){Text("Done")}},
        dismissButton={if(mode!=GuideMode.OFF)TextButton(onClick={onChange(GuideMode.OFF);onDismiss()}){Text("Hide guides")}}
    )
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

fun main(args:Array<String>){
    val starters=StarterTemplates.all
    fun checkIt(value:Boolean,name:String){check(value){name};println("PASS $name")}
    checkIt(starters.size==5&&starters.map{it.id}.distinct().size==5,"five distinct purpose-built starters")
    val native=JSONArray()
    for(starter in starters){
        val recipe=starter.recipe()
        val slots=recipe.getJSONArray("slots")
        checkIt(recipe.getInt("schema")==2&&recipe.getInt("width")==1080&&recipe.getInt("height")==1920&&recipe.getInt("fps")==30,"native 9:16 schema2: ${starter.id}")
        checkIt(recipe.isNull("cover")&&slots.length() in 2..8,"media-free recipe only: ${starter.id}")
        checkIt(starter.durationUs==starter.slotDurationsUs.sum()&&starter.durationUs in 4_000_000L..15_000_000L,"short-form duration: ${starter.id}")
        val commands=JSONArray()
        val expected=JSONArray()
        for(i in 0 until slots.length()){
            val slot=slots.getJSONObject(i)
            val id="slot-${i+1}"
            val cmd=SlotTemplate.commands(slot,id)
            checkIt(cmd.length()>=2&&cmd.getJSONObject(0).getString("op")=="setClipTransform"&&cmd.getJSONObject(1).getString("op")=="updateClip","native commands ${starter.id}/${i+1}")
            checkIt(cmd.getJSONObject(1).getJSONObject("patch").getBoolean("muted"),"starter clip audio excluded ${starter.id}/${i+1}")
            for(j in 0 until cmd.length())commands.put(cmd.getJSONObject(j))
            val tr=slot.optJSONObject("transition")
            if(tr!=null)checkIt(i>0&&tr.getLong("duration_us")<=minOf(slot.getLong("duration_us"),slots.getJSONObject(i-1).getLong("duration_us")),"transition fits both slots")
            expected.put(JSONObject().put("id",id).put("duration_us",slot.getLong("duration_us"))
                .put("keys",slot.getJSONArray("keys")).put("effects",slot.getJSONArray("effects"))
                .put("transition",slot.get("transition")).put("transform",slot.getJSONArray("transform")))
        }
        checkIt(commands.length()>slots.length()*2,"actual animated transform keys: ${starter.id}")
        val encoded=recipe.toString()
        checkIt(!encoded.contains("http")&&!encoded.contains("content:")&&!encoded.contains("file:")&&!encoded.contains("assetId")&&!encoded.contains("soundtrackUrl"),"no embedded media URLs or identifiers: ${starter.id}")
        val fresh=starter.recipe()
        recipe.put("title","mutated copy")
        checkIt(fresh.getString("title")==starter.recipe().getString("title")&&starter.recipe().getString("title")!="mutated copy","built-in recipe is fresh immutable wire: ${starter.id}")
        native.put(JSONObject().put("id",starter.id).put("recipe",fresh).put("expected",expected).put("commands",commands))
    }
    val rhythm=starters.first{it.id=="photo-rhythm"}
    checkIt(rhythm.slotDurationsUs.all{it%500_000L==0L}&&rhythm.description.contains("not included or auto-synced"),"fixed 120 BPM timing, honest soundtrack disclosure")
    val path=if(args.isNotEmpty())File(args[0])else null
    if(path!=null){
        val json=native.toString()+"\n"
        if(args.getOrNull(1)=="--check")check(JSONArray(path.readText()).similar(native)){"Native command fixture changed; regenerate"}
        else{path.parentFile?.mkdirs();path.writeText(json)}
    }
    println("PASS starter catalog ${starters.size} recipes and ${starters.sumOf{it.slotDurationsUs.size}} exact slots")
}

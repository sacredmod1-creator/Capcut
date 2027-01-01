// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import org.json.JSONArray
import org.json.JSONObject

/** Tool names are the native editor capabilities actually wired to its Rust session.
 *  All time fields are integer microseconds. The project capability is per connection.
 *  Mutations require the last read revision; stale writes are rejected.
 */
object McpTools {
    private fun str(max: Int = 128) = JSONObject().put("type","string").put("maxLength",max)
    private fun enum(vararg values: String) = str().put("enum",JSONArray(values.toList()))
    private fun num(min: Double,max: Double) = JSONObject().put("type","number").put("minimum",min).put("maximum",max)
    private fun int(min: Long,max: Long) = JSONObject().put("type","integer").put("minimum",min).put("maximum",max)
    private fun bool() = JSONObject().put("type","boolean")
    private fun obj() = JSONObject().put("type","object")
    private fun time() = int(0,3_600_000_000L)
    // Only operations that read project state or render/inspect results without
    // modifying the project, staging, saved plan or export job are marked read-only.
    private val reads = setOf("project_list","project_get","timeline_get","timeline_review",
        "media_list","layer_list","layer_get","project_preview","effect_list","effect_search",
        "effect_get","filter_list","audio_analyze_beats","export_status","export_download")
    private fun t(name:String,description:String,project:Boolean=true,write:Boolean=false,required:List<String> = emptyList(),vararg fields:Pair<String,JSONObject>):McpTool {
        val props=JSONObject()
        if(project)props.put("project_id",str())
        if(write)props.put("revision",str())
        fields.forEach { (k,v)->props.put(k,v) }
        return McpTool(name,description,props,(if(project)listOf("project_id")else emptyList())+(if(write)listOf("revision")else emptyList())+required,readOnly=name in reads)
    }
    val all = listOf(
        t("project_list","List the single project explicitly opened for this connection.",false),
        t("project_get","Get current project metadata, revision and complete native timeline."),
        t("timeline_get","Read the native timeline, including clip IDs and keyframe times."),
        t("timeline_review","Check the timeline duration, rows, clip spans and overlaps."),
        t("media_list","List imported assets, without local paths."),
        t("layer_list","List native rows and clips."),
        t("layer_get","Inspect one clip and its editable public properties.",required=listOf("clip_id"),fields=arrayOf("clip_id" to str())),
        t("project_save","Save the active project to its normal local storage."),
        t("project_settings","Set canvas dimensions and FPS.",write=true,required=listOf("width","height","fps"),fields=arrayOf("width" to int(64,4096),"height" to int(64,4096),"fps" to int(24,60))),
        t("project_preview","Render a real JPEG from the Rust compositor.",required=listOf("time_us"),fields=arrayOf("time_us" to time(),"max_side" to int(160,960))),
        t("media_upload","Stage one ordered base64 chunk. New upload requires name,total_bytes,sha256; later chunks use upload_id. Up to 64 MiB.",required=listOf("offset","data_base64"),fields=arrayOf("upload_id" to str(),"name" to str(120),"total_bytes" to int(1,67_108_864),"sha256" to str(64),"offset" to int(0,67_108_864),"data_base64" to str(400000))),
        t("media_import","Import a complete verified upload into the native project bin.",write=true,required=listOf("upload_id"),fields=arrayOf("upload_id" to str(),"audio_only" to bool())),
        t("media_layer_add","Add a bin media asset to the main track or overlay at time_us.",write=true,required=listOf("media_id","time_us","track"),fields=arrayOf("media_id" to str(),"time_us" to time(),"track" to enum("main","overlay"))),
        t("audio_track_add","Insert already imported audio into the native audio row.",write=true,required=listOf("media_id","time_us"),fields=arrayOf("media_id" to str(),"time_us" to time())),
        t("layer_add","Create an editable text or shape clip.",write=true,required=listOf("kind","time_us","duration_us"),fields=arrayOf("kind" to enum("text","shape"),"time_us" to time(),"duration_us" to int(100000,120000000),"text" to str(2000),"shape" to enum("circle","rectangle","square","triangle","star","heart","line","arrow","parallelogram","trapezoid","hexagon","diamond","roundedrectangle","ellipse","pentagon","octagon","chevron","blockarrow","plus","crescent","ring","sparkle","lightning","speechbubble"),"color" to str(9),"font_size" to num(.01,.3))),
        t("layer_update","Update clip transform and/or opacity, volume. Coordinates are normalized offsets.",write=true,required=listOf("clip_id"),fields=arrayOf("clip_id" to str(),"offset_x" to num(-2.0,2.0),"offset_y" to num(-2.0,2.0),"scale" to num(.01,8.0),"rotation" to num(-360.0,360.0),"opacity" to num(0.0,1.0),"volume" to num(0.0,5.0))),
        t("background_set","Set a main clip's native background without cropping: blur, solid color, none or inherit project. No file paths.",write=true,required=listOf("clip_id","kind"),fields=arrayOf("clip_id" to str(),"kind" to enum("blur","color","none","inherit"),"level" to int(1,4),"color" to str(7))),
        t("clip_split","Split a native clip at an absolute timeline time.",write=true,required=listOf("clip_id","time_us"),fields=arrayOf("clip_id" to str(),"time_us" to time())),
        t("clip_trim","Trim the head or tail by a signed delta in microseconds.",write=true,required=listOf("clip_id","edge","delta_us"),fields=arrayOf("clip_id" to str(),"edge" to enum("head","tail"),"delta_us" to int(-120000000,120000000))),
        t("clip_speed","Set constant playback speed.",write=true,required=listOf("clip_id","speed"),fields=arrayOf("clip_id" to str(),"speed" to num(.1,10.0))),
        t("layer_move","Move an overlay/audio clip, or reorder main clip by index.",write=true,required=listOf("clip_id"),fields=arrayOf("clip_id" to str(),"time_us" to time(),"track_id" to str(),"main_index" to int(0,10000))),
        t("layer_duplicate","Duplicate a native clip.",write=true,required=listOf("clip_id"),fields=arrayOf("clip_id" to str())),
        t("layer_remove","Remove the selected native clip. Undo is available.",write=true,required=listOf("clip_id"),fields=arrayOf("clip_id" to str())),
        t("keyframe_add","Set or replace a native property key at time_us.",write=true,required=listOf("clip_id","time_us","property","value"),fields=arrayOf("clip_id" to str(),"time_us" to time(),"property" to enum("offsetX","offsetY","scale","rotation","opacity","volume"),"value" to num(-360.0,360.0))),
        t("effect_list","Get the runtime's genuine effect/filter/transition/audio package catalog.",required=listOf("kind"),fields=arrayOf("kind" to enum("effect","filter","transition","audio"))),
        t("effect_search","Search or page through actual installed native package IDs/names/categories. Returns compact results; use effect_get before applying. Omit query to browse; next_offset is null on the last page.",required=listOf("kind"),fields=arrayOf("kind" to enum("effect","filter","transition","audio"),"query" to str(120),"category" to str(80),"limit" to int(1,50),"offset" to int(0,10000))),
        t("effect_get","Get one package, with real parameter min/max/default.",required=listOf("kind","effect_id"),fields=arrayOf("kind" to enum("effect","filter","transition","audio"),"effect_id" to str())),
        t("filter_list","List the native filter packages."),
        t("layer_effect_add","Apply a verified native effect to a clip without removing other effects.",write=true,required=listOf("clip_id","effect_id"),fields=arrayOf("clip_id" to str(),"effect_id" to str(),"params" to obj())),
        t("layer_effect_update","Update an existing native effect's parameters.",write=true,required=listOf("clip_id","effect_id","params"),fields=arrayOf("clip_id" to str(),"effect_id" to str(),"params" to obj())),
        t("layer_effect_remove","Remove the last matching native video effect/filter from one clip, preserving other effects and their parameters.",write=true,required=listOf("clip_id","effect_id"),fields=arrayOf("clip_id" to str(),"effect_id" to str())),
        t("filter_apply","Apply a native filter.",write=true,required=listOf("clip_id","effect_id"),fields=arrayOf("clip_id" to str(),"effect_id" to str(),"params" to obj())),
        t("transition_add","Set native transition on the cut into a clip.",write=true,required=listOf("clip_id","effect_id","duration_us"),fields=arrayOf("clip_id" to str(),"effect_id" to str(),"duration_us" to int(100000,5000000))),
        t("audio_analyze_beats","Detect sound onsets from a user-imported audio clip; returns native source and timeline beat times.",required=listOf("clip_id"),fields=arrayOf("clip_id" to str(),"dense" to bool())),
        t("auto_edit_plan","Analyze the current native timeline and real imported audio, then preview an offline style plan. Read-only; returns plan_id, revision, exact proposed shot timings, onset estimates and notes.",required=listOf("style"),fields=arrayOf("style" to enum("beat_cut","cinematic","glow"),"audio_clip_id" to str(),"retime_images" to bool(),"strong_punch" to bool())),
        t("auto_edit_apply","Apply the most recently previewed plan by plan_id at its exact revision, as one native Batch/undo step. Existing sources and other layers are retained.",write=true,required=listOf("plan_id"),fields=arrayOf("plan_id" to str())),
        t("undo","Undo one native edit.",write=true),
        t("redo","Redo one native edit.",write=true),
        t("project_export","Start a native MP4 export with bounded resolution/FPS.",required=listOf("revision","resolution","fps"),fields=arrayOf("revision" to str(),"resolution" to int(480,2160),"fps" to int(24,60),"bitrate_kbps" to int(0,120000))),
        t("export_status","Get current export job status.",required=listOf("export_id"),fields=arrayOf("export_id" to str())),
        t("export_download","Read one ordered chunk of a finished export.",required=listOf("export_id","offset"),fields=arrayOf("export_id" to str(),"offset" to int(0,2147483648L),"length" to int(1,262144))),
        t("export_cancel","Cancel only the export started by this connection.",required=listOf("export_id"),fields=arrayOf("export_id" to str()))
    )
}

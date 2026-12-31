// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import org.json.JSONObject
import java.net.URI
import java.net.HttpURLConnection

/** Explicit user-selected public HTTPS origin. No redirect, media, file upload, or silent auth. */
object TemplateCommunity {
    fun origin(raw: String): String {
        val u = URI(raw.trim()).normalize()
        require(u.scheme.equals("https",true) && !u.host.isNullOrBlank() && u.rawUserInfo==null && u.rawQuery==null && u.rawFragment==null && (u.rawPath.isNullOrEmpty() || u.rawPath=="/")) { "Enter a public HTTPS server origin, without a path" }
        require(u.port==-1 || u.port in 1..65535) { "Invalid port" }
        return "https://" + u.rawAuthority
    }
    private fun request(server:String, path:String, method:String="GET", body:JSONObject?=null, token:String?=null):JSONObject {
        val c = URI(origin(server)+path).toURL().openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects=false; c.connectTimeout=7000;c.readTimeout=10000;c.requestMethod=method
            c.setRequestProperty("Accept","application/json")
            if(token!=null){
                require(token.length in 24..512 && token.none{it.code<32 || it.code==127}) { "Invalid publishing token" }
                c.setRequestProperty("Authorization","Bearer "+token)
            }
            if(body!=null){
                val bytes=body.toString().toByteArray(Charsets.UTF_8)
                require(bytes.size<=SlotTemplate.MAX_BYTES)
                c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(bytes.size)
                c.outputStream.use { it.write(bytes) }
            }
            val status=c.responseCode
            if(status !in 200..299) error("Community server returned HTTP $status")
            val data=c.inputStream.use { inp ->
                val out=java.io.ByteArrayOutputStream();val b=ByteArray(8192)
                while(true){ val n=inp.read(b);if(n<0)break;require(out.size()+n<=524288){"Community reply too large"};out.write(b,0,n) };out.toString("UTF-8")
            }
            return JSONObject(data)
        } finally { c.disconnect() }
    }
    fun browse(server:String,offset:Int=0):Pair<List<CommunityEntry>,Int?> {
        require(offset in 0..10000)
        val data=request(server,"/v1/templates?limit=30&offset=$offset")
        val list=data.getJSONArray("templates");require(list.length()<=30)
        val entries = (0 until list.length()).map { n -> val row=list.getJSONObject(n); val id=row.getString("id");require(id.matches(Regex("[a-f0-9]{32}")));CommunityEntry(id,TemplateCodec.fromJson(row.getJSONObject("recipe"))) }
        val next=if(data.isNull("next_offset"))null else data.getInt("next_offset").also { require(it>offset&&it<=10000) }
        return entries to next
    }
    fun browseSlots(server:String,offset:Int=0):Pair<List<Pair<String,JSONObject>>,Int?> {
        require(offset in 0..10000)
        val data=request(server,"/v1/templates?schema=2&limit=10&offset=$offset")
        val list=data.getJSONArray("templates");require(list.length()<=10)
        val entries=(0 until list.length()).mapNotNull { n ->
            val row=list.getJSONObject(n);val id=row.getString("id");require(id.matches(Regex("[a-f0-9]{32}")))
            val recipe=row.getJSONObject("recipe")
            if(recipe.optInt("schema")!=2)null else id to SlotTemplate.decode(recipe.toString())
        }
        return entries to if(data.isNull("next_offset"))null else data.getInt("next_offset").also{require(it>offset&&it<=10000)}
    }
    fun publishSlots(server:String,token:String,recipe:JSONObject):String =
        request(server,"/v1/templates","POST",SlotTemplate.decode(recipe.toString()),token).getString("id").also{require(it.matches(Regex("[a-f0-9]{32}")))}
    /** Anonymous per-publisher credential. Open signup is an opt-in server setting. */
    fun createPublisher(server:String):Pair<String,String> {
        if(!request(server,"/health").optBoolean("open_signup",false)) error("This server requires an invite token")
        val result=request(server,"/v1/publishers","POST",JSONObject())
        val id=result.getString("publisher_id");val secret=result.getString("token")
        require(id.matches(Regex("[a-f0-9]{32}")) && secret.matches(Regex("[A-Za-z0-9_-]{32,128}"))) { "Invalid credential response" }
        return id to secret
    }
    fun publish(server:String,token:String,recipe:TemplateRecipe):String {
        val clean=TemplateCodec.decode(TemplateCodec.encode(recipe))
        return request(server,"/v1/templates","POST",TemplateCodec.json(clean),token).getString("id").also { require(it.matches(Regex("[a-f0-9]{32}"))) }
    }
    fun report(server:String,id:String,reason:String){
        require(id.matches(Regex("[a-f0-9]{32}")) && reason.length in 1..240)
        request(server,"/v1/reports","POST",JSONObject().put("id",id).put("reason",reason))
    }
}

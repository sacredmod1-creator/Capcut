// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import java.net.HttpURLConnection
import java.net.URI
import java.net.Socket
import org.json.JSONObject

fun main(){
    var checks=0
    var invoked=0
    val server=LocalMcpServer(McpTools.all){name,args ->
        invoked++
        if(name=="project_get")JSONObject().put("project_id","test").put("revision","1")
        else if(name=="project_preview")JSONObject().put("image_base64","YWJj").put("width",2)
        else JSONObject().put("name",name)
    }
    fun assertTrue(b:Boolean,msg:String){check(b){msg};checks++;println("PASS $msg")}
    data class Reply(val http:Int,val body:String)
    fun req(body:String,path:String=server.url,method:String="POST",origin:String?=null,extraHeaders:Map<String,String> = emptyMap()):Reply {
        val c=URI(path).toURL().openConnection() as HttpURLConnection
        c.requestMethod=method;c.connectTimeout=2000;c.readTimeout=5000
        origin?.let{c.setRequestProperty("Origin",it)}
        extraHeaders.forEach{(k,v)->c.setRequestProperty(k,v)}
        if(method=="POST"){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toByteArray())}}
        val status=c.responseCode
        val content=(if(status>=400)c.errorStream else c.inputStream)?.bufferedReader()?.use{it.readText()}?:""
        c.disconnect();return Reply(status,content)
    }
    fun raw(headers:String,body:String=""):Int {
        Socket("127.0.0.1",server.port).use { socket ->
            socket.soTimeout=4000
            socket.getOutputStream().write((headers+"\r\n\r\n"+body).toByteArray())
            socket.getOutputStream().flush()
            return socket.getInputStream().bufferedReader().readLine().split(" ")[1].toInt()
        }
    }
    val path=URI(server.url).rawPath
    fun rpc(m:String,p:JSONObject=JSONObject()):String=JSONObject().put("jsonrpc","2.0").put("id",1).put("method",m).put("params",p).toString()
    fun call(n:String,a:JSONObject=JSONObject()):Reply=req(rpc("tools/call",JSONObject().put("name",n).put("arguments",a)))
    fun result(r:Reply)=JSONObject(r.body).getJSONObject("result")
    fun modern(method:String,params:JSONObject=JSONObject(),version:String=McpWire.MODERN):String =
        rpc(method,params.put("_meta",McpWire.clientMeta("test-client").put(McpWire.VERSION,version)))
    fun mh(method:String,name:String?=null,version:String=McpWire.MODERN):Map<String,String> =
        mapOf("MCP-Protocol-Version" to version,"Mcp-Method" to method,"Accept" to "application/json, text/event-stream") +
            (name?.let{mapOf("Mcp-Name" to it)} ?: emptyMap())
    fun mreq(method:String,params:JSONObject=JSONObject(),name:String?=null):Reply =
        req(modern(method,params),extraHeaders=mh(method,name))
    fun code(reply:Reply)=JSONObject(reply.body).getJSONObject("error").getInt("code")
    try{
        assertTrue(req(rpc("initialize")).http==200,"MCP initialize")
        val chunkBody = rpc("initialize")
        val chunk = chunkBody.length.toString(16)+"\r\n"+chunkBody+"\r\n0\r\n\r\n"
        val ch = "POST $path HTTP/1.1\r\nHost: localhost\r\nContent-Type: application/json\r\nTransfer-Encoding: chunked"
        assertTrue(raw(ch,chunk)==200,"Proxy chunked JSON accepted")
        assertTrue(raw(ch+"\r\nContent-Length: 2",chunk)==400,"Ambiguous transfer framing rejected")
        assertTrue(raw(ch,"c0001\r\n")==413,"Oversized chunk rejected before allocation")
        assertTrue(raw(ch,"2;bad=x\r\n{}\r\n0\r\n\r\n")==400,"Unexpected chunk extensions rejected")
        assertTrue(BundledTunnel.findOrigin("| https://good-test.trycloudflare.com |")=="https://good-test.trycloudflare.com","Daemon startup URL parsed")
        assertTrue(BundledTunnel.findOrigin("https://good-test.trycloudflare.com.evil.test")==null,"Lookalike daemon hostname rejected")
        var probeCount = 0
        var testChild: Process? = null
        val tunnel = BundledTunnel(server.url, { ProcessBuilder("sh","-c","printf '| https://good-test.trycloudflare.com |\\n'; exec sleep 20").redirectErrorStream(true).start().also { testChild=it } }, { host, local ->
            probeCount++
            host.startsWith("https://good-test.") && local==server.url
        }, timeoutMs=3000,lifetimeMs=5000)
        tunnel.start()
        repeat(40) { if(tunnel.snapshot.url==null)Thread.sleep(100) }
        assertTrue(tunnel.snapshot.url=="https://good-test.trycloudflare.com"+path && probeCount>0,"URL exposed only after verified probe")
        tunnel.close()
        assertTrue(tunnel.snapshot.url==null && tunnel.snapshot.status=="Stopped","Stop removes remote capability")
        assertTrue(testChild?.waitFor(2,java.util.concurrent.TimeUnit.SECONDS)==true,"Stop terminates daemon process")
        val bad = BundledTunnel(server.url,{ ProcessBuilder("sh","-c","printf '| https://bad-test.trycloudflare.com |\\n'; exec sleep 20").start() }, { _,_ -> false },timeoutMs=1000,lifetimeMs=5000)
        bad.start();Thread.sleep(1800)
        assertTrue(bad.snapshot.url==null && bad.snapshot.status.contains("did not connect"),"Failed probe never exposes a link")
        bad.close()

        assertTrue(result(req(rpc("initialize"))).getJSONObject("serverInfo").getString("name")=="EmoCut Native MCP","EmoCut branding")
        assertTrue(result(req(rpc("initialize"))).getString("instructions").contains("AGPL"),"Remote corresponding source offer")
        val legit="https://example-random-tunnel.trycloudflare.com"
        assertTrue(QuickTunnel.endpoint(legit,server.url)==legit+path,"Quick Tunnel retains private capability")
        assertTrue(QuickTunnel.endpoint(legit+"/",server.url)==legit+path,"Quick Tunnel accepts trailing slash")
        listOf("http://example.trycloudflare.com","https://example.trycloudflare.com.evil.test","https://example.trycloudflare.com@evil.test","https://example.trycloudflare.com:443","https://example.trycloudflare.com/mcp","https://example.trycloudflare.com?x=1","https://example.trycloudflare.com#x","https://evil.test").forEach {
            assertTrue(QuickTunnel.endpoint(it,server.url)==null,"Reject invalid public origin")
        }
        assertTrue(QuickTunnel.endpoint(legit,"http://127.0.0.1:8765/mcp")==null,"Reject local path without capability")
        assertTrue(QuickTunnel.command(8765)=="cloudflared tunnel --url http://127.0.0.1:8765 --protocol http2","Exact loopback-only tunnel command")

        assertTrue(result(req(rpc("initialize"))).getString("protocolVersion")=="2025-03-26","Protocol version")
        assertTrue(req("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}").http==202,"Initialized notification")
        val listed=result(req(rpc("tools/list"))).getJSONArray("tools")
        assertTrue(listed.length()==McpTools.all.size&&listed.length()>=30,"Complete declared native tool list")
        assertTrue((0 until listed.length()).all{!listed.getJSONObject(it).getJSONObject("inputSchema").getBoolean("additionalProperties")},"Strict top-level schemas")
        assertTrue(req(rpc("tools/list"),"http://127.0.0.1:${server.port}/mcp").http==404,"Missing capability rejected")
        assertTrue(raw("POST $path HTTP/1.1\r\nHost: localhost\r\nOrigin: https://example.org\r\nContent-Type: application/json\r\nContent-Length: 2","{}")==403,"Browser Origin rejected")
        assertTrue(req("",method="GET").http==405,"Unsupported SSE GET explicitly refused")
        assertTrue(req("not json").http==400,"Malformed JSON rejected")
        assertTrue(req(rpc("unknown")).body.contains("-32601"),"Unknown method rejected")
        assertTrue(call("no-such-tool").body.contains("-32602"),"Unknown tool rejected")
        assertTrue(result(call("project_get")).getBoolean("isError"),"Missing project scope rejected")
        assertTrue(result(call("project_get",JSONObject().put("project_id","test").put("path","/etc/passwd"))).getBoolean("isError"),"Unexpected path rejected")
        assertTrue(result(call("project_settings",JSONObject().put("project_id","test").put("revision","1").put("width",999999).put("height",1920).put("fps",30))).getBoolean("isError"),"Bounded canvas argument")
        assertTrue(result(call("layer_update",JSONObject().put("project_id","test").put("revision","1").put("clip_id","c1").put("scale","2"))).getBoolean("isError"),"String cannot substitute for number")
        assertTrue(result(call("keyframe_add",JSONObject().put("project_id","test").put("revision","1").put("clip_id","c1").put("time_us",0).put("property","arbitrary").put("value",1))).getBoolean("isError"),"Unauthorised key property rejected")
        assertTrue(result(call("auto_edit_plan",JSONObject().put("project_id","test").put("style","fake"))).getBoolean("isError"),"Unknown Auto Edit style rejected")
        assertTrue(result(call("auto_edit_apply",JSONObject().put("project_id","test").put("plan_id","p"))).getBoolean("isError"),"Auto Edit requires current revision")
        assertTrue(result(call("auto_edit_apply",JSONObject().put("project_id","test").put("revision","1").put("plan_id","p").put("commands","[]"))).getBoolean("isError"),"Auto Edit rejects arbitrary command payloads")
        assertTrue(result(call("background_set",JSONObject().put("project_id","test").put("revision","1").put("clip_id","c").put("kind","image").put("path","/private.jpg"))).getBoolean("isError"),"Background rejects arbitrary paths")
        assertTrue(result(call("background_set",JSONObject().put("project_id","test").put("revision","1").put("clip_id","c").put("kind","blur").put("level",8))).getBoolean("isError"),"Background level bounded")
        assertTrue(result(call("layer_effect_remove",JSONObject().put("project_id","test").put("clip_id","c").put("effect_id","x"))).getBoolean("isError"),"Effect removal requires revision")
        for(v in McpWire.LEGACY) {
            assertTrue(result(req(rpc("initialize",JSONObject().put("protocolVersion",v)))).getString("protocolVersion")==v,"Legacy negotiation $v")
            assertTrue(req(rpc("tools/list"),extraHeaders=mapOf("MCP-Protocol-Version" to v)).http==200,"Legacy revision header $v")
        }
        assertTrue(result(req(rpc("initialize",JSONObject().put("protocolVersion","2030-01-01")))).getString("protocolVersion")==McpWire.LEGACY.first(),"Unsupported legacy offers newest compatible handshake")
        assertTrue(req(rpc("tools/list"),extraHeaders=mapOf("MCP-Protocol-Version" to "2030-01-01")).http==400,"Unsupported legacy revision rejected")
        val discovery=mreq("server/discover")
        assertTrue(discovery.http==200 && QuickTunnel.validDiscovery(JSONObject(discovery.body)),"Modern stateless discovery over HTTP")
        assertTrue(result(discovery).getJSONArray("supportedVersions").length()==4 && result(discovery).getInt("ttlMs")==0 && result(discovery).getString("cacheScope")=="private","Modern versions and private no-cache discovery")
        assertTrue(!QuickTunnel.validDiscovery(JSONObject().put("id",1).put("result",JSONObject().put("serverInfo",McpWire.serverInfo()))),"Legacy response cannot verify modern tunnel")
        val ml=result(mreq("tools/list"))
        assertTrue(ml.getString("resultType")=="complete" && ml.getJSONArray("tools").length()==listed.length(),"Modern tool list")
        val map=(0 until listed.length()).associate{val t=listed.getJSONObject(it);t.getString("name") to t.getJSONObject("annotations")}
        assertTrue(map.getValue("effect_search").getBoolean("readOnlyHint") && !map.getValue("project_settings").getBoolean("readOnlyHint") && map.getValue("project_settings").getBoolean("destructiveHint"),"Conservative discovery annotations")
        assertTrue(code(req(modern("tools/list"),extraHeaders=mh("server/discover")))==-32020,"Modern method header mismatch rejected")
        assertTrue(code(req(modern("tools/list"),extraHeaders=mh("tools/list",version="2030-01-01")))==-32020,"Modern version mismatch rejected")
        assertTrue(code(req(modern("tools/list",version="2030-01-01"),extraHeaders=mh("tools/list",version="2030-01-01")))==-32022,"Unsupported modern version rejected")
        assertTrue(code(req(modern("tools/list")))==-32020,"Modern metadata cannot silently downgrade")
        val missingCaps=rpc("tools/list",JSONObject().put("_meta",JSONObject().put(McpWire.VERSION,McpWire.MODERN)))
        assertTrue(code(req(missingCaps,extraHeaders=mh("tools/list")))==-32602,"Modern client capabilities required")
        val cargs=JSONObject().put("name","project_get").put("arguments",JSONObject().put("project_id","test"))
        assertTrue(code(mreq("tools/call",cargs,"project_preview"))==-32020,"Tool-name routing mismatch rejected")
        assertTrue(code(mreq("tools/call",cargs,null))==-32020,"Missing tool-name routing rejected")
        assertTrue(code(mreq("tools/call",cargs.put("requestState","resume"),"project_get"))==-32602,"Unsupported continuation cannot repeat mutation")
        cargs.remove("requestState")
        assertTrue(req(modern("tools/call",cargs).let{JSONObject(it).also{j->j.remove("id")}.toString()},extraHeaders=mh("tools/call","project_get")).http==400,"Modern notifications rejected")
        assertTrue(mreq("ping").http==404,"Modern legacy ping not advertised")
        assertTrue(req(JSONObject(modern("tools/list")).put("id",JSONObject.NULL).toString(),extraHeaders=mh("tools/list")).http==400,"Null ID rejected")
        assertTrue(req(JSONObject(modern("tools/list")).put("id",1.5).toString(),extraHeaders=mh("tools/list")).http==400,"Fractional ID rejected")
        assertTrue(result(mreq("tools/call",JSONObject().put("name","effect_search").put("arguments",JSONObject().put("project_id","test").put("kind","effect").put("limit",51)),"effect_search")).getBoolean("isError"),"Search limit bounded")
        val remoteUrl=legit+path
        assertTrue(JSONObject(McpClientConfig.httpJson(remoteUrl)).getJSONObject("mcpServers").getJSONObject("emocut").getString("url")==remoteUrl,"Private HTTP client config")
        assertTrue(JSONObject(McpClientConfig.openAiToolJson(remoteUrl)).getString("require_approval")=="always","OpenAI config requires approval")
        assertTrue(runCatching{McpClientConfig.httpJson(remoteUrl+"?x=1")}.isFailure && runCatching{McpClientConfig.openAiToolJson("https://evil.test"+path)}.isFailure,"Config rejects altered endpoints")
        assertTrue(invoked==0,"Invalid calls never enter handler")
        assertTrue(!result(call("project_get",JSONObject().put("project_id","test"))).getBoolean("isError")&&invoked==1,"Valid call reaches handler exactly once")
        assertTrue(result(call("project_preview",JSONObject().put("project_id","test").put("time_us",0))).getJSONArray("content").getJSONObject(0).getString("type")=="image","Image content returned natively")
        assertTrue(req("{\"jsonrpc\":\"2.0\",\"method\":\"tools/call\",\"params\":{\"name\":\"project_get\"}}").http==400&&invoked==2,"Notification cannot edit or invoke handler")
        val modernCall=JSONObject().put("name","project_get").put("arguments",JSONObject().put("project_id","test"))
        val encoded="=?base64?"+java.util.Base64.getEncoder().encodeToString("project_get".toByteArray())+"?="
        assertTrue(result(mreq("tools/call",modernCall,encoded)).getString("resultType")=="complete"&&invoked==3,"Modern encoded tool routing and exactly one handler invocation")
        val shapes=listOf("square","circle","triangle","parallelogram","trapezoid","line","arrow","star","heart","hexagon","diamond",
            "roundedrectangle","ellipse","pentagon","octagon","chevron","blockarrow","plus","crescent","ring","sparkle","lightning","speechbubble","rectangle")
        fun shapeArgs(id:String)=JSONObject().put("project_id","test").put("revision","1").put("kind","shape")
            .put("time_us",0).put("duration_us",1_000_000).put("shape",id)
        val shapeBefore=invoked
        assertTrue(result(call("layer_add",shapeArgs("invalid-shape"))).getBoolean("isError")&&invoked==shapeBefore,"Unknown shape cannot enter native handler")
        for(id in shapes) assertTrue(!result(call("layer_add",shapeArgs(id))).getBoolean("isError"),"MCP editable shape $id accepted")
        assertTrue(invoked==shapeBefore+shapes.size,"Every registered shape dispatched exactly once")
        assertTrue(raw("POST $path HTTP/1.1\r\nHost: localhost\r\nContent-Type: application/json\r\nContent-Length: 786433")==413,"Oversized request rejected")
    }finally{server.close()}
    assertTrue(!server.active,"Stop revokes capability")
    assertTrue(runCatching{req(rpc("tools/list"))}.fold({ it.http != 200 }, { true }),"Closed server rejects capability even during socket shutdown")
    // Real wire concurrency: a partial connection and a slow native operation must
    // not prevent unrelated discovery. Project invocations remain serialized.
    val entered=java.util.concurrent.CountDownLatch(1)
    val release=java.util.concurrent.CountDownLatch(1)
    val calls=java.util.concurrent.atomic.AtomicInteger(0)
    val compat=LocalMcpServer(McpTools.all) { _,_ ->
        val count=calls.incrementAndGet()
        if(count==1){entered.countDown();check(release.await(4,java.util.concurrent.TimeUnit.SECONDS))}
        JSONObject().put("fixture",true)
    }
    val partial=Socket("127.0.0.1",compat.port)
    var first:Thread?=null
    var second:Thread?=null
    try {
        partial.getOutputStream().write("POST ".toByteArray())
        partial.getOutputStream().flush()
        val hello=req(rpc("initialize"),path=compat.url)
        assertTrue(hello.http==200,"Partial HTTP header cannot block MCP handshake")
        val args=rpc("tools/call",JSONObject().put("name","project_get").put("arguments",JSONObject().put("project_id","fixture")))
        first=Thread{runCatching{req(args,path=compat.url)}}.apply{start()}
        assertTrue(entered.await(2,java.util.concurrent.TimeUnit.SECONDS),"Slow project handler entered")
        second=Thread{runCatching{req(args,path=compat.url)}}.apply{start()}
        Thread.sleep(50)
        assertTrue(req(rpc("tools/list"),path=compat.url).http==200,"Tool discovery remains live during a slow serialized edit")
        assertTrue(calls.get()==1,"Concurrent project handlers are serialized")
        release.countDown();first?.join(3000);second?.join(3000)
        assertTrue(calls.get()==2,"Queued project invocation executes only after lock released")
        val before=compat.diagnostics
        assertTrue(req(rpc("initialize"),path=compat.url,extraHeaders=mapOf("X-EmoCut-Health-Probe" to "1")).http==200 && compat.diagnostics==before,"Built-in health probe excluded from client counters")
        assertTrue(before.discovered>=1&&before.listed>=1,"Only fixed connection diagnostics counted")
    }finally{release.countDown();compat.close();partial.close();first?.join(3000);second?.join(3000)}
    val bounded=LocalMcpServer(McpTools.all){_,_->JSONObject()}
    val held=mutableListOf<Socket>()
    try {
        repeat(12) {
            held.add(Socket("127.0.0.1",bounded.port).apply{soTimeout=2000;getOutputStream().write("POST ".toByteArray());getOutputStream().flush()})
        }
        Thread.sleep(150)
        Socket("127.0.0.1",bounded.port).use { extra ->
            extra.soTimeout=2500
            assertTrue(runCatching{extra.getInputStream().read()}.fold({it==-1},{it is java.net.SocketException}),"Excess transport connection is closed instead of growing queue")
        }
        bounded.close()
        assertTrue(held.all{runCatching{it.getInputStream().read()}.fold({n->n==-1},{e->e is java.net.SocketException})},"Stop closes all active and queued sockets")
    }finally{bounded.close();held.forEach{runCatching{it.close()}}}
    println("$checks checks passed. Host transport only; no Android renderer exercised.")
}

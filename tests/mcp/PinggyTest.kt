// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import com.jcraft.jsch.HostKeyRepository
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.json.JSONObject

fun main(args:Array<String>) {
    if(args.contentEquals(arrayOf("--live-synthetic"))) {
        // Opt-in CI smoke only: disposable local JSON-RPC fixture, no project,
        // media, credentials, native actions or secrets in logs.
        val local=LocalMcpServer(McpTools.all){_,_->throw McpProblem("Synthetic fixture refuses all tool calls")}
        val tunnel=PinggyTunnel(local.url,local.port,timeoutMs=45_000,lifetimeMs=75_000)
        val started=System.nanoTime()
        try {
            tunnel.start()
            val deadline=started+55_000_000_000L
            while(tunnel.snapshot.url==null&&System.nanoTime()<deadline) {
                val status=tunnel.snapshot.status
                if(status.contains("failed")||status.contains("did not verify")||status.contains("disconnected")) break
                Thread.sleep(200)
            }
            val remote=tunnel.snapshot.url?:error("Synthetic live relay did not verify; no speed/availability claim")
            val elapsed=(System.nanoTime()-started)/1_000_000
            check(RelayProvider.PINGGY.acceptsEndpoint(remote))
            check(QuickTunnel.checkLegacy(remote).startsWith("HTTP MCP test passed • 42 tools")) {
                "Synthetic Pinggy verified modern discovery, but legacy discovery failed"
            }
            println("PASS live Pinggy synthetic modern and legacy MCP discovery (42 tools); link verified in ${elapsed} ms on CI, not Android")
        } finally {
            tunnel.close();local.close()
            check(tunnel.snapshot.url==null&&!local.active)
        }
        return
    }
    if(args.size==2) { // isolated synthetic fixture only, not a production provider input
        val port=args[0].toInt(); val pin=args[1]
        val bad=PinggySsh.session("127.0.0.1",port,"SHA256:"+Base64.getEncoder().withoutPadding().encodeToString(ByteArray(32)))
        try { check(runCatching { bad.connect(6000) }.isFailure){"Wrong host pin accepted"} }
        finally { bad.disconnect() }
        val local=LocalMcpServer(McpTools.all){_,_->JSONObject().put("fixture",true)}
        val gate=java.util.concurrent.atomic.AtomicBoolean(false)
        val probed=CountDownLatch(1)
        val tunnel=PinggyTunnel(local.url,local.port,
            probe={_,_->probed.countDown();gate.get()},timeoutMs=15_000,lifetimeMs=30_000,
            sessionFactory={PinggySsh.session("127.0.0.1",port,pin)})
        try {
            tunnel.start()
            // Capability only travels via a private synthetic subprocess pipe.
            println(java.net.URI(local.url).rawPath);System.out.flush()
            check(probed.await(10,TimeUnit.SECONDS))
            check(tunnel.snapshot.url==null){"Unverified capability exposed"}
            check(readlnOrNull()=="done")
            gate.set(true)
            repeat(30){if(tunnel.snapshot.url==null)Thread.sleep(100)}
            check(tunnel.snapshot.url=="https://fixture.run.pinggy-free.link"+java.net.URI(local.url).rawPath)
            check(tunnel.remainingMs in 1..30_000)
            tunnel.close()
            check(tunnel.snapshot.url==null&&tunnel.snapshot.status=="Stopped")
        } finally {tunnel.close();local.close()}
        return
    }
    var checks=0
    fun ok(test:Boolean,label:String){check(test){label};checks++;println("PASS $label")}
    val local="http://127.0.0.1:8765/s/"+"a".repeat(64)+"/mcp"
    val good=listOf("https://abc-1.run.pinggy-free.link","https://abc.a.free.pinggy.link","https://abc.a.pinggy.link")
    for(base in good) {
        val url=RelayProvider.PINGGY.endpoint(base,local)
        ok(url==base+java.net.URI(local).rawPath,"Documented Pinggy HTTPS hostname")
        ok(url!=null&&RelayProvider.PINGGY.acceptsEndpoint(url)&&!RelayProvider.CLOUDFLARE.acceptsEndpoint(url),"Provider-specific endpoint")
        ok(url!=null&&JSONObject(McpClientConfig.httpJson(url)).getJSONObject("mcpServers").getJSONObject("emocut").getString("url")==url,"Pinggy private client config")
    }
    listOf("http://abc.run.pinggy-free.link","https://abc.run.pinggy-free.link.evil.test","https://abc.run.pinggy-free.link@evil.test",
        "https://abc.run.pinggy-free.link:443","https://abc.run.pinggy-free.link?anything","https://abc.run.pinggy-free.link/path",
        "https://abc.a.pinggy.link.evil.test","https://evil.test","https://abc.trycloudflare.com").forEach {
        ok(RelayProvider.PINGGY.endpoint(it,local)==null,"Reject altered or wrong relay origin")
    }
    ok(RelayProvider.PINGGY.endpoint(good.first(),"http://8.8.8.8:8765/s/"+"a".repeat(64)+"/mcp")==null,"Relay only uses local loopback")
    ok(PinggyOriginOutput.findOrigin("  https://fixture.run.pinggy-free.link\u001b[0m  ")=="https://fixture.run.pinggy-free.link","ANSI CLI output parsed")
    ok(PinggyOriginOutput.findOrigin("https://fixture.run.pinggy-free.link.evil.test")==null,"Spoofed SSH output rejected")
    ok(PinggyOriginOutput.findOrigin("https://fixture.run.pinggy-free.link/path")==null,"Wrong URL path rejected in output")
    val seen=mutableListOf<String>()
    val output=PinggyOriginOutput { seen.add(it) }
    output.write(("x".repeat(5000)+" https://abc.a.pinggy.link\n").toByteArray())
    output.write("https://fixture.run.pinggy-free.link\n".toByteArray())
    ok(seen==listOf("https://fixture.run.pinggy-free.link"),"Oversized SSH output discarded")
    val rsaPrefix=byteArrayOf(0,0,0,7,115,115,104,45,114,115,97)
    val key=rsaPrefix+ByteArray(64){it.toByte()}
    val digest=Base64.getEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(key))
    val repo=PinnedSshHostKey("free.pinggy.io",443,"SHA256:"+digest)
    ok(repo.check("[free.pinggy.io]:443",key)==HostKeyRepository.OK,"Pinned exact host key accepted")
    ok(repo.check("wrong-host.example",key)==HostKeyRepository.CHANGED,"Wrong host rejected")
    ok(repo.check("[free.pinggy.io]:443",key+0)==HostKeyRepository.CHANGED,"Altered host key rejected")
    ok(PinnedSshHostKey("free.pinggy.io",443,PinggySsh.PIN).check("[free.pinggy.io]:443",key)==HostKeyRepository.CHANGED,"Real provider pin rejects synthetic key")
    val ssh=PinggySsh.session()
    ok(ssh.getConfig("StrictHostKeyChecking")=="yes"&&ssh.getConfig("server_host_key")=="rsa-sha2-512,rsa-sha2-256","Strict SSH pin configuration (no weak RSA SHA-1)")
    ssh.disconnect()
    println("$checks relay policy checks passed (no external relay contacted)")
}

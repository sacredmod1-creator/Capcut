// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.UserInfo
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Pinned SSH host identity; fail closed rather than trusting first use.
 * SSH RSA host key fingerprint published at https://pinggy.io/help/.
 */
internal class PinnedSshHostKey(private val host:String,private val port:Int,private val sha256:String) : HostKeyRepository {
    private val expected=Base64.getDecoder().decode(sha256.removePrefix("SHA256:"))
    init { require(expected.size==32) }
    override fun check(name:String,key:ByteArray):Int =
        if((name==host || name=="[$host]:$port") &&
            key.size>=15 && key.copyOfRange(0,11).contentEquals(byteArrayOf(0,0,0,7,115,115,104,45,114,115,97)) &&
            MessageDigest.isEqual(expected,MessageDigest.getInstance("SHA-256").digest(key))) HostKeyRepository.OK
        else HostKeyRepository.CHANGED
    override fun add(hostkey:HostKey,userinfo:UserInfo?) { throw IllegalStateException("SSH host key must match pinned identity") }
    override fun remove(host:String?,type:String?) {}
    override fun remove(host:String?,type:String?,key:ByteArray?) {}
    override fun getKnownHostsRepositoryID()="EmoCut pinned SSH relay"
    override fun getHostKey():Array<HostKey> = emptyArray()
    override fun getHostKey(host:String?,type:String?):Array<HostKey> = emptyArray()
}

/** One fixed SSH tunnel: no external terminal, agent, SFTP, arbitrary command or
 * user credentials. Only the provider's HTTPS-option exec channel is opened.
 * Testable constructor for synthetic SSH fixtures is internal, not user input.
 */
internal object PinggySsh {
    const val HOST="free.pinggy.io"
    const val PORT=443
    const val PIN="SHA256:nFd5rfJMGuZXvfeRzJ/BtT3TfksAxTWMajcrHRcI7AM"
    const val COMMAND="x:https"
    fun session(host:String=HOST,port:Int=PORT,pin:String=PIN):Session {
        val jsch=JSch()
        jsch.hostKeyRepository=PinnedSshHostKey(host,port,pin)
        return jsch.getSession("http",host,port).apply {
            setConfig("StrictHostKeyChecking","yes")
            setConfig("server_host_key","rsa-sha2-512,rsa-sha2-256")
            // Restrict to standards-based JCE algorithms available on Android
            // API 29+. Do not load optional desktop/Bouncy Castle crypto or key agents.
            setConfig("kex","ecdh-sha2-nistp256,diffie-hellman-group14-sha256")
            setConfig("cipher.c2s","aes256-ctr,aes128-ctr")
            setConfig("cipher.s2c","aes256-ctr,aes128-ctr")
            setConfig("mac.c2s","hmac-sha2-256-etm@openssh.com,hmac-sha2-256")
            setConfig("mac.s2c","hmac-sha2-256-etm@openssh.com,hmac-sha2-256")
            setConfig("PreferredAuthentications","none,password")
            setConfig("compression.s2c","none")
            setConfig("compression.c2s","none")
            setPassword(ByteArray(0)) // Provider documents empty password/no account for free sessions.
            serverAliveInterval=15_000
            serverAliveCountMax=2
        }
    }
    fun forward(session:Session,localPort:Int):Int {
        require(localPort in 1..65535)
        // Requested remote port 0: one server-allocated reverse forward to this project's loopback MCP only.
        return session.setPortForwardingR("0:127.0.0.1:$localPort")
    }
    fun options(session:Session,out:OutputStream):ChannelExec =
        (session.openChannel("exec") as ChannelExec).apply {
            setCommand(COMMAND)
            // The provider requires a PTY for x:https; no interactive shell/stdin is exposed.
            setPty(true);setPtyType("dumb")
            setInputStream(null)
            setOutputStream(out,true)
            setErrStream(out,true)
        }
}

/** Parse only complete, bounded lines. Never retain or log daemon output. */
internal class PinggyOriginOutput(private val accept:(String)->Unit):OutputStream() {
    private val buffer=java.io.ByteArrayOutputStream(256)
    private var dropping=false
    @Synchronized override fun write(b:Int) {
        if(b==10 || b==13) {
            flushLine()
        } else if(!dropping) {
            if(buffer.size()>=4096){buffer.reset();dropping=true}
            else buffer.write(b)
        }
    }
    @Synchronized override fun write(b:ByteArray,off:Int,len:Int) { for(i in off until off+len)write(b[i].toInt() and 0xff) }
    private fun flushLine() {
        if(!dropping) findOrigin(buffer.toString("UTF-8"))?.let(accept)
        dropping=false;buffer.reset()
    }
    companion object {
        private val ansi=Regex("\u001B\\[[0-?]*[ -/]*[@-~]")
        private val url=Regex("https://[a-z0-9.-]+(?=\\s|\\||\"|$)")
        fun findOrigin(line:String):String?=url.findAll(ansi.replace(line,"")).map{it.value}
            .firstOrNull{RelayProvider.PINGGY.acceptsOrigin(it)}
    }
}

/** Disposable alternative HTTPS relay. Exactly one provider per bridge. */
internal class PinggyTunnel(
    private val localUrl:String, private val localPort:Int,
    private val probe:(String,String)->Boolean=QuickTunnel::check,
    private val timeoutMs:Long=90_000,private val lifetimeMs:Long=30*60_000,
    private val sessionFactory:()->Session={PinggySsh.session()}
):RemoteTunnel {
    @Volatile override var snapshot=BundledTunnel.Snapshot("Not started")
        private set
    private val started=AtomicBoolean(false)
    private val closed=AtomicBoolean(false)
    @Volatile private var session:Session?=null
    @Volatile private var channel:ChannelExec?=null
    @Volatile private var origin:String?=null
    @Volatile private var began=0L
    override val remainingMs:Long get(){
        val t=began
        return if(t==0L||closed.get())0L else (lifetimeMs-(System.nanoTime()-t)/1_000_000).coerceAtLeast(0L)
    }
    @Synchronized private fun publish(value:BundledTunnel.Snapshot){if(!closed.get())snapshot=value}
    override fun start() {
        if(closed.get()||!started.compareAndSet(false,true))return
        began=System.nanoTime()
        publish(BundledTunnel.Snapshot("Starting Pinggy SSH…"))
        thread(name="emocut-pinggy-relay",isDaemon=true) {
            val ssh=try{sessionFactory()}catch(_:Exception){publish(BundledTunnel.Snapshot("Pinggy SSH unavailable. Stop and retry."));return@thread}
            session=ssh
            try {
                if(closed.get())return@thread
                ssh.connect(12_000)
                if(closed.get())return@thread
                val forwarded=PinggySsh.forward(ssh,localPort)
                if(forwarded !in 1..65535 || closed.get())return@thread
                val exec=PinggySsh.options(ssh,PinggyOriginOutput { candidate->
                    if(origin==null&&!closed.get()&&RelayProvider.PINGGY.endpoint(candidate,localUrl)!=null)origin=candidate
                })
                channel=exec
                if(closed.get())return@thread
                exec.connect(8_000)
                var checkedAt=0L; var everVerified=false; var ready=false
                while(!closed.get()&&ssh.isConnected&&exec.isConnected) {
                    val elapsed=(System.nanoTime()-began)/1_000_000
                    if(elapsed>=lifetimeMs){publish(BundledTunnel.Snapshot("Temporary tunnel expired. Stop and start a new connection."));return@thread}
                    if(!everVerified&&elapsed>=timeoutMs){publish(BundledTunnel.Snapshot("Pinggy did not verify in time. Stop and retry."));return@thread}
                    val host=origin
                    if(host!=null&&(!ready||elapsed-checkedAt>=15_000)) {
                        if(!ready)publish(BundledTunnel.Snapshot("Verifying secure MCP link…"))
                        val ok=probe(host,localUrl)&&ssh.isConnected&&exec.isConnected&&remainingMs>0
                        checkedAt=elapsed;ready=ok
                        if(ok){everVerified=true;publish(BundledTunnel.Snapshot("Connected • verified",RelayProvider.PINGGY.endpoint(host,localUrl)))}
                        else publish(BundledTunnel.Snapshot("Waiting for Pinggy…"))
                    }
                    Thread.sleep(if(ready)1000 else 500)
                }
                publish(BundledTunnel.Snapshot("Pinggy disconnected. Stop and start again."))
            } catch(_:Exception) {
                publish(BundledTunnel.Snapshot("Pinggy SSH connection failed. Check internet or use Cloudflare after Stop."))
            } finally {
                runCatching{channel?.disconnect()}
                runCatching{ssh.disconnect()}
                session=null;channel=null;origin=null;began=0L
            }
        }
    }
    @Synchronized override fun close(){
        closed.set(true);snapshot=BundledTunnel.Snapshot("Stopped");origin=null
        // Disconnect immediately; a racing setup checks the closed flag again.
        runCatching{channel?.disconnect()}
        runCatching{session?.disconnect()}
    }
}

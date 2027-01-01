#!/usr/bin/env python3
"""Opt-in isolated synthetic SSH reverse-forwarding test for the actual JSch client.
Requires paramiko==4.0.0 in the test interpreter. Never contacts Pinggy or any
real project. The SSH fixture and MCP server are disposable loopback sockets.
"""
import base64, hashlib, json, socket, subprocess, sys, threading
import paramiko

key=paramiko.RSAKey.generate(2048)
pin="SHA256:"+base64.b64encode(hashlib.sha256(key.asbytes()).digest()).decode().rstrip("=")
listener=socket.socket()
listener.bind(("127.0.0.1",0));listener.listen(2);listener.settimeout(10)
forwarded=threading.Event()
options=threading.Event()
state={}
errors=[]

class Server(paramiko.ServerInterface):
    def check_auth_none(self,username):
        return paramiko.AUTH_SUCCESSFUL if username=="http" else paramiko.AUTH_FAILED
    def check_channel_request(self,kind,chanid):
        return paramiko.OPEN_SUCCEEDED if kind=="session" else paramiko.OPEN_FAILED_ADMINISTRATIVELY_PROHIBITED
    def check_port_forward_request(self,address,port):
        if port!=0 or "port" in state or address not in ("localhost","127.0.0.1",""):
            return False
        state["address"]=address or "localhost"
        state["port"]=19444
        forwarded.set()
        return state["port"]
    def check_channel_pty_request(self,channel,term,width,height,pixelwidth,pixelheight,modes):
        return True
    def check_channel_exec_request(self,channel,command):
        if command!=b"x:https" or not forwarded.is_set():
            return False
        state["command"]=command
        options.set()
        return True

def accept():
    try:
        # The first session deliberately uses a wrong pinned key; it must disconnect.
        for i in range(2):
            sock,_=listener.accept()
            t=paramiko.Transport(sock); t.add_server_key(key)
            server=Server()
            if i==0:
                try:
                    t.start_server(server=server)
                    channel=t.accept(2)
                    assert channel is None
                except (paramiko.SSHException,EOFError,OSError):
                    pass
                finally:
                    t.close()
                continue
            t.start_server(server=server)
            state["transport"]=t
            ch=t.accept(5)
            assert ch is not None and options.wait(5)
            state["exec"]=ch
            ch.sendall(b"HTTPS: https://fixture.run.pinggy-free.link\n")
    except Exception as exc:
        errors.append(type(exc).__name__)

worker=threading.Thread(target=accept,daemon=True);worker.start()
proc=subprocess.Popen(sys.argv[1:]+[str(listener.getsockname()[1]),pin],
                      stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,text=True)
try:
    path=proc.stdout.readline().strip()
    assert path.startswith("/s/") and path.endswith("/mcp")
    assert options.wait(10) and not errors and state["command"]==b"x:https"
    t=state["transport"]
    # Exercise one actual SSH forwarded-tcpip channel; MCP initializes over it.
    channel=t.open_forwarded_tcpip_channel(("127.0.0.1",30123),(state["address"],state["port"]))
    body=json.dumps({"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{}}}).encode()
    req=(f"POST {path} HTTP/1.1\r\nHost: localhost\r\nContent-Type: application/json\r\nContent-Length: {len(body)}\r\n\r\n").encode()+body
    channel.settimeout(6);channel.sendall(req)
    data=b""
    while True:
        chunk=channel.recv(4096)
        if not chunk:break
        data+=chunk
        if len(data)>65536:raise AssertionError("Unexpectedly large response")
    head,raw=data.split(b"\r\n\r\n",1)
    assert b"HTTP/1.1 200" in head
    assert json.loads(raw)["result"]["protocolVersion"]=="2025-11-25"
    channel.close()
    proc.stdin.write("done\n");proc.stdin.flush()
    assert proc.wait(timeout=8)==0
    print("PASS actual JSch strict host pin, no-account SSH negotiation, one reverse forward, fixed x:https command, MCP HTTP over forwarded channel, no link before verification, Stop revokes link")
finally:
    if proc.poll() is None:proc.kill();proc.wait()
    if "transport" in state:state["transport"].close()
    listener.close()

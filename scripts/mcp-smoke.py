#!/usr/bin/env python3
"""End-to-end device acceptance test, not a mock. Requires installed modified APK
and a new empty disposable project. Never logs the private connection URL.
Usage: python3 scripts/mcp-smoke.py --write --out ./smoke-output
Enter URL when prompted. No live test has been run in the handoff environment.
"""
import argparse, base64, getpass, hashlib, io, json, math, re, struct, time, urllib.request, wave, zlib
from pathlib import Path

def png(w,h):
    def chunk(kind,data):
        return struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data)&0xffffffff)
    pixels=bytearray()
    for y in range(h):
        pixels.append(0)
        for x in range(w):
            # Original geometrical test card with strong color edges.
            color=(30+x*150//w,55+y*150//h,170) if (x-w*.5)**2+(y-h*.5)**2>(w*.27)**2 else (240,185,60)
            pixels.extend(color)
    return b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,2,0,0,0))+chunk(b"IDAT",zlib.compress(pixels))+chunk(b"IEND",b"")
def wav():
    out=io.BytesIO()
    with wave.open(out,"wb") as f:
        f.setnchannels(1);f.setsampwidth(2);f.setframerate(24000)
        samples=[int(14000*math.exp(-40*((i/24000)%.5))*math.sin(2*math.pi*130*i/24000)) for i in range(72000)]
        f.writeframes(struct.pack("<"+"h"*len(samples),*samples))
    return out.getvalue()
def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--write",action="store_true",help="Explicitly authorize writing to a disposable empty project")
    parser.add_argument("--out",type=Path,default=Path("mcp-smoke-output"))
    parser.add_argument("--protocol",choices=["2026-07-28","2025-11-25","2025-06-18","2025-03-26"],default="2025-11-25")
    opt=parser.parse_args()
    url=getpass.getpass("Private EmoCut MCP URL: ").strip()
    if not re.fullmatch(r"(?:https://[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\.trycloudflare\.com|\.run\.pinggy-free\.link|\.a\.free\.pinggy\.link|\.a\.pinggy\.link)|http://127\.0\.0\.1:[0-9]{1,5})/s/[0-9a-f]{64}/mcp",url):
        raise SystemExit("Invalid private capability URL")
    class NoRedirect(urllib.request.HTTPRedirectHandler):
        def redirect_request(self,*args,**kwargs):
            return None
    opener=urllib.request.build_opener(NoRedirect)
    wire=opt.protocol
    counter=0
    def rpc(method,params=None,notification=False):
        nonlocal counter
        counter+=1;body={"jsonrpc":"2.0","method":method}
        if params is not None:body["params"]=params
        if not notification:body["id"]=counter
        headers={"Content-Type":"application/json","Accept":"application/json, text/event-stream"}
        if wire=="2026-07-28":
            body["params"]=dict(params or {},_meta={
                "io.modelcontextprotocol/protocolVersion":wire,
                "io.modelcontextprotocol/clientCapabilities":{},
                "io.modelcontextprotocol/clientInfo":{"name":"emocut-smoke","version":"2"}
            })
            headers.update({"MCP-Protocol-Version":wire,"Mcp-Method":method})
            if method=="tools/call":
                headers["Mcp-Name"]=params["name"]
        elif method!="initialize":
            headers["MCP-Protocol-Version"]=wire
        req=urllib.request.Request(url,data=json.dumps(body).encode(),headers=headers,method="POST")
        try:
            with opener.open(req,timeout=180) as r: raw=r.read()
        except Exception:
            raise RuntimeError("MCP request failed (URL suppressed)") from None
        if not raw:return {}
        v=json.loads(raw)
        if "error" in v:raise RuntimeError("MCP protocol error")
        return v["result"]
    def tool(name,args):
        r=rpc("tools/call",{"name":name,"arguments":args})
        if r.get("isError"):raise RuntimeError(name+": "+r.get("structuredContent",{}).get("message","failed"))
        result=r.get("structuredContent",{})
        for b in r.get("content",[]):
            if b.get("type")=="image":result["jpeg"]=b["data"]
        return result
    if wire=="2026-07-28":
        discovery=rpc("server/discover")
        assert wire in discovery["supportedVersions"] and discovery["resultType"]=="complete"
    else:
        init=rpc("initialize",{"protocolVersion":wire,"capabilities":{},"clientInfo":{"name":"emocut-smoke","version":"2"}})
        wire=init["protocolVersion"]
        if wire not in {"2025-11-25","2025-06-18","2025-03-26"}:
            raise RuntimeError("Incompatible negotiated legacy protocol")
        rpc("notifications/initialized",notification=True)
    tools={t["name"] for t in rpc("tools/list")["tools"]}
    assert {"project_list","media_upload","project_preview","project_export"}<=tools
    projects=tool("project_list",{})["projects"]
    assert len(projects)==1
    pid=projects[0]["project_id"]
    def get():return tool("project_get",{"project_id":pid})
    state=get()
    print("Connected:",state["name"],"revision",state["revision"])
    if not opt.write:return
    if state["duration_us"]!=0:raise RuntimeError("Refusing edits: open a new empty test project")
    opt.out.mkdir(parents=True,exist_ok=True)
    def read(name,**kw):return tool(name,dict(project_id=pid,**kw))
    def edit(name,**kw):
        nonlocal state
        result=read(name,revision=state["revision"],**kw)
        state=get()
        if result.get("saved") is False:raise RuntimeError("Edit not yet persisted")
        return result
    def import_bytes(name,data,audio=False):
        uid=None
        for offset in range(0,len(data),196608):
            a={"offset":offset,"data_base64":base64.b64encode(data[offset:offset+196608]).decode()}
            if uid is None:a.update(name=name,total_bytes=len(data),sha256=hashlib.sha256(data).hexdigest())
            else:a["upload_id"]=uid
            r=read("media_upload",**a);uid=r["upload_id"]
        assert r["complete"]
        return edit("media_import",upload_id=uid,audio_only=audio)["media_id"]
    pic=import_bytes("original-test-card.png",png(360,640))
    sound=import_bytes("original-click-test.wav",wav(),True)
    edit("media_layer_add",media_id=pic,time_us=0,track="main")
    edit("project_settings",width=720,height=1280,fps=30)
    edit("audio_track_add",media_id=sound,time_us=0)
    edit("layer_add",kind="text",time_us=0,duration_us=1500000,text="EmoCut MCP test",font_size=.055,color="#ffffff")
    clips=[c for row in state["rows"] for c in row["clips"]]
    image=next(c for c in clips if c["media_id"]==pic);audio=next(c for c in clips if c["media_id"]==sound)
    edit("keyframe_add",clip_id=image["id"],time_us=0,property="scale",value=1.0)
    edit("keyframe_add",clip_id=image["id"],time_us=min(image["duration_us"],1500000),property="scale",value=1.13)
    beats=read("audio_analyze_beats",clip_id=audio["id"])["timeline_us"];assert beats
    # Choose a real runtime effect, never a fabricated identifier.
    fx=read("effect_list",kind="effect")["packages"]
    glow=next((e for e in fx if "glow" in e["id"].lower()),None)
    if glow:edit("layer_effect_add",clip_id=image["id"],effect_id=glow["id"])
    preview=read("project_preview",time_us=1000000,max_side=640)
    (opt.out/"preview.jpg").write_bytes(base64.b64decode(preview["jpeg"]))
    saved=read("project_save");assert saved["revision"]==state["revision"]
    job=read("project_export",revision=state["revision"],resolution=480,fps=30,bitrate_kbps=2000)
    eid=job["export_id"]
    for i in range(240):
        status=read("export_status",export_id=eid)
        if status["status"]=="complete":break
        if status["status"]!="running":raise RuntimeError("Export did not complete")
        time.sleep(2)
    else:raise RuntimeError("Export is still pending")
    offset=0
    with (opt.out/"native-test.mp4").open("wb") as f:
        while True:
            r=read("export_download",export_id=eid,offset=offset,length=196608)
            b=base64.b64decode(r["data_base64"]);f.write(b)
            if r["eof"]:break
            assert r["next_offset"]==offset+len(b);offset=r["next_offset"]
    assert (opt.out/"native-test.mp4").stat().st_size==status["bytes"]
    (opt.out/"timeline.json").write_text(json.dumps(state,indent=2))
    print("Native files downloaded. Verify decoded motion, audio and saved project independently.")
if __name__=="__main__":main()

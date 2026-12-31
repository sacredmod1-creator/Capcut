#!/usr/bin/env python3
import copy,json,pathlib,sqlite3,sys,tempfile,threading,unittest,urllib.request,urllib.error
ROOT=pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/"community-templates"))
from server import Registry
T={"schema":1,"title":"Beat test","author":"Creator","description":"No media included","category":"Beat","shots":[{"effect":"capcraft.beat-punch","strength":60,"bpm":128,"transition":"capcraft.flash-zoom","transition_ms":180}]}
class Tests(unittest.TestCase):
 def test_workflow(self):
    with tempfile.TemporaryDirectory() as d:
      pub="a"*32;admin="b"*32
      s=Registry(("127.0.0.1",0),d+"/db.sqlite",pub,admin);threading.Thread(target=s.serve_forever,daemon=True).start()
      base="http://127.0.0.1:"+str(s.server_port)
      def req(path,method="GET",body=None,token=None,raw=None):
        headers={"Content-Type":"application/json"}
        if token:headers["Authorization"]="Bearer "+token
        req=urllib.request.Request(base+path,data=raw if raw is not None else json.dumps(body).encode() if body is not None else None,headers=headers,method=method)
        try:
          with urllib.request.urlopen(req,timeout=3) as r:return r.status,json.load(r)
        except urllib.error.HTTPError as r:return r.code,json.load(r)
      try:
        self.assertEqual(req("/health")[0],200)
        self.assertFalse(req("/health")[1]["open_signup"])
        self.assertEqual(req("/v1/publishers","POST",{})[0],403)
        self.assertEqual(req("/v1/templates","POST",T)[0],403)
        c,x=req("/v1/templates","POST",T,pub);self.assertEqual(c,201);i=x["id"]
        self.assertEqual(req("/v1/templates")[1]["templates"][0]["recipe"],T)
        self.assertEqual(req("/v1/templates?category=Motion")[1]["templates"],[])
        self.assertEqual(req("/v1/templates?offset=1")[1]["templates"],[])
        for mutate in [lambda x:x.update(media="private.jpg"),lambda x:x["shots"][0].update(bpm=True),lambda x:x["shots"][0].update(effect="../secret"),lambda x:x["shots"][0].update(strength=999),lambda x:x.update(title="\n"),lambda x:x.update(shots=[]),lambda x:x["shots"][0].update(transition="https://host/effect")]:
          t=copy.deepcopy(T);mutate(t);self.assertEqual(req("/v1/templates","POST",t,pub)[0],400)
        self.assertEqual(req("/v1/templates","POST",raw=b'{"schema":1,"schema":1}',token=pub)[0],400)
        self.assertEqual(req("/v1/reports","POST",{"id":i,"reason":"Please moderate"})[0],201)
        self.assertEqual(req("/v1/admin/reports",token=pub)[0],403)
        self.assertEqual(len(req("/v1/admin/reports",token=admin)[1]["reports"]),1)
        self.assertEqual(req("/v1/templates/"+i,"DELETE",token=pub)[0],403)
        self.assertEqual(req("/v1/templates/"+i,"DELETE",token=admin)[0],200)
        self.assertEqual(req("/v1/templates")[1]["templates"],[])
        # isolate the v2 checks from the earlier v1 publish rate window
        s.recent.clear()
        slot={"duration_us":750000,"speed":1000000,"transform":[1000000,0,0,0,1000000,1000000,1000000],"effects":[{"id":"capcraft.impact-jolt","params":{"amount":50000000},"enabled":True}],"transition":None,"keys":[],"flip_h":False,"flip_v":False}
        creator={"schema":2,"title":"Creator","author":"Creator","description":"Two slots","category":"Motion","width":1080,"height":1920,"fps":30,"slots":[slot,slot],"cover":"A"*24576}
        code,created=req("/v1/templates","POST",creator,pub);self.assertEqual(code,201)
        self.assertEqual(req("/v1/templates?schema=2&limit=10")[1]["templates"][0]["recipe"],creator)
        for bad in [dict(creator,cover="bad"),dict(creator,media="private.jpg"),dict(creator,slots=[dict(slot,duration_us=0)])]:
          self.assertEqual(req("/v1/templates","POST",bad,pub)[0],400)
        self.assertEqual(req("/v1/templates/"+created["id"],"DELETE",token=admin)[0],200)
        s.recent.clear()
        s.open_signup=True
        self.assertTrue(req("/health")[1]["open_signup"])
        code,publisher=req("/v1/publishers","POST",{})
        self.assertEqual(code,201);credential=publisher["token"];pid=publisher["publisher_id"]
        self.assertGreaterEqual(len(credential),32)
        with sqlite3.connect(d+"/db.sqlite") as db:
          stored=db.execute("SELECT digest FROM publishers WHERE id=?",(pid,)).fetchone()[0]
          self.assertNotEqual(stored,credential);self.assertEqual(len(stored),64)
        self.assertEqual(req("/v1/templates","POST",T,credential)[0],201)
        self.assertEqual(req("/v1/admin/publishers/"+pid,"DELETE",token=admin)[0],200)
        self.assertEqual(req("/v1/templates","POST",T,credential)[0],403)
      finally:s.shutdown();s.server_close()
if __name__=="__main__":unittest.main()

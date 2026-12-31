#!/usr/bin/env python3
"""Publish an already signed APK without transmitting a signing key.
Reconstructs from the exact CI artifact and public APK bytes only.
The patch is not an APK signature bypass: output must match the signed APK byte
for byte and Android's apksigner must independently validate its certificate.
"""
import argparse, base64, hashlib, json, struct, zipfile
from pathlib import Path
MAX_APK = 300 * 1024 * 1024
MAX_PATCH = 8 * 1024 * 1024
MAX_OPS = 20000

def digest(data): return hashlib.sha256(data).hexdigest()
def bounded_read(path, limit):
    if path.stat().st_size > limit: raise ValueError("file too large")
    return path.read_bytes()
def payload_offset(data, item):
    off = item.header_offset
    if data[off:off+4] != b'PK\x03\x04': raise ValueError("bad local header")
    n, e = struct.unpack_from('<HH', data, off+26)
    return off + 30 + n + e

def create(candidate, signed, patch):
    old, new = bounded_read(candidate, MAX_APK), bounded_read(signed, MAX_APK)
    with zipfile.ZipFile(candidate) as a, zipfile.ZipFile(signed) as b:
        lookup = {x.filename: x for x in a.infolist()}
        ops, cursor = [], 0
        for item in sorted(b.infolist(), key=lambda t:t.header_offset):
            source = lookup.get(item.filename)
            if source is None or source.compress_size != item.compress_size or item.compress_size < 64: continue
            begin = payload_offset(new, item); end = begin + item.compress_size
            at = payload_offset(old, source)
            if begin < cursor or new[begin:end] != old[at:at+item.compress_size]: continue
            if begin > cursor: ops.append({"data":base64.b64encode(new[cursor:begin]).decode()})
            ops.append({"offset":at,"length":item.compress_size})
            cursor = end
        if cursor < len(new): ops.append({"data":base64.b64encode(new[cursor:]).decode()})
    doc = {"schema":1,"source_sha256":digest(old),"target_sha256":digest(new),"target_size":len(new),"ops":ops}
    content = json.dumps(doc,separators=(',',':')).encode()
    if len(content) > MAX_PATCH: raise ValueError("signature delta exceeds safe limit")
    patch.parent.mkdir(parents=True,exist_ok=True); patch.write_bytes(content)
    print(f"Delta: {len(content)} bytes; {len(ops)} operations; signed target {len(new)} bytes")

def restore(candidate,patch,out):
    old=bounded_read(candidate,MAX_APK)
    doc=json.loads(bounded_read(patch,MAX_PATCH))
    if set(doc) != {"schema","source_sha256","target_sha256","target_size","ops"} or doc["schema"] != 1: raise ValueError("schema")
    if digest(old)!=doc["source_sha256"]: raise ValueError("source digest mismatch")
    size=doc["target_size"]
    ops=doc["ops"]
    if type(size) is not int or not 0<size<=MAX_APK or not isinstance(ops,list) or not 0<len(ops)<=MAX_OPS: raise ValueError("size/ops")
    new=bytearray()
    for op in ops:
        if not isinstance(op,dict): raise ValueError("op")
        if set(op)=={"offset","length"}:
            a,n=op["offset"],op["length"]
            if type(a) is not int or type(n) is not int or a<0 or n<=0 or a+n>len(old): raise ValueError("copy range")
            if len(new)+n>size: raise ValueError("target overflow")
            new+=old[a:a+n]
        elif set(op)=={"data"}:
            data=base64.b64decode(op["data"],validate=True)
            if len(new)+len(data)>size: raise ValueError("target overflow")
            new+=data
        else: raise ValueError("unknown op")
    if len(new)!=size or digest(new)!=doc["target_sha256"]: raise ValueError("target digest mismatch")
    out.parent.mkdir(parents=True,exist_ok=True); out.write_bytes(new)
    print(f"Verified byte-identical target: {digest(new)} ({len(new)} bytes)")

def main():
    p=argparse.ArgumentParser(); p.add_argument("mode",choices=["create","restore"]); p.add_argument("candidate",type=Path); p.add_argument("second",type=Path); p.add_argument("third",type=Path)
    a=p.parse_args()
    if a.mode=="create": create(a.candidate,a.second,a.third)
    else: restore(a.candidate,a.second,a.third)
if __name__=="__main__": main()

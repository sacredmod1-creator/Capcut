#!/usr/bin/env python3
"""Fail closed before publishing any APK with the Studio app-update feed."""
import argparse, hashlib, json, pathlib, re
if not __debug__:
    raise SystemExit("Publication validation requires enabled assertions")
PACKAGE='org.emocut.motion'
CERT='9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d'
ROOT='https://github.com/sacredmod1-creator/Capcut/releases/download/'
def read(p): return json.loads(pathlib.Path(p).read_text())
def version_code(v):
    assert isinstance(v,str), "invalid version"
    m=re.fullmatch(r'(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]?)\.(0|[1-9][0-9]?)(-beta(?:\.([1-9][0-9]?))?)?',v)
    assert m, "invalid version"
    major,minor,patch=map(int,m.group(1,2,3))
    pre=int(m[5] or '1') if m[4] else 99
    assert not m[4] or 1<=pre<=98, "beta number collides with stable release"
    code=(((major*100+minor)*100+patch)*100+pre)*10+2
    assert 1<=code<=2_100_000_000, "Android version code out of range"
    return code
p=argparse.ArgumentParser()
p.add_argument('receipt');p.add_argument('metadata');p.add_argument('delta')
p.add_argument('--apk');p.add_argument('--signers');p.add_argument('--badging');p.add_argument('--previous-tag')
a=p.parse_args(); r,m,d=map(read,(a.receipt,a.metadata,a.delta))
assert set(r)=={'schema','runId','headSha','artifactName'} and type(r['schema']) is int and r['schema']==1
assert type(r['runId']) is int and 0<r['runId']<10**15
assert re.fullmatch('[0-9a-f]{40}',r['headSha'])
assert set(m)=={'schema','package','abi','certificateSha256','versionName','versionCode','size','sha256','url','notes'} and type(m['schema']) is int and m['schema']==1
assert m['package']==PACKAGE and m['abi']=='arm64-v8a' and m['certificateSha256']==CERT
v=m['versionName']; code=version_code(v); assert type(m['versionCode']) is int and m['versionCode']==code
assert r['artifactName']==f'EmoCut-Studio-{v}-ARM64-CI-CANDIDATE-DO-NOT-INSTALL'
assert m['url']==f'{ROOT}emocut-v{v}/EmoCut-Studio-{v}-Signed.apk'
assert re.fullmatch('[0-9a-f]{64}',m['sha256'])
assert type(m['size']) is int and 0<m['size']<=250*1024*1024
assert isinstance(m['notes'],str) and m['notes'].strip() and len(m['notes'].encode('utf-16-le'))//2<=4000
assert not any(ord(c)<32 and c not in '\n\t' for c in m['notes'])
assert len(pathlib.Path(a.metadata).read_bytes())<=32*1024
assert d['target_sha256']==m['sha256'] and d['target_size']==m['size']
assert re.fullmatch('[0-9a-f]{64}',d['source_sha256'])
if a.previous_tag:
    assert a.previous_tag.startswith('emocut-v'), "unrecognized latest release; maintainer review required"
    assert code>version_code(a.previous_tag[len('emocut-v'):]), "version must increase"
if a.apk:
    f=pathlib.Path(a.apk); assert f.stat().st_size==m['size']
    with f.open('rb') as stream: assert hashlib.file_digest(stream,'sha256').hexdigest()==m['sha256']
    s=pathlib.Path(a.signers).read_text(); certs=re.findall(r'(?mi)^.*certificate SHA-256 digest:\s*([a-f0-9]{64})\s*$',s); assert certs and {c.lower() for c in certs}=={CERT},"unexpected APK signer"
    b=pathlib.Path(a.badging).read_text()
    assert f"package: name='{PACKAGE}' versionCode='{code}' versionName='{v}'" in b
    assert "native-code: 'arm64-v8a'" in b.splitlines()
    assert "application-debuggable" not in b, "debuggable APK refused"
print(f"STUDIO_RUN={r['runId']}\nSTUDIO_COMMIT={r['headSha']}\nSTUDIO_ARTIFACT={r['artifactName']}\nSTUDIO_VERSION={v}")

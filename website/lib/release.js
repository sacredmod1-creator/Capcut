// SPDX-License-Identifier: AGPL-3.0-or-later
import { readFileSync } from 'node:fs';
import { createHash } from 'node:crypto';

export const REPO = 'sacredmod1-creator/Capcut';
export const PACKAGE = 'org.emocut.motion';
export const CERT = '9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d';
export const API = 'https://api.github.com/repos/' + REPO + '/releases/latest';
const RELEASE = 'https://github.com/' + REPO + '/releases/download/';
const PINNED = JSON.parse(readFileSync(new URL('./pinned-release.json', import.meta.url),'utf8'));
const keys = ['schema','package','abi','certificateSha256','versionName','versionCode','size','sha256','url','notes'].sort();
const sha = /^[a-f0-9]{64}$/;
export function versionCode(v) {
  if (typeof v !== 'string' || v.length > 48) throw Error('Invalid version');
  const m = /^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-beta\.([1-9][0-9]*))?$/.exec(v);
  if (!m) throw Error('Invalid version');
  const [major,minor,patch] = m.slice(1,4).map(Number), pre = Number(m[4] || 99);
  const code = (((major*100+minor)*100+patch)*100+pre)*10+2;
  if (minor>99 || patch>99 || (m[4] && pre>98) || !Number.isSafeInteger(code) || code>2100000000) throw Error('Invalid version code');
  return code;
}
export const releaseChannel = v => { versionCode(v); return v.includes('-beta.') ? 'earlier' : 'stable'; };
export const apkUrl = v => RELEASE+'emocut-v'+v+'/EmoCut-Studio-'+v+'-Signed.apk';
export function sourceArchiveUrl(v) {
  versionCode(v);
  return 'https://github.com/'+REPO+'/archive/refs/tags/emocut-v'+v+'.zip';
}
const manifestUrl = v => RELEASE+'emocut-v'+v+'/emocut-update.json';
function exactAsset(release, name, url) {
  const list = release.assets.filter(a => a?.name===name);
  if (list.length!==1) throw Error('Release asset missing or duplicate');
  const a = list[0];
  if (a.browser_download_url !== url || a.state !== 'uploaded' ||
      typeof a.digest !== 'string' || !/^sha256:[a-f0-9]{64}$/.test(a.digest) ||
      !Number.isSafeInteger(a.size) || a.size<=0) throw Error('Asset metadata invalid');
  return a;
}
export function validateManifest(m) {
  if (!m || Array.isArray(m) || typeof m !== 'object' ||
      Object.keys(m).sort().join(',')!==keys.join(',') || m.schema!==1 ||
      m.package!==PACKAGE || m.abi!=='arm64-v8a' || m.certificateSha256!==CERT ||
      m.versionCode!==versionCode(m.versionName) || m.versionCode<PINNED.versionCode ||
      m.url!==apkUrl(m.versionName) || typeof m.sha256!=='string' || !sha.test(m.sha256) ||
      !Number.isSafeInteger(m.size) || m.size<=0 || m.size>250*1024*1024 ||
      typeof m.notes!=='string' || !m.notes.trim() || m.notes.length>4000) throw Error('Rejected release manifest');
  return m;
}
export function selectNotes(notes) {
  return notes.split(/\r?\n/).map(x=>x.replace(/^\s*(?:[•*-]|\d+\.)\s*/,'').trim())
    .filter(x=>x && !/^(?:same permanent|same signing|signing certificate)/i.test(x))
    .slice(0,3).map(x=>x.slice(0,220));
}
function present(m, status) {
  return {schema:1, status, channel:releaseChannel(m.versionName), versionName:m.versionName, versionCode:m.versionCode,
    package:m.package, abi:m.abi, certificateSha256:m.certificateSha256,
    size:m.size, sha256:m.sha256, notes:selectNotes(m.notes)};
}
export function fallback() { return present(validateManifest(PINNED), 'pinned'); }

async function bounded(res,max,signal) {
  if (!res.ok || !res.body) throw Error('Upstream unavailable');
  const advertised = Number(res.headers.get('content-length'));
  if(advertised > max) throw Error('Response too large');
  const reader=res.body.getReader(), chunks=[];
  let count=0;
  try { while (true) {
    signal.throwIfAborted();
    const {done,value}=await reader.read();
    if(done) break;
    count+=value.length;
    if(count>max){await reader.cancel(); throw Error('Response too large');}
    chunks.push(Buffer.from(value));
  }} finally {reader.releaseLock();}
  return Buffer.concat(chunks,count);
}
const digest = bytes => createHash('sha256').update(bytes).digest('hex');
const parse = bytes => JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes));

export async function fetchLive(fetcher=fetch) {
  const signal=AbortSignal.timeout(9000);
  const headers={'User-Agent':'EmoCut-Studio-Download/1.0','Accept':'application/vnd.github+json'};
  const r=parse(await bounded(await fetcher(API,{signal,headers,redirect:'error'}),512*1024,signal));
  if (!r || r.draft!==false || r.prerelease!==false || !Array.isArray(r.assets) ||
      typeof r.tag_name!=='string' || !r.tag_name.startsWith('emocut-v')) throw Error('Unavailable release');
  const v=r.tag_name.slice('emocut-v'.length); versionCode(v);
  if (r.html_url!=='https://github.com/'+REPO+'/releases/tag/emocut-v'+v) throw Error('Wrong release');
  const apk=exactAsset(r,'EmoCut-Studio-'+v+'-Signed.apk',apkUrl(v));
  const manifest=exactAsset(r,'emocut-update.json',manifestUrl(v));
  if (manifest.size>16*1024) throw Error('Oversized manifest');
  let url=manifestUrl(v), response;
  for(let i=0;i<3;i++) {
    response=await fetcher(url,{signal,headers,redirect:'manual'});
    if (![301,302,303,307,308].includes(response.status)) break;
    const destination=new URL(response.headers.get('location'), url);
    if(destination.protocol!=='https:' || destination.port || destination.username || destination.password ||
      !['release-assets.githubusercontent.com','objects.githubusercontent.com'].includes(destination.hostname)) throw Error('Untrusted manifest redirect');
    await response.body?.cancel();
    url=destination.href;
  }
  const bytes=await bounded(response,16*1024,signal);
  if(bytes.length!==manifest.size || digest(bytes)!==manifest.digest.slice(7)) throw Error('Manifest digest mismatch');
  const m=validateManifest(parse(bytes));
  if(m.versionName!==v || m.size!==apk.size || m.sha256!==apk.digest.slice(7)) throw Error('APK inventory mismatch');
  return present(m,'live');
}
// One deduplicated upstream lookup per five minutes per warm instance. On
// failure, short cache and honest pinned fallback; never relabel stale as live.
let cached, expires=0, lookup;
export async function latest() {
  if(cached && Date.now()<expires) return cached;
  if(!lookup) lookup=fetchLive().catch(()=>fallback()).then(value=>{
    cached=value;expires=Date.now()+(value.status==='live'?300000:30000);return value;
  }).finally(()=>{lookup=undefined});
  return lookup;
}
export function reply(res, status, value) {
  res.statusCode=status;
  res.setHeader('Content-Type','application/json; charset=utf-8');
  res.end(JSON.stringify(value));
}

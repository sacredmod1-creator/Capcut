// SPDX-License-Identifier: AGPL-3.0-or-later
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {readFileSync} from 'node:fs';
import {apkUrl,API,versionCode,sourceArchiveUrl} from '../lib/release.js';
import latestRoute from '../api/latest.js';
import downloadRoute from '../api/download.js';
import sourceRoute from '../api/source.js';

// Synthetic fixture, not a real published APK or a new pinned release.
const original=JSON.parse(readFileSync(new URL('../lib/pinned-release.json',import.meta.url),'utf8'));
const [major,minor,patch]=original.versionName.split('-')[0].split('.').map(Number);
const versionName=[major,minor,patch+1].join('.');
const stable={...original,versionName,versionCode:versionCode(versionName),url:apkUrl(versionName),notes:'• One meaningful update\n• Two\n• Three\n• Four omitted'};
const bytes=Buffer.from(JSON.stringify(stable));
const manifestUrl=apkUrl(versionName).replace(/EmoCut-Studio-.*-Signed\.apk$/,'emocut-update.json');
const release={tag_name:'emocut-v'+versionName,html_url:'https://github.com/sacredmod1-creator/Capcut/releases/tag/emocut-v'+versionName,draft:false,prerelease:false,assets:[
 {name:'EmoCut-Studio-'+versionName+'-Signed.apk',state:'uploaded',size:stable.size,digest:'sha256:'+stable.sha256,browser_download_url:stable.url},
 {name:'emocut-update.json',state:'uploaded',size:bytes.length,digest:'sha256:'+createHash('sha256').update(bytes).digest('hex'),browser_download_url:manifestUrl}
]};
globalThis.fetch=async url=>{if(url===API)return Response.json(release);if(url===manifestUrl)return new Response(bytes);throw Error('Unexpected upstream URL')};
async function invoke(route,url){
  const out={headers:{},statusCode:200};
  await route({method:'GET',url},{setHeader(k,v){out.headers[k.toLowerCase()]=v},get statusCode(){return out.statusCode},set statusCode(v){out.statusCode=v},end(body){out.body=body}});
  return out;
}
test('verified stable latest returns exact future fixture, stable channel and three notes',async()=>{
  const r=await invoke(latestRoute,'/api/latest'),m=JSON.parse(r.body);assert.equal(r.statusCode,200);assert.equal(m.versionName,versionName);assert.equal(m.versionCode,versionCode(versionName));assert.equal(m.channel,'stable');assert.equal(m.status,'live');assert.equal(m.notes.length,3);
});
test('stable route redirects exact selected version, not stale or arbitrary URL',async()=>{
  const r=await invoke(downloadRoute,'/api/download?v='+versionName);assert.equal(r.statusCode,302);assert.equal(r.headers.location,apkUrl(versionName));assert.equal(r.body,undefined);
  for(const q of ['v='+original.versionName,'v=1.0.0-beta.99','v=https%3A%2F%2Fevil.example','url=https://evil.example']){
    const old=await invoke(downloadRoute,'/api/download?'+q);assert.ok([400,409].includes(old.statusCode));assert.equal(old.headers.location,undefined);
  }
});

test('explicit saved mode preserves no-JS pinned download when a newer release is live',async()=>{
 const r=await invoke(downloadRoute,'/api/download?v='+original.versionName+'&saved=1');
 assert.equal(r.statusCode,302);assert.equal(r.headers.location,apkUrl(original.versionName));assert.equal(r.headers['x-emocut-release-status'],'pinned');
 const bad=await invoke(downloadRoute,'/api/download?v='+versionName+'&saved=1');assert.equal(bad.statusCode,409);assert.equal(bad.headers.location,undefined);
});

test('source route follows exact checked live version and retains an explicit saved source option',async()=>{
 const r=await invoke(sourceRoute,'/api/source?v='+versionName);
 assert.equal(r.statusCode,302);assert.equal(r.headers.location,sourceArchiveUrl(versionName));
 assert.equal(r.headers['x-emocut-release-status'],'live');
 const saved=await invoke(sourceRoute,'/api/source?v='+original.versionName+'&saved=1');
 assert.equal(saved.statusCode,302);assert.equal(saved.headers.location,sourceArchiveUrl(original.versionName));
 assert.equal(saved.headers['x-emocut-release-status'],'pinned');
 const stale=await invoke(sourceRoute,'/api/source?v='+original.versionName);
 assert.equal(stale.statusCode,409);assert.equal(stale.headers.location,undefined);
 const wrongSaved=await invoke(sourceRoute,'/api/source?v='+versionName+'&saved=1');
 assert.equal(wrongSaved.statusCode,409);assert.equal(wrongSaved.headers.location,undefined);
});

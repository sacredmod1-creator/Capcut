// SPDX-License-Identifier: AGPL-3.0-or-later
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {readFileSync} from 'node:fs';
import {apkUrl,API} from '../lib/release.js';
import latestRoute from '../api/latest.js';
import downloadRoute from '../api/download.js';

// Synthetic fixture, not a real published APK or a new pinned release.
const original=JSON.parse(readFileSync(new URL('../lib/pinned-release.json',import.meta.url),'utf8'));
const versionName='1.0.0';
const stable={...original,versionName,versionCode:10000992,url:apkUrl(versionName),notes:'• One meaningful update\n• Two\n• Three\n• Four omitted'};
const bytes=Buffer.from(JSON.stringify(stable));
const manifestUrl=apkUrl(versionName).replace(/EmoCut-Studio-.*-Signed\.apk$/,'emocut-update.json');
const release={tag_name:'emocut-v1.0.0',html_url:'https://github.com/sacredmod1-creator/Capcut/releases/tag/emocut-v1.0.0',draft:false,prerelease:false,assets:[
 {name:'EmoCut-Studio-1.0.0-Signed.apk',state:'uploaded',size:stable.size,digest:'sha256:'+stable.sha256,browser_download_url:stable.url},
 {name:'emocut-update.json',state:'uploaded',size:bytes.length,digest:'sha256:'+createHash('sha256').update(bytes).digest('hex'),browser_download_url:manifestUrl}
]};
globalThis.fetch=async url=>{if(url===API)return Response.json(release);if(url===manifestUrl)return new Response(bytes);throw Error('Unexpected upstream URL')};
async function invoke(route,url){
  const out={headers:{},statusCode:200};
  await route({method:'GET',url},{setHeader(k,v){out.headers[k.toLowerCase()]=v},get statusCode(){return out.statusCode},set statusCode(v){out.statusCode=v},end(body){out.body=body}});
  return out;
}
test('verified stable latest returns exact 1.0.0, stable channel and three notes',async()=>{
  const r=await invoke(latestRoute,'/api/latest'),m=JSON.parse(r.body);assert.equal(r.statusCode,200);assert.equal(m.versionName,'1.0.0');assert.equal(m.versionCode,10000992);assert.equal(m.channel,'stable');assert.equal(m.status,'live');assert.equal(m.notes.length,3);
});
test('stable route redirects exact selected version, not stale or arbitrary URL',async()=>{
  const r=await invoke(downloadRoute,'/api/download?v=1.0.0');assert.equal(r.statusCode,302);assert.equal(r.headers.location,apkUrl('1.0.0'));assert.equal(r.body,undefined);
  for(const q of ['v=0.0.8-beta.24','v=1.0.0-beta.99','v=https%3A%2F%2Fevil.example','url=https://evil.example']){
    const old=await invoke(downloadRoute,'/api/download?'+q);assert.ok([400,409].includes(old.statusCode));assert.equal(old.headers.location,undefined);
  }
});

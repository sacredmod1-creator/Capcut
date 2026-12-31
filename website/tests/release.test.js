// SPDX-License-Identifier: AGPL-3.0-or-later
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {fetchLive, validateManifest, fallback, versionCode, apkUrl, API} from '../lib/release.js';

const pinned=JSON.parse(readFileSync(new URL('../lib/pinned-release.json',import.meta.url),'utf8'));
function fixture(changeManifest=(m)=>m, changeRelease=(r)=>r, redirect='https://release-assets.githubusercontent.com/example') {
  const manifest=Buffer.from(JSON.stringify(changeManifest(structuredClone(pinned))));
  const manifestPath=apkUrl(pinned.versionName).replace(/EmoCut-Studio-.*-Signed\.apk$/,'emocut-update.json');
  const release=changeRelease({tag_name:'emocut-v'+pinned.versionName,html_url:apkUrl(pinned.versionName).replace('/download/','/tag/').replace(/\/EmoCut-Studio-.*-Signed\.apk$/,''),draft:false,prerelease:false,assets:[
    {name:'EmoCut-Studio-'+pinned.versionName+'-Signed.apk',state:'uploaded',size:pinned.size,digest:'sha256:'+pinned.sha256,browser_download_url:pinned.url},
    {name:'emocut-update.json',state:'uploaded',size:manifest.length,digest:'sha256:'+createHash('sha256').update(manifest).digest('hex'),browser_download_url:manifestPath}
  ]});
  const calls=[];
  return { calls, fetcher:async(url,opts)=>{
    calls.push({url,redirect:opts.redirect});
    if(url===API)return Response.json(release);
    if(url===manifestPath)return new Response(null,{status:302,headers:{location:redirect}});
    if(url===redirect)return new Response(manifest,{status:200});
    throw Error('Unexpected upstream request');
  }};
}
test('pinned identity and exact version code',()=>{assert.equal(versionCode('0.0.8-beta.23'),8232);assert.equal(validateManifest(pinned),pinned);assert.equal(fallback().status,'pinned');assert.equal(fallback().notes.length,3)});
test('live validates published inventory, exact asset digest, manifest bytes',async()=>{
  const f=fixture();const r=await fetchLive(f.fetcher);assert.equal(r.status,'live');assert.equal(r.package,'org.emocut.motion');assert.equal(r.sha256,pinned.sha256);assert.equal(r.size,pinned.size);assert.equal(f.calls.length,3);assert.equal(f.calls[1].redirect,'manual')
});
for(const [label,edit] of [
  ['bad package',m=>({...m,package:'evil.app'})],
  ['wrong ABI',m=>({...m,abi:'x86_64'})],
  ['wrong cert',m=>({...m,certificateSha256:'a'.repeat(64)})],
  ['incorrect version code',m=>({...m,versionCode:m.versionCode+1})],
  ['size mismatch',m=>({...m,size:m.size+1})],
  ['digest mismatch',m=>({...m,sha256:'a'.repeat(64)})],
  ['malicious host',m=>({...m,url:'https://evil.example/fake.apk'})],
  ['encoded query injection',m=>({...m,url:m.url+'?url=https://evil.example'})],
  ['extra manifest keys',m=>({...m,unexpected:123})],
  ['invalid hash',m=>({...m,sha256:'a'.repeat(63)})],
  ['older downgrade',m=>({...m,versionName:'0.0.8-beta.22',versionCode:8222,url:apkUrl('0.0.8-beta.22')})]
]) test('reject '+label,async()=>assert.rejects(fetchLive(fixture(edit).fetcher)));
for(const [label,edit] of [
  ['draft',r=>({...r,draft:true})],
  ['prerelease',r=>({...r,prerelease:true})],
  ['wrong repository',r=>({...r,html_url:'https://evil.example/release'})],
  ['asset malicious URL',r=>{r.assets[0].browser_download_url='https://evil.example/fake.apk';return r}],
  ['duplicate asset',r=>{r.assets.push(r.assets[0]);return r}],
  ['missing SHA',r=>{r.assets[0].digest=null;return r}],
  ['manifest digest tampering',r=>{r.assets[1].digest='sha256:'+'b'.repeat(64);return r}],
  ['oversized manifest',r=>{r.assets[1].size=17000;return r}]
])test('reject '+label,async()=>assert.rejects(fetchLive(fixture(undefined,edit).fetcher)));
for(const url of ['https://evil.example/file','https://release-assets.githubusercontent.com.evil.example/file','https://evil@release-assets.githubusercontent.com/file','http://release-assets.githubusercontent.com/file','https://release-assets.githubusercontent.com:8080/file'])test('reject redirect '+url,async()=>{const f=fixture(undefined,undefined,url);await assert.rejects(fetchLive(f.fetcher));assert.equal(f.calls.length,2)});
test('network unavailable yields explicit pinned release',async()=>{await assert.rejects(fetchLive(async()=>{throw Error('offline')}));assert.equal(fallback().status,'pinned');assert.equal(fallback().versionName,'0.0.8-beta.23')});

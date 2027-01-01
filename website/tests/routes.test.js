// SPDX-License-Identifier: AGPL-3.0-or-later
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {fallback,apkUrl,sourceArchiveUrl} from '../lib/release.js';
import latestRoute from '../api/latest.js';
import downloadRoute from '../api/download.js';
import sourceRoute from '../api/source.js';

// Prevent network entirely to exercise the deployed handlers' pinned fallback.
globalThis.fetch=async()=>{throw Error('Simulated upstream outage')};
async function invoke(route,method='GET',url='/'){
  let out={headers:{},statusCode:200};
  const res={setHeader(k,v){out.headers[k.toLowerCase()]=v},get statusCode(){return out.statusCode},set statusCode(v){out.statusCode=v},end(body){out.body=body}};
  await route({method,url},res);
  return out;
}
test('API latest returns explicit offline pinned status',async()=>{
  const res=await invoke(latestRoute,'GET','/api/latest');
  assert.equal(res.statusCode,200);assert.deepEqual(JSON.parse(res.body),fallback());assert.equal(res.headers['cache-control'],'public, max-age=0, s-maxage=30');
});
test('download returns exact fixed GitHub release URI, no proxy body',async()=>{
  const v=fallback().versionName;const res=await invoke(downloadRoute,'GET','/api/download?v='+v);assert.equal(res.statusCode,302);assert.equal(res.headers.location,apkUrl(v));assert.equal(res.body,undefined)
});
test('download rejects unknown arbitrary query',async()=>{const res=await invoke(downloadRoute,'GET','/api/download?url=https://evil.example');assert.equal(res.statusCode,400);assert.equal(res.headers.location,undefined)});
test('download rejects duplicates, version race and malicious versions',async()=>{
  for(const url of ['/api/download?v=0.0.8-beta.24&v=0.0.8-beta.24','/api/download?v=https%3A%2F%2Fevil.example','/api/download?v=0.0.0']){
    const res=await invoke(downloadRoute,'GET',url);assert.ok([400,409].includes(res.statusCode));assert.equal(res.headers.location,undefined)
  }
});
test('download and latest reject POST',async()=>{for(const r of [downloadRoute,latestRoute,sourceRoute]){const res=await invoke(r,'POST');assert.equal(res.statusCode,405);assert.equal(res.headers.allow,'GET, HEAD')}});

test('explicit saved mode does not contact upstream and redirects only the exact pinned version',async()=>{
 const v=fallback().versionName;globalThis.fetch=()=>{throw Error('Network must not be called')};
 const res=await invoke(downloadRoute,'HEAD','/api/download?v='+v+'&saved=1');
 assert.equal(res.statusCode,302);assert.equal(res.headers.location,apkUrl(v));assert.equal(res.headers['x-emocut-release-status'],'pinned');
 for(const q of ['saved=1','v='+v+'&saved=0','v='+v+'&saved=1&saved=1','v='+v+'&saved=1&url=https%3A%2F%2Fevil.example','v=0.0.0&saved=1','v=https%3A%2F%2Fevil.example&saved=1']){
 const bad=await invoke(downloadRoute,'GET','/api/download?'+q);assert.ok([400,409].includes(bad.statusCode));assert.equal(bad.headers.location,undefined);
 }
});

test('source returns exact pinned release archive without accepting arbitrary redirects',async()=>{
 const v=fallback().versionName;
 const r=await invoke(sourceRoute,'GET','/api/source?v='+v);
 assert.equal(r.statusCode,302);assert.equal(r.headers.location,sourceArchiveUrl(v));
 assert.equal(r.body,undefined);assert.equal(r.headers['x-emocut-release-status'],'pinned');
 assert.ok(r.headers.location.endsWith('/archive/refs/tags/emocut-v'+v+'.zip'));
 const saved=await invoke(sourceRoute,'HEAD','/api/source?v='+v+'&saved=1');
 assert.equal(saved.statusCode,302);assert.equal(saved.headers.location,r.headers.location);
});
test('source rejects missing, duplicate, stale, arbitrary or malicious version/URL parameters',async()=>{
 const v=fallback().versionName;
 for(const q of ['', 'saved=1', 'v=', 'v='+v+'&saved=2', 'v='+v+'&saved=1&saved=1',
                 'v='+v+'&v='+v,'url=https%3A%2F%2Fevil.example','v='+v+'&url=https%3A%2F%2Fevil.example',
                 'v=0.0.0&saved=1','v=https%3A%2F%2Fevil.example&saved=1','v='+v+'%2F..%2F..%2Fmain']){
  const bad=await invoke(sourceRoute,'GET','/api/source?'+q);
  assert.ok([400,409].includes(bad.statusCode),q);assert.equal(bad.headers.location,undefined);
 }
 assert.throws(()=>sourceArchiveUrl('https://evil.example'));
});

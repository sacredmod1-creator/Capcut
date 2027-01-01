// SPDX-License-Identifier: AGPL-3.0-or-later
// Run only after a verified signed release manifest has replaced lib/pinned-release.json.
import {readFileSync,writeFileSync} from 'node:fs';
import {fallback} from '../lib/release.js';
const r=fallback();
const file=new URL('../public/index.html',import.meta.url);
const old=readFileSync(file,'utf8');
let html=old;
const escape=s=>String(s).replace(/[&<>"']/g,x=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[x]));
function text(id, value) {
 const re=new RegExp('(id="'+id+'"(?:[^>]*)>)[^<]*(</[^>]+>)');
 if(!re.test(html))throw Error('Missing '+id);
 html=html.replace(re,(_,a,b)=>a+escape(value)+b);
}
function link(id,url) {
 const re=new RegExp('(id="'+id+'" href=")[^"]*(")');
 if(!re.test(html))throw Error('Missing '+id);
 html=html.replace(re,(_,a,b)=>a+escape(url)+b);
}
const mb=(r.size/(1024*1024)).toFixed(1)+' MiB',stable=r.channel==='stable';
text('release-version',r.versionName);text('version-code','Version code '+r.versionCode+' · ARM64 (aarch64)');
text('download-meta',r.versionName+' · '+mb+' · ARM64');text('size',mb);
text('file-hash',r.sha256);text('cert-hash',r.certificateSha256);
text('download-label','Download saved release');
text('release-state','Saved release '+r.versionName+' · live check unavailable');
text('release-channel',stable?'STABLE RELEASE':'SIGNED RELEASE');text('channel-detail',stable?'Stable':'Earlier release');
text('noscript-release','Signed saved release: '+r.versionName+'. JavaScript is required to check for updates.');
const savedLink='/api/download?v='+encodeURIComponent(r.versionName)+'&saved=1';
link('download-main',savedLink);link('saved-download',savedLink);text('saved-download','Download saved release '+r.versionName);
const sourceLink='/api/source?v='+encodeURIComponent(r.versionName)+'&saved=1';
link('source-main',sourceLink);text('source-main','Get corresponding source · '+r.versionName);
link('source-saved',sourceLink);text('source-saved','Saved release source · '+r.versionName);
html=html.replace(/(id="release-pill" data-channel=")[^"]*(")/,(_,a,b)=>a+r.channel+b);
html=html.replace(/(<ul id="whats-new">)[\s\S]*?(<\/ul>)/,(_,a,b)=>a+r.notes.map(x=>'<li>'+escape(x)+'</li>').join('')+b);
if(process.argv.includes('--check')){
 if(html!==old){console.error('Pinned HTML stale. Run npm run sync:pinned after verified release manifest update.');process.exit(1)}
 console.log('Pinned HTML matches validated signed-release metadata.');
}else{writeFileSync(file,html);console.log('Synchronized pinned HTML to validated '+r.versionName);}

// SPDX-License-Identifier: AGPL-3.0-or-later
const $ = id => document.getElementById(id);
const CERT = '9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d';
const size = bytes => (bytes / (1024*1024)).toFixed(1)+' MiB';
const validVersion = v => typeof v==='string' && /^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-beta\.([1-9][0-9]*))?$/.test(v) && v.length<=48;
const isStable = v => !v.includes('-beta.');
const downloadUrl = (v,saved=false) => '/api/download?v='+encodeURIComponent(v)+(saved?'&saved=1':'');
const sourceUrl = (v,saved=false) => '/api/source?v='+encodeURIComponent(v)+(saved?'&saved=1':'');
const versionCode = v => {
  const m=/^(\d+)\.(\d+)\.(\d+)(?:-beta\.(\d+))?$/.exec(v);
  if(!m)return NaN;
  const [major,minor,patch]=m.slice(1,4).map(Number),pre=Number(m[4]||99);
  if(minor>99||patch>99||(m[4]&&pre>98))return NaN;
  const code=(((major*100+minor)*100+patch)*100+pre)*10+2;
  return Number.isSafeInteger(code)&&code<=2100000000?code:NaN;
};
const pinnedVersion=$('release-version').textContent.trim();
let selectedVersion=pinnedVersion;
let activeCheck=false;
function labelProof() {
  for(const f of $('screenshots').querySelectorAll('figure[data-version]')){
    f.querySelector('.capture-tag').textContent=f.dataset.version===selectedVersion ? 'Captured release · '+f.dataset.version : 'Historical capture · '+f.dataset.version;
  }
}
function show(r) {
  if(!r||r.schema!==1||!['live','pinned'].includes(r.status)||!validVersion(r.versionName)||
    r.package!=='org.emocut.motion'||r.abi!=='arm64-v8a'||r.certificateSha256!==CERT||
    r.versionCode!==versionCode(r.versionName)||r.versionCode<versionCode(pinnedVersion)||r.versionCode<versionCode(selectedVersion)||
    !Number.isSafeInteger(r.size)||r.size<=0||r.size>250*1024*1024||
    !/^[a-f0-9]{64}$/.test(r.sha256)||!Array.isArray(r.notes)||r.notes.some(x=>typeof x!=='string')) throw Error('Invalid response');
  const stable=isStable(r.versionName);
  if(r.channel && r.channel!==(stable?'stable':'earlier')) throw Error('Invalid channel');
  selectedVersion=r.versionName;
  $('release-version').textContent=r.versionName;
  $('download-meta').textContent=r.versionName+' · '+size(r.size)+' · ARM64';
  $('version-code').textContent='Version code '+r.versionCode+' · ARM64 (aarch64)';
  $('size').textContent=size(r.size);
  $('file-hash').textContent=r.sha256;
  $('cert-hash').textContent=r.certificateSha256;
  $('download-label').textContent=r.status==='pinned'?'Download saved release':stable?'Download latest release':'Download for Android';
  $('release-channel').textContent=stable?'STABLE RELEASE':'SIGNED RELEASE';
  $('release-pill').dataset.channel=stable?'stable':'earlier';
  $('channel-detail').textContent=stable?'Stable':'Earlier release';
  $('release-state').textContent=r.status==='live'?'Official release metadata verified':'Saved release '+r.versionName+' · live check unavailable';
  $('release-state').dataset.status=r.status;
  $('download-main').href=downloadUrl(r.versionName,r.status==='pinned');
  $('source-main').href=sourceUrl(r.versionName,r.status==='pinned');
  $('source-main').textContent='Get corresponding source · '+r.versionName;
  $('source-saved').hidden=r.versionName===pinnedVersion;
  $('saved-option').hidden=true;
  $('copy-result').textContent='';
  const entries=r.notes.slice(0,3).map(x=>x.slice(0,220)).filter(x=>x.trim());
  $('whats-new').replaceChildren(...entries.map(x=>{const li=document.createElement('li');li.textContent=x;return li;}));
  labelProof();
}
async function checkRelease() {
  if(activeCheck)return;
  activeCheck=true;
  const button=$('refresh-release');button.disabled=true;
  $('release-state').textContent='Checking release details…';
  $('release-state').dataset.status='checking';
  const controller=new AbortController();
  const timeout=setTimeout(()=>controller.abort(),12000);
  try {
    const response=await fetch('/api/latest',{signal:controller.signal,cache:'no-cache'});
    if(!response.ok)throw Error('Unavailable');
    show(await response.json());
  } catch {
    $('release-state').textContent='Showing saved details for '+selectedVersion+' · live check unavailable';
    $('release-state').dataset.status='pinned';
    const isPinned=selectedVersion===pinnedVersion;
    $('download-label').textContent=isPinned?'Download saved release':'Retry checked release';
    // Exact same-origin selection. If a newer checked release becomes
    // unreachable, offer the explicitly labeled bundled version instead of
    // silently downgrading or constructing arbitrary public asset URLs.
    $('download-main').href=downloadUrl(selectedVersion,isPinned);
    $('source-main').href=sourceUrl(selectedVersion,isPinned);
    $('source-main').textContent='Get corresponding source · '+selectedVersion;
    $('source-saved').hidden=isPinned;
    $('saved-option').hidden=isPinned;
  } finally {clearTimeout(timeout);button.disabled=false;activeCheck=false;}
}
$('refresh-release').hidden=false;
$('verify-link').addEventListener('click',()=>{document.querySelector('#release-details details').open=true});
document.querySelectorAll('a[href="#legal"]').forEach(a=>a.addEventListener('click',()=>{$('legal').open=true}));
$('refresh-release').addEventListener('click',checkRelease);
checkRelease();
$('copy-hash').addEventListener('click',async()=>{try{await navigator.clipboard.writeText($('file-hash').textContent);$('copy-result').textContent='Copied';}catch{$('copy-result').textContent='Select the checksum to copy it.'}});
fetch('/screenshots.json').then(r=>r.ok?r.json():[]).then(async list=>{
  if(!Array.isArray(list))return;
  const captures=await Promise.all(list.slice(0,12).map(async item=>{
    if(!item||typeof item.file!=='string'||!/^\/assets\/screenshots\/[a-z0-9][a-z0-9-]{0,70}\.(?:webp|png|jpg)$/.test(item.file)||typeof item.caption!=='string'||!validVersion(item.version))return null;
    const img=new Image();img.alt=item.caption;img.src=item.file;img.decoding='async';
    try{await img.decode()}catch{return null}
    const f=document.createElement('figure'),c=document.createElement('figcaption'),tag=document.createElement('span'),caption=document.createElement('strong');
    f.dataset.version=item.version;
    img.width=img.naturalWidth;img.height=img.naturalHeight;
    caption.textContent=item.caption;tag.className='capture-tag';c.append(caption,tag);f.append(img,c);
    return f;
  }));
  const valid=captures.filter(Boolean);
  if(valid.length){$('screenshots').append(...valid);labelProof();$('android-gallery').hidden=false;}
}).catch(()=>{});

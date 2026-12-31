// SPDX-License-Identifier: AGPL-3.0-or-later
const $ = id => document.getElementById(id);
const size = bytes => (bytes / (1024*1024)).toFixed(1)+' MiB';
function show(r) {
  if(!r||!['live','pinned'].includes(r.status)||typeof r.versionName!=='string'||!/^\d+\.\d+\.\d+(?:-beta\.\d+)?$/.test(r.versionName)||!Number.isSafeInteger(r.size)||r.size<=0||!Array.isArray(r.notes)) throw Error('Invalid response');
  $('release-version').textContent=r.versionName;
  $('download-meta').textContent=r.versionName+' · '+size(r.size)+' · ARM64';
  $('version-code').textContent='Version code '+r.versionCode+' · ARM64 (aarch64)';
  $('size').textContent=size(r.size);
  $('file-hash').textContent=r.sha256;
  $('cert-hash').textContent=r.certificateSha256;
  $('release-state').textContent=r.status==='live'?'Latest published release metadata checked':'Saved beta.23 release · live check unavailable';
  $('release-state').dataset.status=r.status;
  $('download-main').href='/api/download?v='+encodeURIComponent(r.versionName);
  $('official-release').href='https://github.com/sacredmod1-creator/Capcut/releases/tag/emocut-v'+r.versionName;
  const entries=r.notes.slice(0,3).filter(x=>typeof x==='string');
  $('whats-new').replaceChildren(...entries.map(x=>{const li=document.createElement('li');li.textContent=x;return li;}));
}
fetch('/api/latest',{signal:AbortSignal.timeout(12000)}).then(r=>{if(!r.ok)throw Error('Unavailable'); return r.json()}).then(show).catch(()=>{
  $('release-state').textContent='Saved beta.23 release · live check unavailable';
  $('release-state').dataset.status='pinned';
});
$('copy-hash').addEventListener('click',async()=>{try{await navigator.clipboard.writeText($('file-hash').textContent);$('copy-result').textContent='Copied';}catch{$('copy-result').textContent='Select the checksum to copy it.'}});
fetch('/screenshots.json').then(r=>r.ok?r.json():[]).then(async list=>{
  if(!Array.isArray(list))return;
  for(const item of list.slice(0,12)){
    if(!item || typeof item.file!=='string'||!/^\/assets\/screenshots\/[a-z0-9][a-z0-9-]{0,70}\.(?:webp|png|jpg)$/.test(item.file)||typeof item.caption!=='string'||typeof item.version!=='string')continue;
    const img=new Image();img.alt=item.caption;img.loading='eager';img.src=item.file;
    try{await img.decode()}catch{continue}
    const f=document.createElement('figure'),c=document.createElement('figcaption');
    c.textContent=item.caption+' · '+item.version;f.append(img,c);$('screenshots').append(f);$('android-gallery').hidden=false;
  }
}).catch(()=>{});

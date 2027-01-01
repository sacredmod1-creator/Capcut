// SPDX-License-Identifier: AGPL-3.0-or-later
// Bundle byte-identical legal texts under the website's own static origin.
// The original repository files stay authoritative and must not be edited
// merely to alter the website's presentation.
import {readFileSync,writeFileSync,mkdirSync} from 'node:fs';
const files={
  'emocut-license.txt':'../../EMOCUT_LICENSE.md',
  'agpl-3.0.txt':'../../LICENSE',
  'upstream-notices.txt':'../../NOTICE',
  'android-notices.txt':'../../src/crates/capcraft-android/NOTICE.md',
  'third-party-notices.txt':'../../THIRD_PARTY_NOTICES.md',
};
const out=new URL('../public/assets/legal/',import.meta.url);
const check=process.argv.includes('--check');
if(!check)mkdirSync(out,{recursive:true});
for(const [name,source] of Object.entries(files)){
  const bytes=readFileSync(new URL(source,import.meta.url));
  const target=new URL(name,out);
  if(check){
    if(!bytes.equals(readFileSync(target)))throw Error('Stale legal file: '+name+'; run npm run sync:legal');
  }else writeFileSync(target,bytes);
}
console.log((check?'Verified':'Copied')+' all five legal texts byte-for-byte.');

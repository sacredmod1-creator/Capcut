// SPDX-License-Identifier: AGPL-3.0-or-later
import {sourceArchiveUrl,latest,fallback,reply} from '../lib/release.js';

// Same-origin entry point to the exact release-tag source archive, not the
// moving main branch. This is a redirect to the public archive host, not a
// proxy, private-repository service or general-purpose URL redirect.
export default async function handler(req,res) {
  res.setHeader('Cache-Control','no-store');
  if(!['GET','HEAD'].includes(req.method)){
    res.setHeader('Allow','GET, HEAD');
    return reply(res,405,{error:'Method not allowed'});
  }
  let p;
  try {p=new URL(req.url,'https://emocut.invalid').searchParams;}
  catch{return reply(res,400,{error:'Invalid source request'});}
  if([...p.keys()].some(k=>!['v','saved'].includes(k))||p.getAll('v').length!==1||p.getAll('saved').length>1||
      (p.has('saved')&&p.get('saved')!=='1'))
    return reply(res,400,{error:'Invalid source request'});
  const current=p.has('saved')?fallback():await latest();
  if(p.get('v')!==current.versionName)
    return reply(res,409,{error:'Release changed. Refresh the download page before getting source.'});
  res.statusCode=302;
  res.setHeader('Location',sourceArchiveUrl(current.versionName));
  res.setHeader('X-EmoCut-Release-Status',current.status);
  return res.end();
}

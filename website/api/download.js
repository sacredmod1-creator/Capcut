// SPDX-License-Identifier: AGPL-3.0-or-later
import {apkUrl,latest,fallback,reply} from '../lib/release.js';
export default async function handler(req,res) {
  res.setHeader('Cache-Control','no-store');
  if(!['GET','HEAD'].includes(req.method)){res.setHeader('Allow','GET, HEAD');return reply(res,405,{error:'Method not allowed'});}
  let p;
  try {p=new URL(req.url,'https://emocut.invalid').searchParams;}
  catch{return reply(res,400,{error:'Invalid download request'});}
  if([...p.keys()].some(k=>!['v','saved'].includes(k))||p.getAll('v').length>1||p.getAll('saved').length>1)
    return reply(res,400,{error:'Invalid download request'});
  // Explicit saved mode can only select the known signed pinned release.
  // A no-JS page remains useful during an outage or immediately after a
  // new release appears. It cannot choose an arbitrary historical version.
  let current;
  if(p.has('saved')){
    if(p.get('saved')!=='1'||!p.has('v'))return reply(res,400,{error:'Invalid saved release request'});
    current=fallback();
    if(p.get('v')!==current.versionName)return reply(res,409,{error:'Saved release changed. Refresh the download page.'});
  } else {
    current=await latest();
    if(p.has('v')&&p.get('v')!==current.versionName)return reply(res,409,{error:'Release changed. Refresh the download page before downloading.'});
  }
  res.statusCode=302;
  res.setHeader('Location',apkUrl(current.versionName));
  res.setHeader('X-EmoCut-Release-Status',current.status);
  return res.end();
}

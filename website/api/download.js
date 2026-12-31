// SPDX-License-Identifier: AGPL-3.0-or-later
import {apkUrl,latest,reply} from '../lib/release.js';
export default async function handler(req,res) {
  res.setHeader('Cache-Control','no-store');
  if(!['GET','HEAD'].includes(req.method)){res.setHeader('Allow','GET, HEAD');return reply(res,405,{error:'Method not allowed'});}
  const p=new URL(req.url,'https://emocut.invalid').searchParams;
  if([...p.keys()].some(k=>k!=='v')||p.getAll('v').length>1) return reply(res,400,{error:'Invalid download request'});
  const current=await latest();
  if(p.has('v')&&p.get('v')!==current.versionName)return reply(res,409,{error:'Release changed. Refresh the download page before downloading.'});
  res.statusCode=302;
  res.setHeader('Location',apkUrl(current.versionName));
  return res.end();
}

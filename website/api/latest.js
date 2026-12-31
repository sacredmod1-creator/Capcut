// SPDX-License-Identifier: AGPL-3.0-or-later
import {latest,reply} from '../lib/release.js';
export default async function handler(req,res) {
  if(req.method!=='GET'&&req.method!=='HEAD') {
    res.setHeader('Allow','GET, HEAD');return reply(res,405,{error:'Method not allowed'});
  }
  const current=await latest();
  res.setHeader('Cache-Control', current.status==='live'?'public, max-age=60, s-maxage=300':'public, max-age=0, s-maxage=30');
  if(req.method==='HEAD'){res.statusCode=200;return res.end();}
  return reply(res,200,current);
}

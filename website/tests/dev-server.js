// SPDX-License-Identifier: AGPL-3.0-or-later
import {createServer} from 'node:http';
import {createReadStream,existsSync,statSync} from 'node:fs';
import {resolve,extname,sep} from 'node:path';
import {fileURLToPath} from 'node:url';
import latest from '../api/latest.js';
import download from '../api/download.js';
import source from '../api/source.js';
const root=fileURLToPath(new URL('../public/',import.meta.url));
const types={'.html':'text/html','.css':'text/css','.js':'text/javascript','.json':'application/json','.webp':'image/webp','.png':'image/png','.txt':'text/plain'};
createServer(async(req,res)=>{
  const url=new URL(req.url,'http://localhost');
  if(url.pathname==='/api/latest')return latest(req,res);
  if(url.pathname==='/api/download')return download(req,res);
  if(url.pathname==='/api/source')return source(req,res);
  let file;
  try{file=resolve(root,'.'+decodeURIComponent(url.pathname==='/'?'/index.html':url.pathname));}catch{res.writeHead(400);return res.end();}
  if(!file.startsWith(root)||!existsSync(file)||!statSync(file).isFile()){res.writeHead(404);return res.end();}
  res.setHeader('Content-Type',types[extname(file)]||'application/octet-stream');
  createReadStream(file).pipe(res);
}).listen(Number(process.env.PORT||4173),'127.0.0.1',()=>console.log('Website local preview on '+(process.env.PORT||4173)));

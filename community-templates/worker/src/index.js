// SPDX-License-Identifier: AGPL-3.0-or-later
import { CATEGORIES, exact, label, validateRecipe, readJson } from "./recipe.js";
const encoder=new TextEncoder(), hex=b=>Array.from(new Uint8Array(b),x=>x.toString(16).padStart(2,"0")).join("");
const digest=async value=>new Uint8Array(await crypto.subtle.digest("SHA-256",encoder.encode(value)));
const id=()=>crypto.randomUUID().replaceAll("-","");
const token=()=>hex(crypto.getRandomValues(new Uint8Array(32)));
const validSecret=v=>typeof v==="string"&&v.length>=24&&v.length<=512&&!/[\u0000-\u001f\u007f]/.test(v);
const validId=v=>typeof v==="string"&&/^[a-f0-9]{32}$/.test(v);
const timestamp=()=>Math.floor(Date.now()/1000);
function answer(status,body){
    return new Response(JSON.stringify(body),{status,headers:{"content-type":"application/json; charset=utf-8","cache-control":"no-store","x-content-type-options":"nosniff"}});
}
const err=(status,message)=>answer(status,{error:message});
function bearer(request){const value=request.headers.get("authorization")||"";return value.startsWith("Bearer ")&&value.length>=31&&value.length<=519?value.slice(7):null;}
async function equalSecret(supplied,expected){
    if(!supplied||!validSecret(expected))return false;
    const a=await digest(supplied),b=await digest(expected);let d=0;for(let n=0;n<32;n++)d|=a[n]^b[n];return d===0;
}
async function publisher(request,env){
    const supplied=bearer(request);if(!supplied)return null;
    if(await equalSecret(supplied,env.EMOCUT_PUBLISH_TOKEN))return "invite";
    const row=await env.DB.prepare("SELECT id FROM publishers WHERE digest=?").bind(hex(await digest(supplied))).first();
    return row?.id||null;
}
function sourceUrl(env){
    try{const u=new URL(env.EMOCUT_SOURCE_URL);if(u.protocol==="https:"&&!u.username&&!u.password&&!u.hash&&!u.search)return u.href;}catch{}
    return null;
}
const ready=env=>Boolean(env.DB&&sourceUrl(env)&&validSecret(env.EMOCUT_ADMIN_TOKEN)&&validSecret(env.EMOCUT_RATE_SECRET)&&env.EMOCUT_ADMIN_TOKEN!==env.EMOCUT_RATE_SECRET&&(!env.EMOCUT_PUBLISH_TOKEN||validSecret(env.EMOCUT_PUBLISH_TOKEN)&&env.EMOCUT_PUBLISH_TOKEN!==env.EMOCUT_ADMIN_TOKEN&&env.EMOCUT_PUBLISH_TOKEN!==env.EMOCUT_RATE_SECRET));
const signup=env=>ready(env)&&env.EMOCUT_OPEN_SIGNUP==="1";
async function peer(request,env){
    // Cloudflare supplies this header at its edge. Never use client-controlled forwarded-for.
    const ip=(request.headers.get("CF-Connecting-IP")||"local").slice(0,128);
    const key=await crypto.subtle.importKey("raw",encoder.encode(env.EMOCUT_RATE_SECRET),{name:"HMAC",hash:"SHA-256"},false,["sign"]);
    return hex(await crypto.subtle.sign("HMAC",key,encoder.encode(ip)));
}
async function rate(env,subject,kind,max,window=60){
    const now=timestamp(),bucket=Math.floor(now/window),expires=(bucket+1)*window+3600;
    const key=kind+":"+bucket+":"+subject;
    const row=await env.DB.prepare("INSERT INTO rate_windows(key,hits,expires) VALUES (?,1,?) ON CONFLICT(key) DO UPDATE SET hits=hits+1 WHERE hits < ? RETURNING hits").bind(key,expires,max).first();
    return row!==null;
}
const readWindows=new Map(); // best-effort per-isolate read limit; no D1 writes for feed reads
function allowRead(request){
    const now=Date.now(),key=(request.headers.get("CF-Connecting-IP")||"local").slice(0,128);
    let entry=readWindows.get(key);
    if(!entry||now-entry.start>=60000){entry={start:now,hits:0};readWindows.delete(key);readWindows.set(key,entry);}
    if(entry.hits>=120)return false;
    entry.hits++;
    while(readWindows.size>2048)readWindows.delete(readWindows.keys().next().value);
    return true;
}
function intParam(url,k,def,min,max){const v=url.searchParams.get(k);if(v===null)return def;if(!/^\d+$/.test(v))throw Error("Invalid query");const n=Number(v);if(!Number.isSafeInteger(n)||n<min||n>max)throw Error("Invalid query");return n;}
async function feed(request,env,url){
    if(!allowRead(request))return err(429,"Rate limit");
    const seen=new Set();
    for(const [key] of url.searchParams){if(seen.has(key)||!["category","limit","offset","schema"].includes(key))return err(400,"Invalid query");seen.add(key);}
    let limit,offset,cat,schema;
    try{schema=intParam(url,"schema",1,1,2);limit=intParam(url,"limit",schema===2?10:30,1,schema===2?10:50);offset=intParam(url,"offset",0,0,10000);cat=url.searchParams.get("category")||"";if(cat&&!CATEGORIES.has(cat))throw Error();}
    catch{return err(400,"Invalid query");}
    const result=cat?await env.DB.prepare("SELECT id,created,recipe FROM templates WHERE json_extract(recipe,'$.schema')=? AND category=? ORDER BY created DESC,id DESC LIMIT ? OFFSET ?").bind(schema,cat,limit+1,offset).all():await env.DB.prepare("SELECT id,created,recipe FROM templates WHERE json_extract(recipe,'$.schema')=? ORDER BY created DESC,id DESC LIMIT ? OFFSET ?").bind(schema,limit+1,offset).all();
    const rows=result.results||[];
    return answer(200,{templates:rows.slice(0,limit).map(({id,created,recipe})=>({id,created,recipe:JSON.parse(recipe)})),next_offset:rows.length>limit?offset+limit:null});
}
async function routes(request,env){
    const url=new URL(request.url),path=url.pathname,method=request.method;
    if(method==="GET"&&path==="/health")return answer(200,{status:"ok",schema:1,open_signup:signup(env),license:"AGPL-3.0-or-later",source:sourceUrl(env)});
    if(!env.DB)return err(503,"Registry not configured");
    if(method==="GET"&&path==="/v1/templates")return feed(request,env,url);
    if(!ready(env))return err(503,"Registry writes not configured");
    if(method==="GET"&&path==="/v1/admin/reports"){
        if(!await equalSecret(bearer(request),env.EMOCUT_ADMIN_TOKEN))return err(403,"Admin token required");
        const rows=(await env.DB.prepare("SELECT id,template,reason,created FROM reports ORDER BY id DESC LIMIT 100").all()).results||[];
        return answer(200,{reports:rows});
    }
    if(method==="POST"&&path==="/v1/publishers"){
        if(!signup(env))return err(403,"Open publisher signup disabled");
        try{exact(await readJson(request),[]);}catch{return err(400,"Invalid registration");}
        const ip=await peer(request,env);
        if(!await rate(env,"global","signup-day",500,86400)||!await rate(env,ip,"signup-ip",4))return err(429,"Rate limit");
        const secret=token(),publisherId=id();
        await env.DB.prepare("INSERT INTO publishers VALUES(?,?,?)").bind(publisherId,hex(await digest(secret)),timestamp()).run();
        return answer(201,{publisher_id:publisherId,token:secret});
    }
    if(method==="POST"&&path==="/v1/templates"){
        const owner=await publisher(request,env);if(!owner)return err(403,"Publisher credential required");
        let recipe;try{recipe=validateRecipe(await readJson(request));}catch{return err(400,"Invalid template");}
        const ip=await peer(request,env);
        if(!await rate(env,"global","publish-day",2000,86400)||!await rate(env,ip,"publish-ip",12)||!await rate(env,owner,"publish-owner",12))return err(429,"Rate limit");
        const templateId=id(),created=timestamp();
        await env.DB.prepare("INSERT INTO templates VALUES(?,?,?,?)").bind(templateId,created,recipe.category,JSON.stringify(recipe)).run();
        return answer(201,{id:templateId,created,recipe});
    }
    if(method==="POST"&&path==="/v1/reports"){
        let template,reason;try{const body=await readJson(request);exact(body,["id","reason"]);if(!validId(body.id))throw Error();template=body.id;reason=label(body.reason,240);}catch{return err(400,"Invalid report");}
        const ip=await peer(request,env);
        if(!await rate(env,"global","report-day",1000,86400)||!await rate(env,ip,"report-ip",6))return err(429,"Rate limit");
        const exists=await env.DB.prepare("SELECT 1 AS ok FROM templates WHERE id=?").bind(template).first();
        if(!exists)return err(404,"Template not found");
        await env.DB.prepare("INSERT INTO reports(template,reason,created) VALUES(?,?,?)").bind(template,reason,timestamp()).run();
        return answer(201,{status:"reported"});
    }
    if(method==="DELETE"&&(path.startsWith("/v1/templates/")||path.startsWith("/v1/admin/publishers/"))){
        if(!await equalSecret(bearer(request),env.EMOCUT_ADMIN_TOKEN))return err(403,"Admin token required");
        const item=path.split("/").at(-1);if(!validId(item))return err(404,"Not found");
        const revoking=path.startsWith("/v1/admin/publishers/");
        // Foreign-key cascade removes reports atomically when moderating a template.
        const result=revoking?await env.DB.prepare("DELETE FROM publishers WHERE id=?").bind(item).run():await env.DB.prepare("DELETE FROM templates WHERE id=?").bind(item).run();
        return result.meta?.changes>0?answer(200,revoking?{revoked:true}:{deleted:true}):err(404,"Not found");
    }
    return err(404,"Not found");
}
export default{
    async fetch(request,env){
        try{return await routes(request,env);}
        catch(e){
            // Do not log aliases, IPs, credentials, SQL errors, or bodies in the response.
            if(String(e?.message||"").includes("registry full"))return err(507,"Registry is full");
            return err(503,"Registry temporarily unavailable");
        }
    },
    async scheduled(_event,env){
        // Bounded work, one indexed cleanup query per hourly Cron. Retain no historic IP data.
        if(env.DB)await env.DB.prepare("DELETE FROM rate_windows WHERE rowid IN (SELECT rowid FROM rate_windows WHERE expires < ? ORDER BY expires LIMIT 10000)").bind(timestamp()).run();
    }
};

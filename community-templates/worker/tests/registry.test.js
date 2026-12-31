// SPDX-License-Identifier: AGPL-3.0-or-later
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import { Miniflare, convertV4MiniflareOptions } from "miniflare";
import { createHash } from "node:crypto";
import { parseStrictJson, validateRecipe } from "../src/recipe.js";

const ADMIN="test-admin-credential-0000000000000";
const INVITE="test-invite-credential-000000000000";
const RATE="test-rate-key-00000000000000000000";
const recipe={schema:1,title:"Pulse City test",author:"Test artist",description:"Style-only preview",category:"Beat",shots:[{effect:"capcraft.pulse-ring",strength:64,bpm:128,transition:"capcraft.flash-zoom",transition_ms:180}]};

async function runtime(t,open=true,seed=false){
    const mf=new Miniflare(convertV4MiniflareOptions({
        modules:[{type:"ESModule",path:fileURLToPath(new URL("../src/index.js",import.meta.url))},{type:"ESModule",path:fileURLToPath(new URL("../src/recipe.js",import.meta.url))}],
        modulesRoot:fileURLToPath(new URL("../src/",import.meta.url)),
        compatibilityDate:"2026-12-01",
        d1Databases:{DB:"00000000-0000-0000-0000-000000000001"},
        bindings:{EMOCUT_ADMIN_TOKEN:ADMIN,EMOCUT_PUBLISH_TOKEN:INVITE,EMOCUT_RATE_SECRET:RATE,EMOCUT_OPEN_SIGNUP:open?"1":"0",EMOCUT_SOURCE_URL:"https://example.invalid/source"}
    }));
    t.after(()=>mf.dispose());
    const db=await mf.getD1Database("DB");
    // D1 exec uses line-based SQL; execute complete statements, including trigger bodies.
    async function migrate(filename){
        const sql=await readFile(new URL("../migrations/"+filename,import.meta.url),"utf8");
        let current="",trigger=false;
        for(const line of sql.split("\n")){
            if(!line.trim()||line.trimStart().startsWith("--"))continue;
            if(!current)trigger=line.trimStart().startsWith("CREATE TRIGGER");
            current+=line+"\n";
            if((trigger&&line.trimEnd().endsWith("END;"))||(!trigger&&line.trimEnd().endsWith(";"))){
                await db.prepare(current.trim()).run();current="";
            }
        }
        assert.equal(current,"");
    }
    await migrate("0001_registry.sql");
    if(seed){
        await db.prepare("INSERT INTO templates VALUES(?,?,?,?)").bind("a".repeat(32),1,"Beat",JSON.stringify(recipe)).run();
        await db.prepare("INSERT INTO reports(template,reason,created) VALUES(?,?,?)").bind("a".repeat(32),"Preserve this report",1).run();
    }
    await migrate("0002_creator_slots.sql");
    async function req(path,{method="GET",body,credential,ip="203.0.113.7",raw}={}){
        const headers={"CF-Connecting-IP":ip};
        if(body!==undefined||raw!==undefined)headers["Content-Type"]="application/json";
        if(credential)headers["Authorization"]="Bearer "+credential;
        const r=await mf.dispatchFetch("http://localhost"+path,{method,headers,body:raw??(body!==undefined?JSON.stringify(body):undefined)});
        return{code:r.status,body:await r.json()};
    }
    return{mf,db,req};
}

test("strict shared recipe parser",()=>{
    assert.deepEqual(validateRecipe(parseStrictJson(JSON.stringify(recipe))),recipe);
    assert.throws(()=>parseStrictJson('{"schema":1,"schema":1}'));
    assert.throws(()=>parseStrictJson('{"schema":1.0}'));
    assert.throws(()=>parseStrictJson('{"schema":1e0}'));
    assert.throws(()=>parseStrictJson('{"schema":1} trailing'));
    assert.throws(()=>validateRecipe({...recipe,media:"secret.jpg"}));
    assert.throws(()=>validateRecipe({...recipe,shots:[{...recipe.shots[0],bpm:true}]}));
    assert.throws(()=>validateRecipe({...recipe,shots:[{...recipe.shots[0],effect:"https://example.org"}]}));
    assert.throws(()=>validateRecipe({...recipe,title:"x\u202ey"}));
    assert.throws(()=>validateRecipe({...recipe,title:"\ud800"}));
});

test("actual Miniflare Workers/D1 public registry workflow",async t=>{
    const{db,req}=await runtime(t,true);
    assert.equal((await req("/health")).body.open_signup,true);
    assert.equal((await req("/health")).body.license,"AGPL-3.0-or-later");
    assert.equal((await req("/health")).body.source,"https://example.invalid/source");
    assert.deepEqual((await req("/v1/templates")).body.templates,[]);
    assert.equal((await req("/v1/templates",{method:"POST",body:recipe})).code,403);
    const registration=await req("/v1/publishers",{method:"POST",body:{}});
    assert.equal(registration.code,201);
    const{publisher_id,token}=registration.body;
    assert.match(token,/^[a-f0-9]{64}$/);
    const stored=await db.prepare("SELECT digest FROM publishers WHERE id=?").bind(publisher_id).first();
    assert.notEqual(stored.digest,token);
    assert.equal(stored.digest,createHash("sha256").update(token).digest("hex"));
    const item=await req("/v1/templates",{method:"POST",body:recipe,credential:token});
    assert.equal(item.code,201);const id=item.body.id;
    assert.equal((await req("/v1/templates?limit=1&offset=0")).body.templates[0].id,id);
    assert.deepEqual((await req("/v1/templates?category=Beat")).body.templates[0].recipe,recipe);
    assert.deepEqual((await req("/v1/templates?category=Motion")).body.templates,[]);
    assert.deepEqual((await req("/v1/templates?offset=1")).body.templates,[]);
    assert.equal((await req("/v1/templates?offset=0&offset=1")).code,400);
    assert.equal((await req("/v1/templates?limit=200")).code,400);
    assert.equal((await req("/v1/templates?category=not-real")).code,400);
    for(const body of [{...recipe,audio:"secret.mp3"},{...recipe,title:"\n"},{...recipe,shots:[]},{...recipe,shots:[{...recipe.shots[0],transition:"../bad"}]}]){
        assert.equal((await req("/v1/templates",{method:"POST",body,credential:token})).code,400);
    }
    assert.equal((await req("/v1/templates",{method:"POST",raw:'{"schema":1,"schema":1}',credential:token})).code,400);
    assert.equal((await req("/v1/templates",{method:"POST",raw:'x'.repeat(12289),credential:token})).code,400);
    assert.equal((await req("/v1/reports",{method:"POST",body:{id,reason:"Check this style"}})).code,201);
    assert.equal((await req("/v1/admin/reports",{credential:token})).code,403);
    assert.equal((await req("/v1/admin/reports",{credential:ADMIN})).body.reports.length,1);
    assert.equal((await req("/v1/templates/"+id,{method:"DELETE",credential:token})).code,403);
    assert.equal((await req("/v1/templates/"+id,{method:"DELETE",credential:ADMIN})).body.deleted,true);
    assert.deepEqual((await req("/v1/templates")).body.templates,[]);
    assert.equal((await req("/v1/admin/reports",{credential:ADMIN})).body.reports.length,0);
    assert.equal((await db.prepare("SELECT count FROM registry_counts WHERE kind='reports'").first()).count,0);
    assert.equal((await req("/v1/admin/publishers/"+publisher_id,{method:"DELETE",credential:ADMIN})).body.revoked,true);
    assert.equal((await req("/v1/templates",{method:"POST",body:recipe,credential:token})).code,403);
    assert.equal((await req("/v1/templates",{method:"POST",body:recipe,credential:INVITE})).code,201);
    await db.prepare("UPDATE registry_counts SET count=10000 WHERE kind='templates'").run();
    assert.equal((await req("/v1/templates",{method:"POST",body:recipe,credential:INVITE})).code,507);
    // Four per-peer signups per fixed minute, then 429.
    for(let i=0;i<4;i++)assert.equal((await req("/v1/publishers",{method:"POST",body:{},ip:"203.0.113.8"})).code,201);
    assert.equal((await req("/v1/publishers",{method:"POST",body:{},ip:"203.0.113.8"})).code,429);
    const rows=(await db.prepare("SELECT key FROM rate_windows").all()).results;
    assert.ok(rows.length>0&&rows.every(row=>!row.key.includes("203.0.113")));
});
test("signup disabled still permits invite publishing",async t=>{
    const {req}=await runtime(t,false);
    assert.equal((await req("/health")).body.open_signup,false);
    assert.equal((await req("/v1/publishers",{method:"POST",body:{}})).code,403);
    assert.equal((await req("/v1/templates",{method:"POST",body:recipe,credential:INVITE})).code,201);
    assert.equal((await req("/v1/templates")).body.templates.length,1);
});

test("creator slot registry v2 preserves timings and optional cover alongside v1",async t=>{
    const slot={duration_us:750000,speed:1000000,transform:[1000000,0,0,0,1000000,1000000,1000000],effects:[{id:"capcraft.impact-jolt",params:{amount:50000000},enabled:true}],transition:null,keys:[],flip_h:false,flip_v:false};
    const creator={schema:2,title:"Creator",author:"Creator",description:"Two slots",category:"Motion",width:1080,height:1920,fps:30,slots:[slot,slot],cover:"A".repeat(24576)};
    assert.deepEqual(validateRecipe(creator),creator);
    assert.throws(()=>validateRecipe({...creator,cover:"wrong"}));
    assert.throws(()=>validateRecipe({...creator,path:"private.jpg"}));
    assert.throws(()=>validateRecipe({...creator,slots:[{...slot,duration_us:0}]}));
    const {req}=await runtime(t);
    assert.equal((await req("/v1/templates",{method:"POST",body:recipe,credential:INVITE})).code,201);
    assert.equal((await req("/v1/templates",{method:"POST",body:creator,credential:INVITE})).code,201);
    const rows=(await req("/v1/templates")).body.templates.map(x=>x.recipe);
    assert.ok(rows.every(r=>r.schema===1));
    assert.deepEqual((await req("/v1/templates?schema=2")).body.templates.map(x=>x.recipe),[creator]);
});

test("D1 migration preserves existing v1 rows, reports and counters",async t=>{
    const {db,req}=await runtime(t,true,true);
    assert.deepEqual((await req("/v1/templates")).body.templates[0].recipe,recipe);
    assert.equal((await req("/v1/admin/reports",{credential:ADMIN})).body.reports[0].reason,"Preserve this report");
    assert.equal((await db.prepare("SELECT count FROM registry_counts WHERE kind='templates'").first()).count,1);
    assert.equal((await db.prepare("SELECT count FROM registry_counts WHERE kind='reports'").first()).count,1);
    await req("/v1/templates/"+"a".repeat(32),{method:"DELETE",credential:ADMIN});
    assert.equal((await db.prepare("SELECT count FROM registry_counts WHERE kind='reports'").first()).count,0);
});

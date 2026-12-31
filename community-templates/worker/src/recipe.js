// SPDX-License-Identifier: AGPL-3.0-or-later
export const MAX_BODY = 32768;
export const EFFECTS = new Set(["none","capcraft.beat-punch","capcraft.perspective-swing","capcraft.embers","capcraft.directional-streak","concat.vignette","capcraft.pulse-ring","capcraft.speed-rays","capcraft.anamorphic-flare","capcraft.crystal-bokeh","capcraft.aurora-veil","capcraft.echo-fan"]);
export const TRANSITIONS = new Set(["none","capcraft.flash-zoom","concat.blur-dissolve","concat.light-leak-flash","concat.fade-black","concat.zoom-transition","concat.dissolve"]);
export const CATEGORIES = new Set(["Beat","Cinematic","Motion"]);

export function exact(v, keys){
    if(v===null || typeof v!=="object" || Array.isArray(v) || Object.keys(v).length!==keys.length || keys.some(k=>!Object.hasOwn(v,k))) throw Error("Unexpected fields");
}
export function label(v,max){
    if(typeof v!=="string" || !v.trim() || v.length>max || /[\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/.test(v)) throw Error("Invalid text");
    // Unpaired surrogates are ambiguous across Kotlin, Python, JSON, SQLite.
    if(!v.isWellFormed()) throw Error("Invalid Unicode");
    return v.trim();
}
function integer(v,min,max){
    if(!Number.isSafeInteger(v)||v<min||v>max)throw Error("Invalid integer");
    return v;
}
const slotEffects=new Set([...EFFECTS,"capcraft.impact-jolt","capcraft.spring-roll","capcraft.pixel-drop","capcraft.prism-scan","capcraft.orbit-focus","capcraft.zoom-smear","capcraft.corner-flash","capcraft.shadow-accent","capcraft.paper-fold","capcraft.neon-orbit"]);
const bounds=[[50000,8000000],[-3000000,3000000],[-3000000,3000000],[-180000000,180000000],[100000,10000000],[100000,10000000],[0,1000000]];
const props=["scale","offsetX","offsetY","rotation","opacity"];
function knobs(v){
    if(!v||typeof v!=="object"||Array.isArray(v)||Object.keys(v).length>16)throw Error("Invalid params");
    for(const [k,n] of Object.entries(v)){
        if(!/^[A-Za-z][A-Za-z0-9_]{0,31}$/.test(k)||["path","url","file","source","name","media","font","script","command"].includes(k.toLowerCase()))throw Error("Invalid param");
        integer(n,-10000000000,10000000000);
    }
}
function slotRecipe(t){
    exact(t,["schema","title","author","description","category","width","height","fps","slots","cover"]);
    integer(t.schema,2,2);if(!CATEGORIES.has(t.category))throw Error("Invalid category");
    for(const k of ["width","height"])if(integer(t[k],64,2160)%2)throw Error("Invalid dimension");
    integer(t.fps,15,60);if(t.cover!==null&&(typeof t.cover!=="string"||!(/^[A-Za-z0-9+/]{24576}$/).test(t.cover)))throw Error("Invalid cover");
    if(!Array.isArray(t.slots)||t.slots.length<1||t.slots.length>16)throw Error("Invalid slots");
    let total=0;
    for(const [i,s] of t.slots.entries()){
        exact(s,["duration_us","transform","effects","transition","keys","flip_h","flip_v","speed"]);
        total+=integer(s.duration_us,100000,30000000);integer(s.speed,62500,16000000);
        if(typeof s.flip_h!=="boolean"||typeof s.flip_v!=="boolean")throw Error("Invalid flip");
        if(!Array.isArray(s.transform)||s.transform.length!==7)throw Error("Invalid transform");
        s.transform.forEach((v,j)=>integer(v,...bounds[j]));
        if(!Array.isArray(s.effects)||s.effects.length>8)throw Error("Invalid effects");
        for(const e of s.effects){exact(e,["id","params","enabled"]);if(e.id==="none"||!slotEffects.has(e.id)||typeof e.enabled!=="boolean")throw Error("Unsupported effect");knobs(e.params);}
        if(s.transition!==null){const e=s.transition;exact(e,["id","duration_us","params"]);if(i===0||e.id==="none"||!TRANSITIONS.has(e.id))throw Error("Invalid transition");integer(e.duration_us,1,Math.min(s.duration_us,t.slots[i-1].duration_us));knobs(e.params);}
        if(!Array.isArray(s.keys)||s.keys.length>32)throw Error("Invalid keys");
        for(const k of s.keys){exact(k,["property","at","value","ease"]);const j=props.indexOf(k.property);if(j<0)throw Error("Invalid property");integer(k.at,0,1000000);integer(k.value,...bounds[j===4?6:j]);if(!Array.isArray(k.ease)||k.ease.length!==4)throw Error("Invalid ease");k.ease.forEach(v=>integer(v,0,1000000));}
    }
    if(total>180000000)throw Error("Too long");
    return {...t,title:label(t.title,64),author:label(t.author,48),description:label(t.description,240)};
}
export function validateRecipe(t){
    if(t?.schema===2)return slotRecipe(t);
    exact(t,["schema","title","author","description","category","shots"]);
    if(integer(t.schema,1,1)!==1 || !CATEGORIES.has(t.category)) throw Error("Invalid schema");
    if(!Array.isArray(t.shots)||t.shots.length<1||t.shots.length>8)throw Error("Use 1–8 shots");
    const shots=t.shots.map(s=>{
        exact(s,["effect","strength","bpm","transition","transition_ms"]);
        if(!EFFECTS.has(s.effect)||!TRANSITIONS.has(s.transition))throw Error("Unsupported preset");
        return{effect:s.effect,strength:integer(s.strength,10,100),bpm:integer(s.bpm,60,180),transition:s.transition,transition_ms:integer(s.transition_ms,100,500)};
    });
    return{schema:1,title:label(t.title,64),author:label(t.author,48),description:label(t.description,240),category:t.category,shots};
}

/** Strict bounded JSON parser; rejects duplicate keys, invalid escapes, non-integer
 * numbers, non-finite values and excessive nesting. No dynamic code evaluation. */
export function parseStrictJson(raw){
    let i=0;
    function ws(){while(i<raw.length&&/[\t\n\r ]/.test(raw[i]))i++;}
    function string(){
        if(raw[i]!=='"')throw Error("Expected string");
        const start=i++;
        while(i<raw.length){const c=raw[i++];if(c==='"')return JSON.parse(raw.slice(start,i));if(c==='\\'){if(i===raw.length)throw Error("Invalid escape");i++;}else if(c.charCodeAt(0)<32)throw Error("Invalid control");}
        throw Error("Unclosed string");
    }
    function value(depth){
        if(depth>12)throw Error("Too deep");
        ws();const c=raw[i];
        if(c==='"')return string();
        if(c==='{'){
            i++;ws();const out=Object.create(null);const keys=new Set();
            if(raw[i]==='}'){i++;return out;}
            while(true){ws();const k=string();if(keys.has(k))throw Error("Duplicate key");keys.add(k);ws();if(raw[i++]!==':')throw Error("Expected colon");out[k]=value(depth+1);ws();const sep=raw[i++];if(sep==='}')return out;if(sep!==',')throw Error("Expected comma");}
        }
        if(c==='['){i++;ws();const out=[];if(raw[i]===']'){i++;return out;}while(true){out.push(value(depth+1));ws();const sep=raw[i++];if(sep===']')return out;if(sep!==',')throw Error("Expected comma");}}
        for(const [word,v] of [["true",true],["false",false],["null",null]])if(raw.startsWith(word,i)){i+=word.length;return v;}
        const m=/^-?(?:0|[1-9]\d*)(?:\.\d+)?(?:[eE][+-]?\d+)?/.exec(raw.slice(i));
        if(!m)throw Error("Invalid value");
        i+=m[0].length;
        // Python backend rejects 1.0, 1e0, boolean as integer, and oversized numbers.
        if(!/^-?(?:0|[1-9]\d*)$/.test(m[0])||!Number.isSafeInteger(Number(m[0])))throw Error("Invalid integer");
        return Number(m[0]);
    }
    ws();const v=value(0);ws();if(i!==raw.length)throw Error("Trailing data");return v;
}

export async function readJson(request){
    if((request.headers.get("content-type")||"").split(";")[0].trim().toLowerCase()!=="application/json")throw Error("Expected JSON");
    const length=request.headers.get("content-length");
    if(length!==null&&(!/^\d+$/.test(length)||Number(length)<=0||Number(length)>MAX_BODY))throw Error("Body too large or empty");
    const reader=request.body?.getReader();if(!reader)throw Error("Empty body");
    const chunks=[];let total=0;
    try{
        while(true){const{done,value}=await reader.read();if(done)break;total+=value.length;if(total>MAX_BODY){await reader.cancel();throw Error("Body too large");}chunks.push(value);}
    }finally{reader.releaseLock();}
    if(total===0||(length!==null&&Number(length)!==total))throw Error("Body length mismatch");
    const bytes=new Uint8Array(total);let offset=0;for(const chunk of chunks){bytes.set(chunk,offset);offset+=chunk.length;}
    return parseStrictJson(new TextDecoder("utf-8",{fatal:true}).decode(bytes));
}

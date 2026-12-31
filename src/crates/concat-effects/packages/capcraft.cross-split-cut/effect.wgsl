struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let q=sign(uv-.5);let m=1.-smoothstep(p*.68-.04,p*.68+.04,min(abs(uv.x-.5),abs(uv.y-.5)));let a=from_at(uv-q*p*k*.25);return mix(a,to_at(uv),m);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
let entry=mix(from_at(uv),x,smoothstep(0.,.09,p));
return mix(entry,to_at(uv),smoothstep(.91,1.,p));
}

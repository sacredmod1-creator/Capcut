struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let sh=vec2<f32>(gate*k*.095,0);let a=from_at(uv+sh);let am=from_at(uv-sh);let b=to_at(uv-sh);let bp=to_at(uv+sh);let c=mix(a,b,p);return vec4<f32>(mix(vec3<f32>(a.r,a.g,am.b),vec3<f32>(bp.r,b.g,b.b),p),c.a);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
let entry=mix(from_at(uv),x,smoothstep(0.,.09,p));
return mix(entry,to_at(uv),smoothstep(.91,1.,p));
}

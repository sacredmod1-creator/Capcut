struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let mask=1.-smoothstep(p-.11,p+.11,(abs(uv.x-.5)+abs(uv.y-.5)));let a=from_at((uv-.5)/(1.+k*gate*.45)+.5);let b=to_at((uv-.5)/(1.+k*(1.-p)*.5)+.5);return mix(a,b,mask);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
let entry=mix(from_at(uv),x,smoothstep(0.,.09,p));
return mix(entry,to_at(uv),smoothstep(.91,1.,p));
}

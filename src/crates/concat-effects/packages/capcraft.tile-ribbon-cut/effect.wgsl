struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let col=floor(uv.x*7.);let f=fract(col*.5);let d=mix(uv.y,1.-uv.y,step(.2,f));let m=1.-smoothstep(p-.06,p+.06,d);let v=vec2<f32>(0.,(1.-p)*k*.12);let a=from_at(uv+v*gate);let b=to_at(uv-v*gate);return mix(a,b,m);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
return mix(mix(from_at(uv),x,smoothstep(0.,.09,p)),to_at(uv),smoothstep(.91,1.,p));
}
struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let v=uv.x+.10*sin(uv.y*10.+p*4.);let edge=p*1.20-.10;let m=1.-smoothstep(edge-.035,edge+.035,v);let a=from_at(uv);let b=to_at(uv);let c=mix(a,b,m);let g=exp(-abs(v-edge)*35.)*gate*k;return vec4<f32>(c.rgb+vec3<f32>(.4,.65,.9)*g*c.a,c.a);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
return mix(mix(from_at(uv),x,smoothstep(0.,.09,p)),to_at(uv),smoothstep(.91,1.,p));
}
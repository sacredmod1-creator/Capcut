struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let r=length(uv-.5);let edge=p*.82;let m=1.-smoothstep(edge-.035,edge+.035,r);let c=mix(from_at(uv),to_at(uv),m);let tint=.5+.5*cos(vec3<f32>(0.,2.09,4.18)+atan2(uv.y-.5,uv.x-.5)+p*7.);let g=exp(-abs(r-edge)*36.)*gate*k;return vec4<f32>(c.rgb+tint*g*c.a,c.a);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
return mix(mix(from_at(uv),x,smoothstep(0.,.09,p)),to_at(uv),smoothstep(.91,1.,p));
}
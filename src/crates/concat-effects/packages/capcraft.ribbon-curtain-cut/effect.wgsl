struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let d=uv.x+.10*sin(uv.y*10.+p*4.);let edge=p*1.2-.10;let mask=1.-smoothstep(edge-.04,edge+.04,d);let c=mix(from_at(uv),to_at(uv),mask);let light=exp(-pow((d-edge)/.04,2.))*gate*k;return vec4<f32>(c.rgb+vec3<f32>(.45,.30,.62)*light*c.a,c.a);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
return mix(mix(from_at(uv),x,smoothstep(0.,.09,p)),to_at(uv),smoothstep(.91,1.,p));
}
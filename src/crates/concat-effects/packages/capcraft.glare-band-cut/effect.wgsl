struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let pos=uv.x*.75+uv.y*.25;let edge=p*1.2-.10;let m=1.-smoothstep(edge-.07,edge+.07,pos);let c=mix(from_at(uv),to_at(uv),m);let glow=exp(-pow((pos-edge)/.10,2.))*gate*k*.72;return vec4<f32>(c.rgb+vec3<f32>(.9,.84,.7)*glow*c.a,c.a);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
let entry=mix(from_at(uv),x,smoothstep(0.,.09,p));
return mix(entry,to_at(uv),smoothstep(.91,1.,p));
}

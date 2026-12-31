struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let v=uv-.5;let a=atan2(v.y,v.x);let r=length(v)*(1.+.22*cos(a*5.));let m=1.-smoothstep(p*.95-.035,p*.95+.035,r);let x=from_at(v/(1.+gate*k*.38)+.5);let y=to_at(v/(1.+gate*k*.13)+.5);return mix(x,y,m);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
return mix(mix(from_at(uv),x,smoothstep(0.,.09,p)),to_at(uv),smoothstep(.91,1.,p));
}
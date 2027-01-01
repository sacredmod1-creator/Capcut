// Independent EmoCut implementation of a general motion-effect family; no imported reference shaders or artwork.
// SPDX-License-Identifier: AGPL-3.0-or-later
const PI108:f32=3.14159265359;
const TAU108:f32=6.28318530718;
fn rotate108(p:vec2f,a:f32)->vec2f{return vec2f(p.x*cos(a)-p.y*sin(a),p.x*sin(a)+p.y*cos(a));}
fn hash108(p:vec2f)->f32 {
 var n=bitcast<u32>(i32(p.x)) ^ (bitcast<u32>(i32(p.y))*0x9e3779b9u);
 n=(n^(n>>16u))*0x7feb352du;n=(n^(n>>15u))*0x846ca68bu;
 return f32((n^(n>>16u))>>8u)/16777216.;
}
fn noise108(p:vec2f)->f32 {let i=floor(p);let f=fract(p);let s=f*f*(3.-2.*f);
 return mix(mix(hash108(i),hash108(i+vec2f(1.,0.)),s.x),mix(hash108(i+vec2f(0.,1.)),hash108(i+vec2f(1.,1.)),s.x),s.y);}
struct Params {amount:f32,speed:f32,pitch:f32,roll:f32}
fn effect(uv:vec2f)->vec4f {
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let aspect=frame.size.x/max(frame.size.y,1.);

let lon=(uv.x-.5)*TAU108;let lat=(.5-uv.y)*PI108;
let v=vec3f(cos(lat)*sin(lon),sin(lat),cos(lat)*cos(lon));
let a=params.pitch*PI108/180.;let b=params.roll*PI108/180.;
let w=vec3f(v.x,v.y*cos(a)-v.z*sin(a),v.y*sin(a)+v.z*cos(a));
let r=vec3f(w.x*cos(b)-w.y*sin(b),w.x*sin(b)+w.y*cos(b),w.z);
let coord=vec2f(fract(atan2(r.x,r.z)/TAU108+.5+t*.15),.5-asin(clamp(r.y,-1.,1.))/PI108);
let out108=sample(coord).rgb;

return vec4f(mix(c.rgb,clamp(out108,vec3f(0.),vec3f(1.)),k),c.a);
}

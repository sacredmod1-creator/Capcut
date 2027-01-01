// Original native shader. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,depth:f32}
fn hash106(v:vec2<f32>)->f32 {
    var h=bitcast<u32>(i32(v.x)) ^ (bitcast<u32>(i32(v.y)) * 0x9e3779b9u);
    h=(h^(h>>16u))*0x7feb352du;
    h=(h^(h>>15u))*0x846ca68bu;
    return f32((h^(h>>16u))>>8u)/16777216.0;
}
fn rot106(v:vec2<f32>,a:f32)->vec2<f32> { return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a)); }
fn angle106(v:vec2<f32>)->f32 { if(length(v)<0.000001) {return 0.;} return atan2(v.y,v.x); }
fn effect(uv:vec2<f32>)->vec4<f32> {
  let c=sample(uv); let k=params.amount*.01; if(k<=0.) { return c; }
  let t=frame.clip_time*params.speed*.01; let d=params.depth*.01;let p=uv-.5;

let edge=.43+.15*sin(t*2.)+.037*sin(uv.y*42.)+.022*sin(uv.y*93.+t);
let dist=uv.x-edge;let seam=1.-smoothstep(.012,.024,abs(dist));
let side=smoothstep(-.004,.004,dist);
let paper=sample(.5+(p+vec2<f32>(.035*sin(t),-.025))/(1.+d*.11)).rgb;
let grain=(hash106(floor(uv*frame.size*.5))-.5)*.055;
let printed=mix(paper,vec3<f32>(dot(paper,vec3<f32>(.3,.59,.11)))*vec3<f32>(1.04,.85,.70),.63*d);
let shadow=exp(-max(0.,dist)*37.)*side;
let result=mix(c.rgb,printed+grain,side*d)-vec3<f32>(shadow*.19*d)+vec3<f32>(.83,.77,.63)*seam*d*.63;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

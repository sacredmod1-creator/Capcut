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

let q=rot106(p,t*.64);let ang=angle106(q);let radius=length(q);
let sectors=.5+.5*cos(ang*7.+t*2.);
let window=smoothstep(.32,.72,sectors)*smoothstep(.06,.2,radius);
let color=.45+.55*cos(vec3<f32>(0.,2.09,4.18)+ang*2.+t);
let roll=1.-smoothstep(.55,.85,radius);
let result=c.rgb*(1.-(.3+.26*(1.-window))*d*roll)+color*window*.37*d*roll;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

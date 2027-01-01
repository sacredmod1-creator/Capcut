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

let phase=.5+.5*sin(t*5.);let scale=1.+.24*d*phase;
let center=vec2<f32>(sin(t*1.6),cos(t*1.3))*.045*d;let q=p-center;
let box=max(abs(q.x),abs(q.y));let layer=floor(clamp((.5-box)*8.,0.,3.));
let edge=abs(fract((.5-box)*8.)-.5);let u=q/(scale+.095*layer*d)+center+.5;
let crop=sample(u).rgb;
let line=1.-smoothstep(.42,.49,edge);let vign=1.-.07*layer*d;
let result=crop*vign + vec3<f32>(.14,.23,.33)*(1.-line)*phase*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

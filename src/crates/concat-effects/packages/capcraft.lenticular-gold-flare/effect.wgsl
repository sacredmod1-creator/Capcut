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

let center=vec2<f32>(.5+.32*cos(t*1.8),.42+.22*sin(t*1.8));let q=uv-center;
let bright=exp(-length(q*vec2<f32>(2.7,5.7))*3.2);
let streak=exp(-abs(q.y)*80.)*exp(-abs(q.x)*5.4);
let ghost=exp(-pow(abs((length((uv-(1.-center))*vec2<f32>(1.,1.24))-.11)*26.),2.));
let prism=c.rgb*(1.+bright*.10*d);
let result=prism+vec3<f32>(.56,.28,.06)*(bright*.68+streak*.48)*d+vec3<f32>(.05,.26,.26)*ghost*.36*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

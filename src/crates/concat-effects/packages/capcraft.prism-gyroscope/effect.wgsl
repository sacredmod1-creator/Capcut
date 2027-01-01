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

let a= t*2.6;let q=rot106(p,a);let r=length(q*vec2<f32>(1.,1.52));
let ring=exp(-pow(abs((r-.31)*14.),2.));let tangent=vec2<f32>(-q.y,q.x);
let v=rot106(tangent,-a)*ring*d*.24;let split=rot106(vec2<f32>(.035,.01),a)*ring*d;
let u=uv+v;let refr=vec3<f32>(sample(u+split).r,sample(u).g,sample(u-split).b);
let rim=exp(-abs(r-.32)*51.)*(.35+.65*pow(abs(sin(angle106(q)*3.+t*2.)),4.));
let result=mix(c.rgb,refr,ring)+vec3<f32>(.24,.10,.38)*rim*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

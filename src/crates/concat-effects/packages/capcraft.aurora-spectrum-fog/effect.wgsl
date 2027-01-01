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

let q=p;let wave1= q.y+.15*sin(q.x*9.+t*1.8)+.17*cos(t*.9);
let wave2= q.y-.12+ .19*cos(q.x*7.-t*1.3);
let a=exp(-pow(abs(wave1*6.),2.));let b=exp(-pow(abs(wave2*8.),2.));
let spectrum=.4+.6*cos(vec3<f32>(0.,2.09,4.18)+q.x*4.+t*.75);
let fog=vec3<f32>(.08,.30,.25)*a+spectrum*b*.23;
let result=c.rgb*(1.-(a+b)*.11*d)+fog*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

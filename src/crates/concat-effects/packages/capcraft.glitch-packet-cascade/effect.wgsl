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

let tick=floor(t*8.);let size=vec2<f32>(9.,15.);let q=uv*size+vec2<f32>(0.,t*3.5);
let cell=floor(q);let rnd=hash106(cell+vec2<f32>(tick,4.));let gate=smoothstep(.53,.79,rnd);
let drive=vec2<f32>((hash106(cell+vec2<f32>(tick,11.))-.5)*.27, (hash106(cell+3.)-.5)*.085)*d*gate;
let u=uv+drive;let spread=vec2<f32>(gate*d*.041,0.);
let pix=vec3<f32>(sample(u+spread).r,sample(u).g,sample(u-spread).b);
let border=(1.-smoothstep(0.,.09,fract(q.y)))*gate;let result=mix(c.rgb,pix,gate)+vec3<f32>(.15,.34,.36)*border*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

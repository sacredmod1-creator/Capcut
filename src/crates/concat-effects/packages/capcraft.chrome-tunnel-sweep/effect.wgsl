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

let q=p*vec2<f32>(1.,1.15);let r=length(q);let a=angle106(q);
let depth=1./max(.13,r);let bands=fract(depth*.48-t*.8);
let rim=exp(-abs(bands-.13)*15.)*smoothstep(.13,.23,r);
let ray=pow(abs(sin(a*5.+t*.55)),18.)*smoothstep(.12,.37,r);
let u=.5+p*(1.-.17*d*rim);
let refractColor=sample(u).rgb*(1.-.22*ray*d);
let result=refractColor+(vec3<f32>(.12,.29,.40)*rim+vec3<f32>(.28,.38,.46)*ray*.56)*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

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

let center=vec2<f32>(.5+.20*cos(t*2.),.5+.17*sin(t*2.));let q=uv-center;let r=length(q);
let insideLens=1.-smoothstep(.26,.30,r);
let segment=floor(r*29.);let facet=fract(r*29.);
let scale=1.-(.11+.034*segment)*d*insideLens;
let u=center+q*scale;let aberr=q*facet*d*.16;
let refractColor=vec3<f32>(sample(u+aberr).r,sample(u).g,sample(u-aberr).b);
let edge=exp(-abs(r-.28)*70.)+.40*exp(-abs(facet-.1)*24.)*insideLens;
let result=mix(c.rgb,refractColor,insideLens)+vec3<f32>(.10,.25,.30)*edge*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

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

let n=vec2<f32>(40.,52.)/(1.+d*.8);let snapped=(floor(uv*n)+.5)/n;
let z=abs(fract(uv.y-t*.43)-.5);let gate=1.-smoothstep(.13,.36,z);
let a=sample(snapped).rgb;let levels=7.-4.*d;
let quant=floor(a*levels+.5)/levels;
let band=smoothstep(.85,1.,fract(uv.y*n.y));
let line=exp(-abs(z-.13)*75.);
let result=mix(c.rgb,quant,gate*.88)+vec3<f32>(.08,.28,.29)*line*d-vec3<f32>(band*gate*.10*d);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

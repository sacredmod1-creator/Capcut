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

let splice=fract(t*.51);let y=uv.y-splice;let cut=1.-smoothstep(.006,.025,abs(y));
let weave=vec2<f32>(sin(t*5.)*.012,cos(t*3.)*.006)*d;
let shift=select(-.038,.038,y>0.)*d;
let pix=sample(uv+weave+vec2<f32>(shift,0.)).rgb;
let l=dot(pix,vec3<f32>(.2126,.7152,.0722));let tint=mix(pix,vec3<f32>(l*1.06,l*.89,l*.66),.45*d);
let grain=(hash106(floor(uv*frame.size*.7)+floor(t*17.))-.5)*.085*d;
let result=tint+grain-vec3<f32>(cut*.45*d)+vec3<f32>(.23,.08,.025)*exp(-abs(y-.018)*48.)*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

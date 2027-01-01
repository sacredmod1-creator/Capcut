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

let q=p+vec2<f32>(.28*cos(t*1.9),.27*sin(t*1.2));
let r=length(q*vec2<f32>(1.,1.25));
let wave=sin(q.x*23.+sin(q.y*15.+t*2.)*2.5)*.013+sin(q.y*31.+t)*.009;
let mask=1.-smoothstep(.14,.46,r+wave);let edge=exp(-pow(abs((r+wave-.31)*16.),2.));
let heat=mix(vec3<f32>(.42,.05,.02),vec3<f32>(.65,.34,.035),edge);
let grain=(hash106(floor(uv*frame.size*.5)+floor(t*12.))-.5)*.035;
let result=c.rgb*(1.-mask*.19*d)+heat*(mask*.48+edge*.3)*d+grain*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

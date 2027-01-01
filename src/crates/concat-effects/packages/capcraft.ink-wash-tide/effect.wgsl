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

let q=uv+vec2<f32>(sin(uv.y*17.+t*2.3),cos(uv.x*13.-t*1.6))*.009*d;
let stepv=.45+.23*sin(t*2.)+.12*sin(uv.y*14.+t);
let mask=1.-smoothstep(stepv-.15,stepv+.1,uv.x);
let a=sample(q).rgb;let l=dot(a,vec3<f32>(.2126,.7152,.0722));
let layers=floor(l*6.+.5)/6.;
let paper=mix(vec3<f32>(.09,.18,.25),vec3<f32>(.87,.80,.66),layers);
let fiber=(hash106(floor(uv*vec2<f32>(198.,260.)))-.5)*.078;
let result=mix(c.rgb,paper*.93+a*.22+fiber,mask*d*.92);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

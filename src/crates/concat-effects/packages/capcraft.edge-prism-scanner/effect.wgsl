// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,width:f32,gain:f32}
const TAU:f32=6.283185307;
fn hash107(v:vec2<f32>)->f32 {
    var h=bitcast<u32>(i32(v.x)) ^ (bitcast<u32>(i32(v.y)) * 0x9e3779b9u);
    h=(h^(h>>16u))*0x7feb352du;
    h=(h^(h>>15u))*0x846ca68bu;
    return f32((h^(h>>16u))>>8u)/16777216.0;
}
fn rot107(v:vec2<f32>,a:f32)->vec2<f32> { return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a)); }
fn angle107(v:vec2<f32>)->f32 { if(length(v)<0.000001){return 0.;} return atan2(v.y,v.x); }
fn effect(uv:vec2<f32>)->vec4<f32> {
  let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
  let t=frame.clip_time*params.speed*.01;

let texel=vec2<f32>(1./max(frame.size.x,1.),1./max(frame.size.y,1.))*2.5;
let gx=length(sample(uv+vec2<f32>(texel.x,0.)).rgb-sample(uv-vec2<f32>(texel.x,0.)).rgb);
let gy=length(sample(uv+vec2<f32>(0.,texel.y)).rgb-sample(uv-vec2<f32>(0.,texel.y)).rgb);
let e=smoothstep(.012,.25,(gx+gy)*(1.+params.gain*.032));
let phase=abs(fract(uv.x*.6+uv.y*.74-t*.52)-.5);
let band=1.-smoothstep(params.width*.0018,params.width*.0018+.13,phase);
let color=.5+.5*cos(vec3<f32>(0.,2.09,4.18)+uv.y*5.+t*3.);
let result=c.rgb*(1.-band*.38)+color*e*band*params.gain*.007+vec3<f32>(.04,.10,.16)*band*.48;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

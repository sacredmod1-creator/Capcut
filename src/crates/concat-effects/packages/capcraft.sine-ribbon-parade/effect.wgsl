// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,copies:f32,amplitude:f32}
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

let count=round(params.copies);let cell=floor(uv.x*count+t*.65);
let offset=fract(uv.x*count+t*.65)-.5;
let centerX=(cell+.5-t*.65)/count;let phase=centerX*TAU*1.12-t*1.65;
let wave=.5+sin(phase)*params.amplitude*.0027;let dy=uv.y-wave;
let local=vec2<f32>(offset/.82,dy/(.38+(1.-params.amplitude*.01)*.07));
let edge=max(abs(local.x),abs(local.y));let insideCard=1.-smoothstep(.46,.49,edge);
let border=1.-smoothstep(.49,.51,edge);let line=exp(-abs(uv.y-(.5+sin(uv.x*TAU*1.12-t*1.65)*params.amplitude*.0027))*80.);
let picture=sample(clamp(local+.5,vec2<f32>(0.),vec2<f32>(1.))).rgb;
let background=c.rgb*.24+vec3<f32>(.06,.19,.25)*line;
let result=mix(background,mix(vec3<f32>(.73,.81,.92),picture,insideCard),border);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

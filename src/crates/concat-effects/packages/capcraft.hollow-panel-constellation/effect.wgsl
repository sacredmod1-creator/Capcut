// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,count:f32,stroke:f32}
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

let n=round(params.count);let pos=uv*vec2<f32>(n,n*.8)+vec2<f32>(t*.4,t*.3);
let cell=floor(pos);let h=hash107(cell);let q=fract(pos)-.5;
let r=rot107(q,sin(t*1.85+h*TAU)*.32);let pulse=.26+.075*sin(t*2.5+h*TAU);
let edge=abs(max(abs(r.x)*.85,abs(r.y))-pulse);
let thickness=params.stroke*.0032;let line=1.-smoothstep(thickness*.66,thickness+.015,edge);
let color=.5+.5*cos(vec3<f32>(0.,2.09,4.18)+h*TAU+t);
let result=c.rgb*(1.-line*.46)+color*line*.55;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

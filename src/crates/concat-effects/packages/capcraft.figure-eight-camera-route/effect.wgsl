// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,extent:f32,bank:f32}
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

let a=t*2.1;let extent=params.extent*.0016;
let position=vec2<f32>(sin(a),sin(2.*a)*.52)*extent;
let rotation=cos(a)*sin(a*2.)*params.bank*.0029;
let zoom=1.+params.extent*.0036+params.bank*.0010;
let aspect=frame.size.x/max(frame.size.y,1.);
let corrected=rot107((uv-.5)*vec2<f32>(aspect,1.)/zoom,rotation);
let p=corrected/vec2<f32>(aspect,1.)+.5+position;
let result=sample(clamp(p,vec2<f32>(0.),vec2<f32>(1.))).rgb;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

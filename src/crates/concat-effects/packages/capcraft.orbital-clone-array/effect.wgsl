// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,copies:f32,spread:f32}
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

let aspect=frame.size.x/max(frame.size.y,1.);let p=(uv-.5)*vec2<f32>(aspect,1.);
let unit=min(1.,aspect);let radius=unit*(.17+params.spread*.0017);
let count=round(params.copies);let stepAngle=TAU/count;let spin=t*1.65;
let a=angle107(p);let cell=floor((a-spin)/stepAngle+.5);
let theta=cell*stepAngle+spin;let center=vec2<f32>(cos(theta),sin(theta))*radius;
let tile=min(unit*.30,2.*radius*sin(stepAngle*.5)*.74);let local=(p-center)/max(tile,.005);
let edge=max(abs(local.x),abs(local.y));let insideCard=1.-smoothstep(.46,.50,edge);
let frameMask=1.-smoothstep(.488,.515,edge);
let picture=sample(clamp(local+.5,vec2<f32>(0.),vec2<f32>(1.))).rgb;
let plate=c.rgb*.24+vec3<f32>(.023,.026,.035);
let result=mix(plate,mix(vec3<f32>(.7,.82,.98),picture,insideCard),frameMask);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

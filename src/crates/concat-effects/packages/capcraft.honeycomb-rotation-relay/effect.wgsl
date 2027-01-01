// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,density:f32,twist:f32}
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

let aspect=frame.size.x/max(frame.size.y,1.);let scale=vec2<f32>(aspect,1.)*round(params.density);
let q=(uv-.5)*scale+vec2<f32>(t*.31,t*.18);
let spacing=vec2<f32>(1.,1.7320508);let offset=spacing*.5;
let a=floor(q/spacing+.5)*spacing;
let b=floor((q-offset)/spacing+.5)*spacing+offset;
let center=select(a,b,dot(q-b,q-b)<dot(q-a,q-a));let local=q-center;
let signCell=select(-1.,1.,fract((center.x+center.y/spacing.y)*.5)<.5);
let angle=sin(t*1.85)*params.twist*.01745329*signCell;
let src=rot107(local,angle)/1.06+.5;
let hex=max(abs(local.x),dot(abs(local),vec2<f32>(.5,.8660254)));
let insideHex=1.-smoothstep(.455,.492,hex);let border=1.-smoothstep(.49,.51,hex);
let picture=sample(clamp(src,vec2<f32>(0.),vec2<f32>(1.))).rgb;
let result=mix(c.rgb*.25,mix(vec3<f32>(.35,.52,.62),picture,insideHex),border);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

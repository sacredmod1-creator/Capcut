// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,columns:f32,gap:f32}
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

let n=round(params.columns);let q=uv*vec2<f32>(n,n*.78);
let row=floor(q.y);let direction=select(-1.,1.,fract(row*.5)<.5);
let x=q.x+t*.78*direction+row*.5;let tile=vec2<f32>(fract(x),fract(q.y+t*.14));
let gutter=params.gap*.01;let edge=min(min(tile.x,1.-tile.x),min(tile.y,1.-tile.y));
let mask=smoothstep(gutter,gutter+.025,edge);let src=(tile-gutter)/(1.-2.*gutter);
let picture=sample(clamp(src,vec2<f32>(0.),vec2<f32>(1.))).rgb;
let shade=.82+.18*hash107(vec2<f32>(floor(x),row));
let result=mix(vec3<f32>(.035,.03,.062),picture*shade,mask);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

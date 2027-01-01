// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,balance:f32,blend:f32}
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

let p=rot107(uv-.5,t*.8)+.5+vec2<f32>((params.balance-.5*100.)*.006,0.);
let q=clamp(p,vec2<f32>(0.),vec2<f32>(1.));
let c0=vec3<f32>(.05,.50,.57);let c1=vec3<f32>(.64,.14,.37);
let c2=vec3<f32>(.15,.17,.50);let c3=vec3<f32>(.82,.49,.09);
let gradient=mix(mix(c0,c1,q.x),mix(c2,c3,q.x),q.y);
let l=dot(c.rgb,vec3<f32>(.2126,.7152,.0722));let strength=params.blend*.01;
let shade=mix(c.rgb,c.rgb*.68+gradient*(.58+.39*l),strength);
let result=shade;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

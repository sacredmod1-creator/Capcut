// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,width:f32,amplitude:f32}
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

let midpoint=.5+.14*sin(t*2.5);let half=params.width*.005;
let lo=midpoint-half;let hi=midpoint+half;
let factor=1.+sin(t*3.2+1.04)*params.amplitude*.0064;
let sourceHalf=clamp(half*factor,.025,min(midpoint,1.-midpoint)-.025);
let a=midpoint-sourceHalf;let b=midpoint+sourceHalf;var x=0.;
if(uv.x<lo){x=uv.x/max(lo,.005)*a;}
else if(uv.x<hi){x=a+(uv.x-lo)/max(hi-lo,.005)*(b-a);}
else{x=b+(uv.x-hi)/max(1.-hi,.005)*(1.-b);}
let result=sample(vec2<f32>(x,uv.y)).rgb;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

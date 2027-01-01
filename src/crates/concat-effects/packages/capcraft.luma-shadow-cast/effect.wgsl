// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,length:f32,cutoff:f32}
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

let direction=vec2<f32>(cos(t*.95+.45),sin(t*.95+.45))*params.length*.0017;
let threshold=params.cutoff*.01;
let own=smoothstep(threshold-.07,threshold+.07,dot(c.rgb,vec3<f32>(.2126,.7152,.0722)));
var shadow=0.;
for(var j:i32=1;j<=7;j=j+1){
    let f=f32(j)/7.;let other=sample(uv-direction*f);
    let over=smoothstep(threshold-.07,threshold+.07,dot(other.rgb,vec3<f32>(.2126,.7152,.0722)))*other.a;
    shadow=max(shadow,over*(1.-f*.42));
}
let shadowMask=shadow*(1.-own);
let result=c.rgb*(1.-shadowMask*.82)+vec3<f32>(.025,.07,.14)*shadowMask*.28+vec3<f32>(.04,.05,.08)*own;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

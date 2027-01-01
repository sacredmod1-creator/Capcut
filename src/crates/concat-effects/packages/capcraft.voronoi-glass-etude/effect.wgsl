// Original native spatial motion operator. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,cells:f32,jitter:f32}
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

let aspect=frame.size.x/max(frame.size.y,1.);let grid=vec2<f32>(aspect,1.)*round(params.cells);
let pos=uv*grid;let base=floor(pos);let drift=params.jitter*.0032;
var best=10000.;var second=10000.;var site=base+.5;var id=0.;
for(var y:i32=-1; y<=1; y=y+1){
    for(var x:i32=-1;x<=1;x=x+1){
        let cell=base+vec2<f32>(f32(x),f32(y));
        let h=hash107(cell);let phase=hash107(cell+vec2<f32>(119.,-38.))*TAU;
        let point=cell+.5+vec2<f32>(sin(t*1.6+phase),cos(t*1.34+phase*1.27))*drift;
        let diff=pos-point;let dist=dot(diff,diff);
        if(dist<best){second=best;best=dist;site=point;id=h;}
        else{second=min(second,dist);}
    }
}
let seam=1.-smoothstep(.008,.06,max(0.,second-best));
let color=sample(clamp(site/grid,vec2<f32>(0.),vec2<f32>(1.))).rgb;
let tint=.6+.4*cos(vec3<f32>(0.,2.09,4.18)+id*TAU+t);
let result=mix(color*(.87+.13*id),tint*.64+color*.18,seam*.82);

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

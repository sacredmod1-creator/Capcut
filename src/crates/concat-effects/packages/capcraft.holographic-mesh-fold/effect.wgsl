// Original native shader. SPDX-License-Identifier: AGPL-3.0-or-later.
struct Params {amount:f32,speed:f32,depth:f32}
fn hash106(v:vec2<f32>)->f32 {
    var h=bitcast<u32>(i32(v.x)) ^ (bitcast<u32>(i32(v.y)) * 0x9e3779b9u);
    h=(h^(h>>16u))*0x7feb352du;
    h=(h^(h>>15u))*0x846ca68bu;
    return f32((h^(h>>16u))>>8u)/16777216.0;
}
fn rot106(v:vec2<f32>,a:f32)->vec2<f32> { return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a)); }
fn angle106(v:vec2<f32>)->f32 { if(length(v)<0.000001) {return 0.;} return atan2(v.y,v.x); }
fn effect(uv:vec2<f32>)->vec4<f32> {
  let c=sample(uv); let k=params.amount*.01; if(k<=0.) { return c; }
  let t=frame.clip_time*params.speed*.01; let d=params.depth*.01;let p=uv-.5;

let row=uv*vec2<f32>(8.,11.);let q=row+vec2<f32>(sin(row.y*.8+t*3.5),cos(row.x*.9-t*2.5))*.35*d;
let cell=abs(fract(q)-.5);let border=smoothstep(.42,.49,max(cell.x,cell.y));
let u=uv+vec2<f32>(sin(q.y*1.1+t),cos(q.x*1.4-t))*.028*d;
let pic=sample(u).rgb*(.82+.18*cos(q.x*.5+q.y*.4+t));
let color=.48+.52*cos(vec3<f32>(0.,2.1,4.2)+q.x*.65+q.y*.3+t);
let result=pic+color*border*.48*d;

  return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);
}

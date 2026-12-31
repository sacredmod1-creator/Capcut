struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let asp=frame.size.x/max(frame.size.y,1.0);let n=5.0+(100.0-params.size)*0.12;
let grid=vec2<f32>(n*max(asp,0.25),n);let t=frame.clip_time*(0.08+params.speed*0.009);
let p=uv*grid+vec2<f32>(sin(t)*0.35,cos(t)*0.35);let i=floor(p);let q=fract(p);
let side=select(0.0,1.0,q.x+q.y>1.0);let rnd=hash(i,5.0+side);
let dir=vec2<f32>(cos(rnd*6.283+t),sin(rnd*6.283+t));
let d=min(min(q.x,1.0-q.x),min(min(q.y,1.0-q.y),abs(1.0-q.x-q.y)*0.707));
let edge=1.0-smoothstep(0.008,0.065,d);
let s=sample(clamp(uv+dir/grid*k*(params.depth*0.006),vec2<f32>(0.0),vec2<f32>(1.0)));
return vec4<f32>(mix(c.rgb,s.rgb,k*s.a)+edge*k*vec3<f32>(0.12,0.18,0.20)*smoothstep(0.0,0.01,c.a),c.a);
}

struct Params {amount:f32,speed:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let v=dot(p,n);let t=frame.clip_time*(0.5+params.speed*0.025);let shear=(v*v-0.025)*sin(t+v*5.0)*params.depth*0.006*k;
let s=sample(clamp(uv+vec2<f32>(-n.y,n.x)*shear,vec2<f32>(0.0),vec2<f32>(1.0)));return vec4<f32>(s.rgb,s.a);
}

struct Params {amount:f32,speed:f32,angle:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let t=frame.clip_time*(0.36+params.speed*0.025);let phase=sin(dot(uv-vec2<f32>(0.5),n)*19.0+t);let d=vec2<f32>(-n.y,n.x)*phase*params.depth*0.0013*k;let x=sample(uv+d);let y=sample(uv-d);return vec4<f32>(mix(c.rgb,vec3<f32>(mix(c.r,x.r,x.a),c.g,mix(c.b,y.b,y.a)),k),c.a);
}

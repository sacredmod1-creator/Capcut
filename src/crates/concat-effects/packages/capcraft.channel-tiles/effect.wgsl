struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=4.0+(100.0-params.size)*0.22;let tile=floor(uv*n);let t=frame.clip_time*(0.2+params.speed*0.023);let a=hash(tile,4.0)*6.28+t;let d=vec2<f32>(cos(a),sin(a))*params.depth*0.0011*k;
let r=sample(uv+d);let b=sample(uv-d);let rgb=vec3<f32>(mix(c.r,r.r,r.a),c.g,mix(c.b,b.b,b.a));
return vec4<f32>(rgb,c.a);
}

struct Params {amount:f32,depth:f32,angle:f32,center:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let at=vec2<f32>(0.5)+vec2<f32>(cos(a),sin(a))*params.center*0.0024;let p=uv-at;let asp=frame.size.x/max(frame.size.y,1.0);let q=p*vec2<f32>(max(1.0,asp),max(1.0,1.0/asp));let warp=1.0+dot(q,q)*params.depth*0.006*k;
return sample(clamp(at+p*warp,vec2<f32>(0.0),vec2<f32>(1.0)));
}

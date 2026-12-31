struct Params {amount:f32,size:f32,angle:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let p=uv*frame.size/(2.0+params.size*0.20);let wave=sin(dot(p,dir)*6.283+l*2.8);let ink=(1.0-smoothstep(-0.05,0.12,wave+1.4*l-0.68))*params.depth*0.01;let paper=vec3<f32>(0.88,0.85,0.77);return vec4<f32>(mix(c.rgb,paper*(0.57+l*0.38)*(1.0-ink*0.8),k*aa),c.a);
}

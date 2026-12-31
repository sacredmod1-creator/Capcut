struct Params {amount:f32,angle:f32,size:f32,offset:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let s=sample(uv+dir*params.offset*0.0006*k);let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let l2=dot(s.rgb,vec3<f32>(0.45,0.25,0.30));
let px=uv*frame.size/(3.0+params.size*0.12);let dot1=1.0-smoothstep(0.1,0.18,abs(fract(px.x+px.y)-0.5));let dot2=1.0-smoothstep(0.1,0.18,abs(fract(px.x-px.y)-0.5));
let plate=vec3<f32>(0.91,0.85,0.72)-vec3<f32>(0.68,0.29,0.05)*dot1*(1.0-l)-vec3<f32>(0.09,0.53,0.48)*dot2*(1.0-l2)*s.a;
return vec4<f32>(mix(c.rgb,plate,k*aa),c.a);
}

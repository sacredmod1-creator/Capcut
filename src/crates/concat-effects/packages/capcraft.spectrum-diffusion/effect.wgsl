struct Params {amount:f32,size:f32,angle:f32,gain:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));var sum=vec3<f32>(0.0);
for(var i:i32=1;i<=6;i++){let f=f32(i)/6.0;let s=sample(uv-dir*f*(0.013+params.size*0.0011));let l=max(0.0,dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722))-0.18);let col=vec3<f32>(0.5)+0.5*cos(vec3<f32>(f*6.28,f*6.28+2.09,f*6.28+4.19));sum+=col*l*s.a;}
return vec4<f32>(c.rgb+sum*k*aa*params.gain*0.003,c.a);
}

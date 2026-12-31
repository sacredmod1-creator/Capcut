struct Params {amount:f32,angle:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let p=uv*frame.size/(3.0+params.size*0.16);let line=sin(dot(p,dir)*6.283+sin(dot(p,vec2<f32>(-dir.y,dir.x))*0.8)*0.55);let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let ink=1.0-smoothstep(-0.15,0.15,line+2.0*l-1.0);let paper=vec3<f32>(0.92,0.86,0.74);let dark=vec3<f32>(0.045,0.034,0.025);return vec4<f32>(mix(c.rgb,mix(paper,dark,ink*params.depth*0.01),k*aa),c.a);
}

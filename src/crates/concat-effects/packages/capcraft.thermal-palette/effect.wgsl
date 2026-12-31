struct Params {amount:f32,threshold:f32,curve:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let v=clamp((l-0.5)*(0.65+params.curve*0.025)+params.threshold*0.01,0.0,1.0);let p=3.14159*(1.0-v)+params.hue*0.0174533;
let col=vec3<f32>(0.5)+0.5*cos(vec3<f32>(p-1.1,p+1.2,p+2.9));return vec4<f32>(mix(c.rgb,col,k*aa),c.a);
}

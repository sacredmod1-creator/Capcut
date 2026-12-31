struct Params {amount:f32,spacing:f32,contrast:f32,paper:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let px=uv*frame.size/params.spacing;
let a=1.0-smoothstep(0.06,0.20,abs(fract(px.x+px.y)-0.5));
let b=1.0-smoothstep(0.05,0.16,abs(fract(px.x-px.y)-0.5));
let ink=(a*(1.0-smoothstep(0.30,0.70,l))+b*(1.0-smoothstep(0.12,0.40,l)))*params.contrast*0.01;
let white=vec3<f32>(0.88,0.86,0.81)+vec3<f32>(0.09,0.028,-0.11)*(params.paper*0.01);
let tone=white*(0.42+0.58*l)-vec3<f32>(ink*0.52);
return vec4<f32>(mix(c.rgb,max(tone,vec3<f32>(0.0)),k),c.a);
}

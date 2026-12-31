struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(2.0+params.speed*0.18);let cells=floor(uv*frame.size/(1.0+params.size*0.055));let noise=hash(cells,floor(t))-0.5;let y=fract(t*0.07);let g=exp(-pow((uv.y-y)/0.25,2.0));let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));return vec4<f32>(c.rgb+noise*(0.3+0.7*g)*(1.0-l)*params.depth*0.007*k*aa,c.a);
}

struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.03);let at=vec2<f32>(0.5+0.21*cos(t),0.5+0.23*sin(t));let p=uv-at;let r=length(p);let rad=0.06+params.size*0.0030;let band=1.0-smoothstep(rad*0.75,rad,r);let z=sample(at+p/(1.0+params.depth*0.017*k*band));let edge=exp(-pow((r-rad)/0.008,2.0))*k*0.23;return vec4<f32>(mix(c.rgb,z.rgb,band*k*z.a)+edge*aa,c.a);
}

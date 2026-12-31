struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let e=vec2<f32>(.023,0);let b=(sample(uv+e).rgb+sample(uv-e).rgb+sample(uv+e.yx).rgb+sample(uv-e.yx).rgb)*.25;let x=max(c.rgb+(c.rgb-b)*.75,vec3<f32>(0.));let result=x/(.80+.20*x);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}

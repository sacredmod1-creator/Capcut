struct Params {amount:f32,size:f32,depth:f32,paper:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let r=0.001+params.size*0.00017;let x=sample(uv+vec2<f32>(r,0.0));let y=sample(uv-vec2<f32>(r,0.0));let z=sample(uv+vec2<f32>(0.0,r));let w=sample(uv-vec2<f32>(0.0,r));
let edge=length((x.rgb-y.rgb)*min(x.a,y.a))+length((z.rgb-w.rgb)*min(z.a,w.a));let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let v=clamp(0.36+l*0.58-edge*params.depth*0.009,0.0,1.0);let paper=vec3<f32>(0.96,0.94,0.90)+vec3<f32>(0.02,0.01,-0.09)*params.paper*0.01;return vec4<f32>(mix(c.rgb,paper*v,k*aa),c.a);
}

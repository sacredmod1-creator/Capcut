struct Params {amount:f32,speed:f32,size:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.35+params.speed*0.03);let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let d=dot(p,n)-sin(t)*0.18;let w=0.04+params.size*0.003;let mask=1.0-smoothstep(w*0.8,w,abs(d));let q=uv-n*d*2.0*mask*k;let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));let shine=exp(-pow((d-w*0.55)/(w*0.13),2.0))*mask;return vec4<f32>(mix(c.rgb,s.rgb,mask*k*s.a)+shine*0.26*k*aa,c.a);
}

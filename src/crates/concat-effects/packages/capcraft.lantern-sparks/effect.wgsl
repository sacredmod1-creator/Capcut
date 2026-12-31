struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=3.0+params.density*0.085;let t=frame.clip_time*(0.25+params.speed*0.025);let p=uv*n+vec2<f32>(sin(uv.y*4.0+t)*0.3,t);let id=floor(p);let r=vec2<f32>(hash(id,8.0),hash(id,23.0));let q=(fract(p)-vec2<f32>(0.2)-r*0.6)/(0.035+params.size*0.0014);let core=exp(-dot(q,q)*5.0);let tail=exp(-abs(q.x)*12.0-abs(q.y)*1.5)*step(0.0,q.y);let burst=(0.45+0.55*sin(t*3.0+r.x*9.0)*sin(t*3.0+r.x*9.0));return vec4<f32>(c.rgb+vec3<f32>(1.0,0.56,0.11)*(core+tail*0.45)*burst*k*aa,c.a);
}

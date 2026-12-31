struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.22+params.speed*0.018);let asp=frame.size.x/max(frame.size.y,1.0);let grid=vec2<f32>(max(asp,0.3),1.0)*(3.0+params.density*0.11);let p=uv*grid;let id=floor(p);let r=vec2<f32>(hash(id,8.0),hash(id,19.0));let at=vec2<f32>(0.25)+r*0.5+0.11*vec2<f32>(sin(t+r.x*6.28),cos(t+r.y*6.28));let q=(fract(p)-at)/(0.05+params.size*0.0017);let d=max(abs(q.y),abs(q.x)*0.866+abs(q.y)*0.5);let g=1.0-smoothstep(0.86,1.0,d);let s=sample((id+at)/grid);let l=dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722));return vec4<f32>(c.rgb+s.rgb*g*smoothstep(0.18,0.55,l)*s.a*k*0.58*aa,c.a);
}

struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.25+params.speed*0.025);let p=uv*8.0+vec2<f32>(-t,0.0);let y=p.y-4.0-sin(p.x*0.85+t)*1.9;let id=floor(vec2<f32>(p.x,y));let r=vec2<f32>(hash(id,7.0),hash(id,19.0));let q=(fract(vec2<f32>(p.x,y))-vec2<f32>(0.25)-r*0.5)/(0.055+params.size*0.002);let shape=1.0-smoothstep(0.68,0.95,length(vec2<f32>(abs(q.x)-0.26,q.y+0.1)));let band=exp(-abs(y)*0.70);let h=params.hue*0.0174533+r.x*1.1;let col=vec3<f32>(0.65)+0.35*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(mix(c.rgb,col,shape*band*k*0.8*aa),c.a);
}

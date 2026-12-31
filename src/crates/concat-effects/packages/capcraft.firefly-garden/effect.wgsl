struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let asp=frame.size.x/max(frame.size.y,1.0);let n=3.0+params.density*0.075;let p=uv*vec2<f32>(n*max(asp,0.3),n);let id=floor(p);var sum=0.0;let t=frame.clip_time*(0.4+params.speed*0.025);
for(var y:i32=-1;y<=1;y++){for(var x:i32=-1;x<=1;x++){let cell=id+vec2<f32>(f32(x),f32(y));let seed=hash(cell,15.0);let r=vec2<f32>(hash(cell,9.0),hash(cell,30.0));let at=cell+vec2<f32>(0.25)+0.5*r+0.14*vec2<f32>(sin(t+seed*9.0),cos(t*0.8+seed*6.28));let d=length(p-at)/(0.025+params.size*0.0019);let pulse=pow(0.5+0.5*sin(t*2.2+seed*6.28),3.0);sum+=exp(-d*d)*pulse;}}
return vec4<f32>(c.rgb+vec3<f32>(0.82,0.98,0.20)*sum*k*aa,c.a);
}

struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.5+params.speed*0.035);let p=uv;let f=5.0+params.size*0.12;let y=0.5+0.18*sin(p.x*f+t)+0.07*cos(p.x*f*2.6-t);let d=abs(p.y-y);let line=exp(-d*75.0);let grid=exp(-abs(fract(p.x*12.0)-0.5)*90.0)+exp(-abs(fract(p.y*9.0)-0.5)*90.0);
let a=params.hue*0.0174533;let col=vec3<f32>(0.5)+0.5*cos(vec3<f32>(a,a+2.094,a+4.189));return vec4<f32>(c.rgb*(1.0-k*0.34)+col*(line+grid*0.16)*k*aa,c.a);
}

struct Params {amount:f32,speed:f32,hue:f32,rays:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.25+params.speed*0.024);let p=uv-vec2<f32>(0.5);let a=atan2(p.y,p.x)+t;let r=length(p);let ray=0.3+0.7*pow(max(0.0,cos(a*params.rays)),5.0);let h=params.hue*0.0174533+a*2.0;let color=vec3<f32>(0.5)+0.5*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(c.rgb+color*ray*smoothstep(0.03,0.45,r)*k*0.37*aa,c.a);
}

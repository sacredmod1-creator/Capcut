struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.5+params.speed*0.025);let y=0.5+0.3*sin(t);let d=(uv.y-y)/(0.012+params.width*0.0009);let streak=exp(-abs(d)*1.4)*(0.35+0.65*exp(-pow((uv.x-0.48)/0.42,2.0)));let p=params.hue*0.0174533;let rgb=vec3<f32>(0.5)+0.5*cos(vec3<f32>(p,p+2.094,p+4.189));return vec4<f32>(c.rgb+rgb*streak*k*0.56*aa,c.a);
}

struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let t=frame.clip_time*(0.6+params.speed*0.04);
let x=uv.x;let wave=0.5+0.21*sin(x*6.283+t)+0.09*sin(x*14.0-t*0.7);
let width=0.015+params.width*0.0010;let d=uv.y-wave;
let a=exp(-pow(d/width,2.0))*0.35+exp(-pow((d-width*0.62)/0.012,2.0))*0.63;
let wave2=0.5+0.21*cos(x*6.283-t*0.8);let b=exp(-pow((uv.y-wave2)/max(width*0.45,0.008),2.0))*0.45;
let ph=params.hue*0.0174533+x*2.7+t*0.35;
let hue=vec3<f32>(0.55)+0.45*cos(vec3<f32>(ph,ph+2.0944,ph+4.1888));
let outColor=c.rgb*(1.0-a*k*0.18)+(hue*a+vec3<f32>(hue.b,hue.r,hue.g)*b)*k*smoothstep(0.0,0.01,c.a);
return vec4<f32>(outColor,c.a);
}

struct Params {amount:f32,speed:f32,depth:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.3+params.speed*0.025);let r=0.007+params.depth*0.00015;let x=sample(uv+vec2<f32>(r,0.0));let y=sample(uv-vec2<f32>(r,0.0));let edge=dot((x.rgb-y.rgb)*min(x.a,y.a),vec3<f32>(0.2126,0.7152,0.0722));let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let v=0.5+0.5*sin(l*12.0+uv.y*5.0+edge*6.0+t);let h=params.hue*0.0174533;let col=vec3<f32>(0.65)+0.25*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(mix(c.rgb,col*(0.25+v*0.9),k*aa),c.a);
}

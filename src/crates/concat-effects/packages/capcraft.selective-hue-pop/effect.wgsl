struct Params {amount:f32,hue:f32,width:f32,saturation:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let r=c.r;let g=c.g;let b=c.b;let a=atan2(1.73205*(g-b),2.0*r-g-b);let targetHue=params.hue*0.0174533;let diff=acos(clamp(cos(a-targetHue),-1.0,1.0));let chroma=max(max(r,g),b)-min(min(r,g),b);let hit=(1.0-smoothstep(0.12+params.width*0.003,0.35+params.width*0.015,diff))*smoothstep(0.02,0.12,chroma);let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let outColor=mix(vec3<f32>(l),vec3<f32>(l)+(c.rgb-l)*(1.0+params.saturation*0.006),hit);return vec4<f32>(mix(c.rgb,outColor,k*aa),c.a);
}

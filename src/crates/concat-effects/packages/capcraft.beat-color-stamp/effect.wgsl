struct Params {amount:f32,bpm:f32,hue:f32,levels:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let pulse=exp(-f*7.0)*k;let p=params.hue*0.0174533;let hue=vec3<f32>(0.55)+0.45*cos(vec3<f32>(p,p+2.094,p+4.189));let quant=floor(c.rgb*params.levels+0.5)/params.levels;let l=dot(quant,vec3<f32>(0.2126,0.7152,0.0722));return vec4<f32>(mix(c.rgb,quant*0.58+l*hue*0.8,pulse*aa),c.a);
}

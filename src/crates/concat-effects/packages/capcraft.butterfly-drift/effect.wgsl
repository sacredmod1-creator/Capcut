struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=2.0+params.density*0.052;let t=frame.clip_time*(0.25+params.speed*0.025);let q=uv*n+vec2<f32>(-t*0.50,sin(t)*0.25);let id=floor(q);var rgb=c.rgb;
for(var y:i32=-1;y<=1;y++){for(var x:i32=-1;x<=1;x++){let cell=id+vec2<f32>(f32(x),f32(y));let r=vec2<f32>(hash(cell,12.0),hash(cell,23.0));let p=q-cell-vec2<f32>(0.25)-r*0.5;let flap=0.35+0.65*abs(sin(t*6.0+r.x*6.283));let v=p/(0.08+params.size*0.0020);let z=vec2<f32>(abs(v.x)/flap,v.y);let upper=1.0-smoothstep(0.76,1.0,length((z-vec2<f32>(0.46,-0.36))/vec2<f32>(0.55,0.52)));let lower=1.0-smoothstep(0.74,1.0,length((z-vec2<f32>(0.37,0.28))/vec2<f32>(0.39,0.42)));let body=1.0-smoothstep(0.07,0.12,length(v/vec2<f32>(1.0,5.0)));let color=mix(vec3<f32>(0.70,0.24,0.90),vec3<f32>(0.17,0.80,0.98),r.y);rgb=mix(rgb,color,max(max(upper,lower),body)*k*0.78*aa);}}
return vec4<f32>(rgb,c.a);
}

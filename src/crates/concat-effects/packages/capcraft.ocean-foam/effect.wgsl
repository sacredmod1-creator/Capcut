struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.3+params.speed*0.021);let n=5.0+params.size*0.13;let p=uv*n+vec2<f32>(sin(t)*0.44,t*0.4);let cell=floor(p);var best=99.0;var second=99.0;
for(var y:i32=-1;y<=1;y++){for(var x:i32=-1;x<=1;x++){let id=cell+vec2<f32>(f32(x),f32(y));let r=vec2<f32>(hash(id,11.0),hash(id,22.0));let at=id+vec2<f32>(0.5)+0.34*cos(r*6.283+t);let d=length(p-at);if(d<best){second=best;best=d;}else{second=min(second,d);}}}
let foam=1.0-smoothstep(0.012,0.072,second-best);let s=sample(uv+vec2<f32>(sin(best*10.0+t),cos(best*7.0+t))*params.depth*0.0002*k);return vec4<f32>(mix(c.rgb,s.rgb,k*s.a)+vec3<f32>(0.64,0.79,0.87)*foam*k*0.5*aa,c.a);
}

struct Params {amount:f32,speed:f32,columns:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=params.columns;let t=frame.clip_time*(0.22+params.speed*0.02);let p=uv*vec2<f32>(n,n*0.75)+vec2<f32>(0.0,t);let q=fract(p);let gutter=0.015+params.width*0.001;let b=smoothstep(gutter,gutter+0.012,min(min(q.x,1.0-q.x),min(q.y,1.0-q.y)));let s=sample(clamp((q-vec2<f32>(gutter))/(1.0-2.0*gutter),vec2<f32>(0.0),vec2<f32>(1.0)));let shade=0.73+hash(floor(p),7.0)*0.27;return vec4<f32>(mix(c.rgb,mix(vec3<f32>(0.018,0.023,0.031),s.rgb*shade,b*s.a),k),c.a);
}

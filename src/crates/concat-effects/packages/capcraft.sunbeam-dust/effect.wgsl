struct Params {amount:f32,speed:f32,angle:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let d=dot(p,n);let beam=exp(-pow((d-0.1)/0.16,2.0));let t=frame.clip_time*(0.2+params.speed*0.022);let g=uv*(12.0+params.density*0.19)+vec2<f32>(t*0.3,t);let id=floor(g);let r=vec2<f32>(hash(id,7.0),hash(id,12.0));let q=fract(g)-vec2<f32>(0.22)-r*0.56;let star=exp(-dot(q,q)*180.0);return vec4<f32>(c.rgb+vec3<f32>(0.85,0.55,0.25)*beam*(0.19+star*0.72)*k*aa,c.a);
}

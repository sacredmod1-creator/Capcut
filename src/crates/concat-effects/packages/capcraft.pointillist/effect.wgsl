struct Params {amount:f32,size:f32,depth:f32,paper:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=12.0+(100.0-params.size)*0.70;let p=uv*n;let id=floor(p);let r=vec2<f32>(hash(id,9.0),hash(id,14.0));let q=fract(p)-vec2<f32>(0.2)-r*0.6;let s=sample((id+vec2<f32>(0.5))/n);let d=length(q);let rad=0.18+params.depth*0.0019;let dotShape=1.0-smoothstep(rad-0.06,rad,d);let paper=vec3<f32>(0.91,0.89,0.83)+vec3<f32>(0.05,0.01,-0.14)*params.paper*0.01;return vec4<f32>(mix(c.rgb,mix(paper,s.rgb,dotShape*s.a),k*aa),c.a);
}

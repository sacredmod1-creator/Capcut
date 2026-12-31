struct Params {amount:f32,size:f32,speed:f32,mask:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let cells=uv*frame.size/(1.0+params.size*0.055);let stripe=floor(fract(cells.x)*3.0);let mask=vec3<f32>(select(0.30,1.0,stripe==0.0),select(0.30,1.0,stripe==1.0),select(0.30,1.0,stripe==2.0));
let t=frame.clip_time*(0.3+params.speed*0.02);let scan=0.85+0.15*cos((uv.y-t)*27.0);
let strength=params.mask*0.01*k;return vec4<f32>(c.rgb*mix(vec3<f32>(1.0),mask*scan,strength),c.a);
}

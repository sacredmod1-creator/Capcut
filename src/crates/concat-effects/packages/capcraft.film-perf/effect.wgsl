struct Params {amount:f32,speed:f32,border:f32,warmth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let t=frame.clip_time*(0.4+params.speed*0.032);
let b=0.025+params.border*0.0012;
let edge=min(uv.x,1.0-uv.x);
let border=1.0-smoothstep(b-0.003,b+0.003,edge);
let holeX=1.0-smoothstep(b*0.28,b*0.40,abs(edge-b*0.51));
let holeY=1.0-smoothstep(0.24,0.31,abs(fract(uv.y*12.0-t)-0.5));
let trim=exp(-pow((edge-b*0.94)/0.004,2.0));
let warmth=params.warmth*0.01;
let gate=vec3<f32>(0.026,0.021,0.019)+vec3<f32>(0.12,0.048,0.012)*warmth;
let holes=vec3<f32>(0.54,0.43,0.29)*holeX*holeY;
let outColor=mix(c.rgb,gate+holes,border*k)+vec3<f32>(0.53,0.18,0.03)*trim*k*warmth;
return vec4<f32>(outColor,c.a);
}

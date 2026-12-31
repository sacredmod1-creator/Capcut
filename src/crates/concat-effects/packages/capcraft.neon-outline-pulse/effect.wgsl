struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let r=.003+.009*d;let e=vec2<f32>(r,0);let l=length(c.rgb-sample(uv+e).rgb)+length(c.rgb-sample(uv+e.yx).rgb);let g=length(sample(uv-e*2.).rgb-sample(uv+e*2.).rgb);let a=smoothstep(.02,.20,l);let b=smoothstep(.07,.49,g);let ting=.5+.5*sin(t*2.4);let result=c.rgb*.76+vec3<f32>(.1,.9,1.)*a*d*ting+vec3<f32>(1.,.13,.65)*b*d*(1.-ting);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}

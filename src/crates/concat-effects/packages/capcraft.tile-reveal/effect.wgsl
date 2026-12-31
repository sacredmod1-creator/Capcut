struct Params {amount:f32,speed:f32,tiles:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let n=params.tiles;let asp=frame.size.x/max(frame.size.y,1.0);let grid=vec2<f32>(n,n/max(asp,0.25));
let cell=floor(uv*grid);let local=fract(uv*grid)-vec2<f32>(0.5);
let delay=hash(cell,12.0)*0.6;
let wave=fract(frame.clip_time*(0.4+params.speed*0.022)+delay);
let pulse=sin(wave*3.14159265);let shrink=0.07+params.depth*0.0024;
let zoom=1.0-pulse*shrink*k;
let suv=(cell+vec2<f32>(0.5)+local/max(zoom,0.5))/grid;
let s=sample(clamp(suv,vec2<f32>(0.0),vec2<f32>(1.0)));
let wall=1.0-smoothstep(zoom*0.47,zoom*0.50,max(abs(local.x),abs(local.y)));
let shade=0.25+0.18*pulse;
return vec4<f32>(mix(c.rgb,mix(c.rgb*shade,s.rgb,wall*s.a),k),c.a);
}

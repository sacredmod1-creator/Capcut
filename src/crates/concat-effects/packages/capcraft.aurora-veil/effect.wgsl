struct Params {amount:f32,speed:f32,height:f32,tint:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let t=frame.clip_time*(0.10+params.speed*0.013);
    let height=params.height*0.01;
    let tint=params.tint*0.01;
    let valley=0.19+0.22*height+0.105*sin(uv.x*8.2+t*0.75)+0.04*sin(uv.x*21.0-t);
    let y=uv.y-valley;let width=0.028+0.06*height;
    let top=exp(-pow(y/width,2.0));
    let tail=exp(-pow((y+0.065)/(width*1.85),2.0))*0.35;
    let band=top+tail;
    let fold=0.60+0.40*sin(27.0*uv.x+3.1*sin(uv.x*7.0+t)-t);
    let shimmer=0.78+0.22*sin(uv.x*7.0+4.0*uv.y-t*1.2);
    let rgb=mix(vec3<f32>(0.12,0.82,0.64),vec3<f32>(0.60,0.26,1.0),clamp(tint+0.22*sin(uv.x*5.0+t*0.5),0.0,1.0));
    let glow=rgb*k*band*fold*shimmer*0.75;
    return vec4<f32>(c.rgb+glow*smoothstep(0.0,0.02,c.a),c.a);
}

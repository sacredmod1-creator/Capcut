struct Params {amount:f32,border:f32,speed:f32,warmth:f32}
fn box(p:vec2<f32>,b:vec2<f32>)->f32{
    let q=abs(p)-b;
    return length(max(q,vec2<f32>(0.0)))+min(max(q.x,q.y),0.0);
}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let p=abs(uv-vec2<f32>(0.5));
    let s=params.border*0.01;
    let horiz=max(0.001,s/aspect);
    let rail=smoothstep(0.5-horiz-0.002,0.5-horiz+0.002,p.x);
    let bars=smoothstep(0.5-s*0.28-0.003,0.5-s*0.28+0.002,p.y);
    let gate=max(rail,bars);
    let motion=frame.clip_time*(0.25+params.speed*0.055);
    let period=fract(uv.y*10.0+motion);
    let hole_center=0.5-horiz*0.47;
    let hd=box(vec2<f32>((p.x-hole_center)*aspect,period-0.5),vec2<f32>(s*0.26,0.26));
    let hole=(1.0-smoothstep(-0.012,0.020,hd))*rail;
    let warm=params.warmth*0.01;
    let rim=exp(-pow((p.x-(0.5-horiz-0.002))/0.0028,2.0));
    let frame_color=mix(vec3<f32>(0.011,0.016,0.021),vec3<f32>(0.040,0.020,0.010),warm);
    let strip=mix(frame_color,vec3<f32>(0.67,0.51,0.31),0.75*hole);
    let rgb=mix(c.rgb,strip,k*gate)+vec3<f32>(0.40,0.22,0.09)*rim*k*0.50;
    return vec4<f32>(rgb,c.a);
}

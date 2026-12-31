struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let xy=(uv-0.5)*vec2<f32>(aspect,1.0);
    let d=length(xy);
    let maxd=length(vec2<f32>(aspect,1.0))*0.5;
    let r=p*(maxd+0.14)-0.07;
    let ring=exp(-pow((d-r)/0.055,2.0));
    let q=uv+xy/max(d,0.001)*vec2<f32>(1.0/aspect,1.0)*ring*0.04*params.detail*0.01;
    let mask=1.0-smoothstep(r-0.04,r+0.04,d);
    return mix(from_at(q),to_at(q),mask);
    
}

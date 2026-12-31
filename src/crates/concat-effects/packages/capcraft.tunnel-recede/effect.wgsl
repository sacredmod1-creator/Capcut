struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let scale=max(1.0-p*(0.72+params.detail*0.0028),0.002);
    let q=(uv-0.5)/scale+0.5;
    let d=max(abs(q.x-0.5),abs(q.y-0.5));
    let vis=(1.0-smoothstep(0.48,0.5,d))*(1.0-smoothstep(0.78,1.0,p));
    let b=to_at(uv);
    let a=from_at(q);
    let dark=0.18*sin(3.14159265*p)*exp(-pow((d-0.52)/0.07,2.0));
    return mix(vec4<f32>(b.rgb*(1.0-dark),b.a),a,vis);
    
}

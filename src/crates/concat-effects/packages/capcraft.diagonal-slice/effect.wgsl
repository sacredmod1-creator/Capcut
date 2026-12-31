struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let d=(uv.x+uv.y)*0.5;
    let edge=p*1.12-0.06;
    let m=1.0-smoothstep(edge-0.03,edge+0.03,d);
    let c=mix(from_at(uv),to_at(uv),m);
    let shine=exp(-pow((d-edge)/0.018,2.0))*params.detail*0.005*sin(p*3.14159265);
    return vec4<f32>(c.rgb+vec3<f32>(shine)*c.a,c.a);
    
}

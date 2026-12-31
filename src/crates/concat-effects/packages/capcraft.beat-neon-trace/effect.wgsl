struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let d=(uv.x+uv.y)*0.5+0.06*sin(uv.x*20.0);
    let edge=p*1.24-0.12;
    let m=1.0-smoothstep(edge-0.025,edge+0.025,d);
    let c=mix(from_at(uv),to_at(uv),m);
    let light=exp(-pow(abs((d-edge)/0.025),2.0))*params.detail*0.012*sin(3.14159265*p);
    let tint=mix(vec3<f32>(0.1,0.9,1.0),vec3<f32>(1.0,0.12,0.55),uv.y);
    return vec4<f32>(c.rgb+tint*light*c.a,c.a);
    
}

// Blend only the tiny edge intervals for continuous entry and exit.
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    let p=clamp(progress,0.0,1.0);
    if(p<=0.0){return from_at(uv);}
    if(p>=1.0){return to_at(uv);}
    let result=stylized_cut(uv,p);
    let entry=mix(from_at(uv),result,smoothstep(0.0,0.07,p));
    return mix(entry,to_at(uv),smoothstep(0.93,1.0,p));
}

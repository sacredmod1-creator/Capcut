struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let b=sin(3.14159265*p);
    let a=(0.06+params.detail*0.004)*b;
    let q=uv-0.5;
    let qa=vec2<f32>(cos(a)*q.x-sin(a)*q.y,sin(a)*q.x+cos(a)*q.y)/(1.0+0.13*b)+0.5;
    let qb=vec2<f32>(cos(a)*q.x+sin(a)*q.y,-sin(a)*q.x+cos(a)*q.y)/(1.0+0.13*b)+0.5;
    let mask=smoothstep(0.35,0.65,p);
    let c=mix(from_at(qa),to_at(qb),mask);
    let impulse=exp(-pow(abs((p-0.5)/0.085),2.0))*0.10;
    return vec4<f32>(c.rgb+vec3<f32>(impulse)*c.a,c.a);
    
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

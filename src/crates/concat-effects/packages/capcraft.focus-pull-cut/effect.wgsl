struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let dir=uv-0.5;
    let w=sin(3.14159265*p)*params.detail*0.002;
    var aa=vec4<f32>(0.0);
    var bb=vec4<f32>(0.0);
    for(var i=0;
    i<5;
    i=i+1){let k=f32(i)*0.25;
    aa+=from_at(uv+dir*w*k);
    bb+=to_at(uv-dir*w*k);
    }return mix(aa/5.0,bb/5.0,p);
    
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

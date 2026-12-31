struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let rise=smoothstep(0.08,0.78,p);
    let bounce=sin(3.14159265*rise)*0.13*params.detail*0.01;
    let scale=max(0.02,rise+bounce);
    let offset=(vec2<f32>(0.35,-0.35)*(1.0-rise))*params.detail*0.01;
    let q=(uv-0.5-offset)/scale+0.5;
    let edge=max(abs(q.x-0.5),abs(q.y-0.5));
    let mask=1.0-smoothstep(0.48,0.50,edge);
    let a=from_at(uv);
    let b=to_at(q);
    let shadow=0.35*exp(-pow(abs((edge-0.53)/0.16),2.0))*sin(3.14159265*p);
    return mix(vec4<f32>(a.rgb*(1.0-shadow),a.a),b,mask);
    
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

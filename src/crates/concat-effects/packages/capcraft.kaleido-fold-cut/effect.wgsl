struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let bump=sin(3.14159265*p)*(params.detail*0.01);
    let q=uv-0.5;
    let angle=atan2(q.y,q.x);
    let radius=length(q);
    let sector=1.04719755;
    let mirror=abs((angle+3.14159265)-floor((angle+3.14159265)/sector)*sector-sector*0.5);
    let a=mirror+angle*0.2;
    let fold=vec2<f32>(cos(a),sin(a))*radius+0.5;
    let at=mix(uv,fold,bump);
    return mix(from_at(at),to_at(at),p);
    
}

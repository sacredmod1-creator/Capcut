struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let n=8.0+params.detail*0.32;
     let cell=floor(uv*n);
    var h=u32(cell.x)*0x9e3779b9u ^ u32(cell.y)*0x85ebca6bu;
    h=(h^(h>>16u))*0x7feb352du;
    h=(h^(h>>15u))*0x846ca68bu;
    h=h^(h>>16u);
    let score=f32(h>>8u)/16777216.0;
    let mask=smoothstep(score-0.08,score+0.08,p*1.16-0.08);
    let q=mix(uv,(cell+0.5)/n,sin(p*3.14159265)*0.85);
    return mix(from_at(q),to_at(q),mask);
    
}

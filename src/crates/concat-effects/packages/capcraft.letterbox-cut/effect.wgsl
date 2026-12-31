struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let b=sin(p*3.14159265);
    let bars=b*(0.22+params.detail*0.0028);
    let d=min(uv.y,1.0-uv.y);
    let vis=smoothstep(bars-0.012,bars+0.012,d);
    let q=vec2<f32>(uv.x,(uv.y-0.5)/(1.0+0.07*b)+0.5);
    let c=mix(from_at(q),to_at(q),smoothstep(0.38,0.62,p));
    return vec4<f32>(c.rgb*vis,c.a);
    
}

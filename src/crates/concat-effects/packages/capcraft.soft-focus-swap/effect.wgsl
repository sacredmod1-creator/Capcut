struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let d=sin(p*3.14159265)*params.detail*0.0006;
    let off=vec2<f32>(d,0.5*d);
    let a=(from_at(uv)*2.0+from_at(uv-off)+from_at(uv+off)+from_at(uv+off*2.0)+from_at(uv-off*2.0))/6.0;
    let b=(to_at(uv)*2.0+to_at(uv-off)+to_at(uv+off)+to_at(uv+off*2.0)+to_at(uv-off*2.0))/6.0;
    return mix(a,b,p);
    
}

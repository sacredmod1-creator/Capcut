struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let gap=0.018+params.detail*0.00055;
    let travel=p*(1.0+gap);
    let y=uv.y+travel;
    let q=vec2<f32>(uv.x,clamp(y-1.0-gap,0.0,1.0));
    let a=from_at(vec2<f32>(uv.x,clamp(y,0.0,1.0)));
    let b=to_at(q);
    let mask=smoothstep(1.0+gap-0.008,1.0+gap+0.008,y);
    let c=mix(a,b,mask);
    let border=smoothstep(0.0,0.008,abs(y-(1.0+gap*0.5))-gap*0.5);
    return vec4<f32>(c.rgb*border,c.a);
    
}

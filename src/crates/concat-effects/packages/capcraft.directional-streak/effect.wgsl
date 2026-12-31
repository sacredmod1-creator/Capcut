struct Params { amount: f32, angle: f32 }
fn effect(uv: vec2<f32>) -> vec4<f32> {
    let k = params.amount * 0.01;
    if (k <= 0.0) { return sample(uv); }
    let a = params.angle * 0.0174532925;
    let step_uv = vec2<f32>(cos(a), sin(a)) * (k * 22.0) / max(frame.size, vec2<f32>(1.0));
    var rgb = vec3<f32>(0.0);
    var alpha = 0.0;
    var weight_sum = 0.0;
    for (var n: i32 = -4; n <= 4; n += 1) {
        let f = f32(n);
        let weight = exp(-f*f/7.0);
        let s = sample(clamp(uv + step_uv * f / 4.0, vec2<f32>(0.0), vec2<f32>(1.0)));
        rgb += s.rgb * s.a * weight;
        alpha += s.a * weight;
        weight_sum += weight;
    }
    return vec4<f32>(rgb / max(alpha, 0.00001), alpha / max(weight_sum,0.00001));
}

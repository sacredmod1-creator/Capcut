struct Params { amount: f32, bpm: f32, phase: f32 }
fn effect(uv: vec2<f32>) -> vec4<f32> {
    let k = params.amount * 0.01;
    if (k <= 0.0) { return sample(uv); }
    let t = frame.clip_time * params.bpm / 60.0 + params.phase * 0.01;
    let cycle = fract(t);
    let kick = exp(-cycle * 11.0);
    let wobble = sin(cycle * 25.13274) * exp(-cycle * 8.5);
    let side = select(-1.0, 1.0, fract(floor(t) * 0.5) < 0.25);
    let reach = 0.025 * k;
    let zoom = 1.0 + k * (0.055 + kick * 0.23);
    let p = vec2<f32>(0.5) + (uv - vec2<f32>(0.5)) / zoom +
        vec2<f32>(wobble * reach * side, sin(cycle * 16.0) * reach * 0.45);
    return sample(clamp(p, vec2<f32>(0.0), vec2<f32>(1.0)));
}

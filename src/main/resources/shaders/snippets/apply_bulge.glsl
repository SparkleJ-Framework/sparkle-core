vec2 applyBulge(vec2 uv, float strength) {
    if (strength == 0.0) return uv;
    vec2 center = vec2(0.5, 0.5);
    vec2 dir = uv - center;
    float dist = length(dir);
    float factor = pow(dist, 1.0 + strength * 0.5);
    return center + dir * (factor / dist);
}
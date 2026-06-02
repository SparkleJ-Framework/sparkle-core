vec2 applyBulge(vec2 uv, float strength) {
    float normalized = max(0.0, (strength + 100.0) / 100.0);
    if (normalized == 0.0) return uv;

    const vec2 center = vec2(0.5, 0.5);

    vec2 dir = (uv - center) / center;
    float dirLength = length(dir);
    float r = pow(min(dirLength, 1.0), normalized) * max(1.0, dirLength);
    vec2 unit = dir / dirLength;

    return center + r * unit * center;
}
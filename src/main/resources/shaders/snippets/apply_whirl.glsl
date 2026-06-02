vec2 applyWhirl(vec2 uv, float strength) {
    float normalized = radians(-strength);
    if (normalized == 0.0) return uv;
    const vec2 center = vec2(0.5, 0.5);

    vec2 off = uv - center;
    float offLength = length(off);
    float factor = normalized * pow(max(1.0 - (offLength / 0.5), 0.0), 2.0);

    // Rotate UV by `factor` radians
    float fsin = sin(factor);
    float fcos = cos(factor);
    mat2 rotation = mat2(
            fcos, -fsin,
            fsin, fcos
    );

    return rotation * off + center;
}
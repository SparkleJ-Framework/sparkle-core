vec2 applyPixelation(vec2 uv, float strength, sampler2D tex) {
    float normalized = abs(strength) / 10.0;
    if (normalized <= 0.0) return uv;
    const vec2 center = vec2(0.5, 0.5);

    vec2 pixelTexelSize = vec2(textureSize(tex, 0)) / normalized;
    return (floor(uv * pixelTexelSize) + center) / pixelTexelSize;
}
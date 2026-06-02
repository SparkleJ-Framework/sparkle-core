vec2 applyMosaic(vec2 uv, float strength) {
    float normalized = round(abs(strength));
    if (normalized < 5.0) return uv;

    // Map strength to grid size: 5-14 → 2, 15-24 → 3, etc.
    float level = (normalized + 10.0) / 10.0;
    return fract(uv * level);
}
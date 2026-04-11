vec2 applyMosaic(vec2 uv, float strength) {
    float absStrength = abs(strength);
    if (absStrength < 5.0) return uv;

    // Map strength to grid size: 5-14 → 2, 15-24 → 3, etc.
    int level = int((absStrength - 5.0) / 10.0) + 2; // Start at 2×2
    int scale = clamp(level, 2, 32); // Safety cap

    // Compute which cell we're in
    vec2 cellCoord = floor(uv * scale);

    // Sample from center of that cell in low-res space
    vec2 samplePoint = (cellCoord + 0.5) / scale;

    return samplePoint;
}
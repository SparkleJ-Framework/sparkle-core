vec2 applyWhirl(vec2 uv, float strength) {
    if (strength == 0.0) return uv;
    vec2 center = vec2(0.5, 0.5);
    vec2 dir = uv - center;
    float dist = length(dir);
    float maxDist = length(vec2(0.5));
    float angle = strength * (dist / maxDist) * 3.14159265;
    mat2 rot = mat2(cos(angle), -sin(angle), sin(angle), cos(angle));
    return center + rot * dir;
}
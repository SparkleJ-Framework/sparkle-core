vec2 applyPixelation(vec2 uv, float strength) {
    if (strength <= 0.0) return uv;
    ivec2 size = textureSize(u_Texture, 0);
    vec2 invRes = 1.0 / vec2(size);
    vec2 cell = floor(uv / invRes / (strength + 1.0));
    return cell * invRes * (strength + 1.0) + invRes * 0.5;
}
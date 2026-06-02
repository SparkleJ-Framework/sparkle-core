vec4 applyOpacity(vec4 color, float opacity) {
    return vec4(color.rgb, color.a * opacity);
}
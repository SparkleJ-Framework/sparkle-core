vec4 applyOpacity(vec4 color, float opacity) {
    color.a *= opacity;
    return color;
}
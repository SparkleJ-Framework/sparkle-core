vec4 applyBrightness(vec4 color, float factor) {
    return vec4(color.rgb + vec3(factor), color.a);
}
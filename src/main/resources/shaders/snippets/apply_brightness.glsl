vec4 applyBrightness(vec4 color, float factor) {
    return vec4(mix(vec3(0.5), color.rgb, 1.0 + factor), color.a);
}
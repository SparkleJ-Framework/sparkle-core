// Requires rgb2hsv and hsv2rgb
vec4 applyHueShift(vec4 color, float deg) {
    if (deg == 0.0) return color;
    vec3 hsv = rgb2hsv(color.rgb);
    hsv.x = fract(hsv.x + deg / 360.0);
    return vec4(hsv2rgb(hsv), color.a);
}
#version 330 core

in vec4 v_Color;
out vec4 FragColor;

uniform float u_HueShift;
uniform float u_Brightness;
uniform float u_Opacity;

{{rgb2hsv}}
{{hsv2rgb}}
{{apply_hue_shift}}
{{apply_brightness}}
{{apply_opacity}}

void main() {
    vec4 color = v_Color;

    color = applyOpacity(color, u_Opacity);
    color = applyHueShift(color, u_HueShift);
    color = applyBrightness(color, u_Brightness);

    FragColor = color;
}
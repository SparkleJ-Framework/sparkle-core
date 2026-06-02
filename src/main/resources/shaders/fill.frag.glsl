#version 330 core

out vec4 fragColor;

uniform float u_HueShift;
uniform float u_Brightness;
uniform float u_Opacity;
uniform vec4 u_Color;

// {{rgb2hsv}}
// {{hsv2rgb}}
// {{apply_hue_shift}}
// {{apply_brightness}}
// {{apply_opacity}}

void main() {
    vec4 color = u_Color;

    color = applyOpacity(color, u_Opacity);
    color = applyHueShift(color, u_HueShift);
    color = applyBrightness(color, u_Brightness);

    fragColor = color;
    fragColor = u_Color;
}
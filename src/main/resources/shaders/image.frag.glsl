#version 330 core

in vec2 v_TexCoord;
out vec4 fragColor;

uniform sampler2D u_Texture;
uniform float u_Alpha;
uniform float u_HueShift;
uniform float u_Brightness;
uniform float u_Opacity;

// {{rgb2hsv}}
// {{hsv2rgb}}
// {{apply_hue_shift}}
// {{apply_brightness}}
// {{apply_opacity}}

void main() {
    vec2 uv = v_TexCoord;
    vec4 color = texture(u_Texture, uv);

    // Apply color effects
    color = applyHueShift(color, u_HueShift);
    color = applyBrightness(color, u_Brightness);
    color = applyOpacity(color, u_Opacity);

    // Final alpha
    color.a *= u_Alpha;

    fragColor = color;
}
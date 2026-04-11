#version 330 core

in vec2 v_TexCoord;
out vec4 FragColor;

uniform sampler2D u_Texture;
uniform float u_Alpha;
uniform float u_HueShift;
uniform float u_Bulge;      // Radial distortion strength
uniform float u_Whirl;      // Rotation angle based on distance from center
uniform float u_Pixelation;
uniform float u_Mosaic;
uniform float u_Brightness;
uniform float u_Opacity;

{{rgb2hsv}}
{{hsv2rgb}}
{{apply_hue_shift}}
{{apply_bulge}}
{{apply_whirl}}
{{apply_pixelation}}
{{apply_mosaic}}
{{apply_brightness}}
{{apply_opacity}}

void main() {
    vec2 uv = v_TexCoord;

    // Apply geometric distortions in order
    uv = applyBulge(uv, u_Bulge);
    uv = applyWhirl(uv, u_Whirl);
    // skew done in vertex shader
    uv = applyMosaic(uv, u_Mosaic);
    if (u_Pixelation > 0.0) {
        uv = applyPixelation(uv, u_Pixelation);
    }

    vec4 color = texture(u_Texture, uv);

    // Apply color effects
    color = applyHueShift(color, u_HueShift);
    color = applyBrightness(color, u_Brightness);
    color = applyOpacity(color, u_Opacity);

    // Final alpha
    color.a *= u_Alpha;

    FragColor = color;
}
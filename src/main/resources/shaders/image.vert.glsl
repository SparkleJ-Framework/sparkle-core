#version 330 core

layout (location = 0) in vec3 a_Position;
layout (location = 1) in vec2 a_TexCoord;

out vec2 v_TexCoord;

uniform mat4 u_Proj;
uniform mat4 u_Model;
uniform sampler2D u_Texture;
uniform float u_Mosaic;
uniform float u_Pixelation;
uniform float u_Bulge;      // Radial distortion strength
uniform float u_Whirl;      // Rotation angle based on distance from center
uniform float u_SkewX;
uniform float u_SkewY;

// {{apply_bulge}}
// {{apply_whirl}}
// {{apply_mosaic}}
// {{apply_pixelation}}

void main() {
    vec4 pos = u_Proj * u_Model * vec4(a_Position, 1.0);
    // Apply skew
    pos.x += pos.y * u_SkewX * 0.01; // Shear X based on Y
    pos.y += pos.x * u_SkewY * 0.01; // Shear Y based on X

    gl_Position = pos;

    vec2 uv = a_TexCoord;

    uv = applyMosaic(uv, u_Mosaic);
    uv = applyPixelation(uv, u_Pixelation, u_Texture);
    uv = applyWhirl(uv, u_Whirl);
    uv = applyBulge(uv, u_Bulge);

    v_TexCoord = uv;
}
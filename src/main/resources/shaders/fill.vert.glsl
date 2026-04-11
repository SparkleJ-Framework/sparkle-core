#version 330 core

layout (location = 0) in vec2 a_Position;

uniform mat4 u_ModelViewProj;
uniform vec4 u_Color;

out vec4 v_Color;

void main() {
    v_Color = u_Color;
    gl_Position = u_ModelViewProj * vec4(a_Position, 0.0, 1.0);
}
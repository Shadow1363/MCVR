#version 330 core
uniform sampler2D colortex0;
in vec2 uv;
out vec4 fragColor;
void main() {
    fragColor = vec4(texture(colortex0, uv).rgb, 1.0);
}

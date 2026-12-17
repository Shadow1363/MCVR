#version 330 core
uniform sampler2D colortex0;
in vec2 uv;
out vec4 fragColor;
void main() {
    vec3 rgb = clamp(texture(colortex0, uv).rgb, 0.0, 1.0);
    float y = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
    // Lift dark midtones, warm highlights and keep the black and white endpoints.
    vec3 tint = mix(vec3(-0.035, 0.005, 0.070), vec3(0.095, 0.025, -0.065), y);
    vec3 graded = rgb + rgb * (1.0 - rgb) * (tint + 0.24 * (1.0 - y));
    fragColor = vec4(clamp(graded + 0.10 * (rgb - y), 0.0, 1.0), 1.0);
}

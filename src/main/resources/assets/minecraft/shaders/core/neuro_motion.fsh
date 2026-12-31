#version 150

uniform sampler2D Sampler0;
uniform float Alpha;

in vec2 uv;
out vec4 fragColor;

void main() {
    vec3 c = texture(Sampler0, uv).rgb;
    fragColor = vec4(c, Alpha);
}

#version 120

uniform sampler2D DiffuseSampler;
uniform sampler2D PrevSampler;
uniform float Blend;

varying vec2 texCoord;

void main() {
    vec3 cur = texture2D(DiffuseSampler, texCoord).rgb;
    vec3 prev = texture2D(PrevSampler, texCoord).rgb;
    gl_FragColor = vec4(mix(cur, prev, Blend), 1.0);
}

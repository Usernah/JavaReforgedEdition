#version 150

uniform sampler2D Sampler0; // El sampler principal para UI se llama Sampler0
uniform float Strength;
uniform float Exponent;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec2 center = vec2(0.5, 0.5);
    vec2 delta = texCoord - center;
    float dist = length(delta);

    float distFactor = pow(dist, Exponent);
    float factor = 1.0 + Strength * distFactor;

    if (factor < 0.01) factor = 0.01;

    vec2 distortedUV = center + delta * factor;
    distortedUV = clamp(distortedUV, 0.001, 0.999);

    // Muestrear la textura con UVs distorsionadas y modular con el color del vértice
    fragColor = texture(Sampler0, distortedUV) * vertexColor;
}
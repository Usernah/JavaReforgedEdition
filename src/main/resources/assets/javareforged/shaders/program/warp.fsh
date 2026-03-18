#version 150

uniform sampler2D DiffuseSampler;
uniform vec4 ColorModulator;
uniform float Strength;
uniform float Exponent; // Nuevo control de agresividad en bordes

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 center = vec2(0.5, 0.5);
    vec2 uv = texCoord;

    vec2 delta = uv - center;
    // Distancia normalizada (0.0 en centro, ~0.7 en esquinas)
    float dist = length(delta);

    // Aplicar exponente para controlar la curva de distorsión
    // Si Exponent es alto, el efecto se concentra más en los bordes
    float distFactor = pow(dist, Exponent);

    // Fórmula de distorsión
    float factor = 1.0 + Strength * distFactor;

    if (factor < 0.01) factor = 0.01;

    vec2 distortedUV = center + delta * factor;

    // Clamp para evitar repeticiones feas
    distortedUV = clamp(distortedUV, 0.001, 0.999);

    fragColor = texture(DiffuseSampler, distortedUV) * ColorModulator;
}
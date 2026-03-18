#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform vec2 BlurDir; // Ahora lo recibimos aquí
uniform float Radius;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 blurred = vec4(0.0);

    // Calcular el tamaño de un píxel en UV
    vec2 onePixel = vec2(1.0) / OutSize;

    // Calcular el paso de muestreo basado en la dirección
    vec2 step = onePixel * BlurDir;

    if (Radius < 1.0) {
        fragColor = texture(DiffuseSampler, texCoord);
        return;
    }

    float totalWeight = 0.0;

    // Muestreo simétrico
    for (float r = -Radius; r <= Radius; r += 1.0) {
        blurred += texture(DiffuseSampler, texCoord + step * r);
        totalWeight += 1.0;
    }

    fragColor = blurred / totalWeight;
}
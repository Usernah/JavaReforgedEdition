#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float ChromStrength;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    // ChromStrength se interpreta como offset UV directo (0.0 a 1.0)
    // Ejemplo: 0.005 desplaza el canal rojo un 0.5% del ancho de la pantalla
    vec2 offset = vec2(ChromStrength, 0.0);

    float r = texture(DiffuseSampler, texCoord - offset).r;
    float g = texture(DiffuseSampler, texCoord).g;
    float b = texture(DiffuseSampler, texCoord + offset).b;
    float a = texture(DiffuseSampler, texCoord).a;

    fragColor = vec4(r, g, b, a);
}
#version 150

uniform sampler2D DiffuseSampler; // Imagen original
uniform sampler2D BloomSampler;   // Textura con el brillo desenfocado
uniform float Intensity;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 originalColor = texture(DiffuseSampler, texCoord);
    vec4 bloomGlow = texture(BloomSampler, texCoord);

    // Suma aditiva: Se añade el "glow" a la imagen original.
    // La intensidad controla qué tan fuerte es el brillo.
    fragColor = originalColor + (bloomGlow * Intensity);
}
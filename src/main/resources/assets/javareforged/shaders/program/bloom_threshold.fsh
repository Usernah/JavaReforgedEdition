#version 150

uniform sampler2D DiffuseSampler;
uniform float Threshold;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 color = texture(DiffuseSampler, texCoord);

    // Calcular la luminancia (brillo percibido)
    // Estos valores son estándar para convertir RGB a escala de grises/brillo
    float brightness = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));

    // Si el brillo es mayor al umbral, conservamos el color.
    // Si no, devolvemos negro transparente.
    if (brightness > Threshold) {
        fragColor = color;
    } else {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
    }
}
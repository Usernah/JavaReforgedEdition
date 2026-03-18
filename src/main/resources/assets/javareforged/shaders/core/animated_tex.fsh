#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float Progress;
uniform vec2 FrameOffset;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    // Muestreamos el frame actual
    vec4 color1 = texture(Sampler0, texCoord0);
    // Muestreamos el siguiente frame aplicando el offset
    // texCoord0 ya viene interpolado por el rasterizador si usas blit normal.
    // Esto funciona SOLO si dibujas manualmente los 4 vértices
    vec4 color2 = texture(Sampler0, texCoord0 + FrameOffset);

    // Mezcla lineal perfecta
    vec4 mixedColor = mix(color1, color2, Progress);

    // Aplicamos color del vértice y modulador global (RenderSystem.setShaderColor)
    fragColor = mixedColor * vertexColor * ColorModulator;

    // Si tus texturas tienen transparencia base, aquí es donde evitas la suma:
    // La mezcla ya está hecha antes de llegar al buffer, así que no se sumará con el fondo!
}

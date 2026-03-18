#version 150

in vec4 Position;

uniform mat4 ProjMat;
uniform vec2 OutSize;

out vec2 texCoord;

void main() {
    // Proyección estándar que usa la matriz de proyección de Minecraft
    vec4 outPos = ProjMat * vec4(Position.xy, 0.0, 1.0);
    gl_Position = vec4(outPos.xy, 0.0, 1.0);

    // Coordenadas de textura correctas basadas en el tamaño de salida
    texCoord = Position.xy / OutSize;
}
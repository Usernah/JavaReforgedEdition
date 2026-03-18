#version 150

in vec3 Position;
in vec2 UV;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 texCoord;
out vec4 vertexColor;

void main() {
    // Transformación estándar para UI de Minecraft
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    // Pasar UV y Color al fragment shader
    texCoord = UV;
    vertexColor = Color;
}
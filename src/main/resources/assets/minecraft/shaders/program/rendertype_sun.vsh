#version 150

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime; // Useful for animations!

out vec2 texCoord0;

void main() {
    // The scale factor. 1.0 is normal, 10.0 is your goal.
    float sunScale = 10.0; 

    // Apply the scale to the local vertex positions
    // We only scale X and Y because it's a flat quad facing the player
    vec3 scaledPos = Position * sunScale;

    gl_Position = ProjMat * ModelViewMat * vec4(scaledPos, 1.0);
    texCoord0 = UV0;
}
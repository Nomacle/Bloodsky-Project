#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * ColorModulator;
    if (color.a < 0.1) discard; // Don't render transparent bits
    
    // Horror effect: Tint the sun blood-red as it gets bigger
    // fragColor = color * vec4(1.0, 0.2, 0.2, 1.0); 
    
    fragColor = color;
}
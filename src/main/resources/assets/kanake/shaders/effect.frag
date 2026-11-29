#version 120

uniform sampler2D tex0;
varying vec2 texCoords;
varying vec4 color;

void main() {
    // Extract the magic layer as a bloom source. The magic layer is rendered
    // into its own framebuffer, so no scene comparison is needed anymore.
    gl_FragColor = color * vec4(texture2D(tex0, texCoords).rgb, 1.0);
}


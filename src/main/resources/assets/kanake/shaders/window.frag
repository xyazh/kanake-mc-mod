#version 120

uniform sampler2D tex0;
uniform float intensity;
varying vec2 texCoords;
varying vec4 color;

void main() {
    // Output the bloom layer only. The caller adds it to the current scene
    // with additive blending. Never re-output the scene here: OptiFine's
    // composite stage would add that full-screen copy again every frame,
    // accumulating brightness until the whole screen turns white.
    // Alpha is 0 on purpose: if the blend state ever degrades to normal
    // alpha blending, this layer must not darken/cover the screen.
    gl_FragColor = color * vec4(texture2D(tex0, texCoords).rgb * intensity, 0.0);
}

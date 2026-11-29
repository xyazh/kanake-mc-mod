#version 120

uniform sampler2D tex0;   // particle-only buffer: transparent black + opaque particles
uniform sampler2D tex1;   // current scene buffer
uniform bool useScreen;   // whether the scene buffer is readable (not reliable with OptiFine shaders)
varying vec2 texCoords;
varying vec4 color;

const float epsilon = 0.0001;

void main() {
    vec4 particle = texture2D(tex0, texCoords);
    vec4 light = particle;

    if (useScreen) {
        vec4 scene = texture2D(tex1, texCoords);
        // Only pixels whose scene color matches the particle buffer are fully
        // covered by an opaque particle. Other pixels come from the world
        // surface (or the particle is occluded), so they must not bloom.
        if (abs(scene.r - particle.r) >= epsilon ||
            abs(scene.g - particle.g) >= epsilon ||
            abs(scene.b - particle.b) >= epsilon) {
            light = vec4(0.0, 0.0, 0.0, 1.0);
        }
    }

    gl_FragColor = color * vec4(light.rgb, 1.0);
}


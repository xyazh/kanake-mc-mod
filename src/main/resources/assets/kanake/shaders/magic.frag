#version 120

uniform sampler2D tex0;
varying vec2 texCoords;
varying vec4 color;

void main() {
    // Raw magic layer: keep both color and alpha so the layer can be composited
    // over the final scene with normal alpha blending. This shader never goes
    // through OptiFine's gbuffers/composite pipeline.
    gl_FragColor = color * texture2D(tex0, texCoords);
}

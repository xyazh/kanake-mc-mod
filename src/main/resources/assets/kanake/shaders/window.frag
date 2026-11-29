#version 120

uniform sampler2D tex0;
uniform sampler2D depthTex;
uniform sampler2D handDepthTex;
uniform sampler2D handMaskTex;
uniform sampler2D sceneTex;
uniform int useHandDepth;
uniform int useHandMask;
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
    float magicDepth = texture2D(depthTex, texCoords).r;
    float visible = 1.0;
    if (useHandDepth != 0) {
        float handDepth = texture2D(handDepthTex, texCoords).r;
        visible = step(magicDepth, handDepth + 0.00001);
    }
    if (useHandMask != 0) {
        vec3 before = texture2D(handMaskTex, texCoords).rgb;
        vec3 after = texture2D(sceneTex, texCoords).rgb;
        float diff = max(max(abs(before.r - after.r), abs(before.g - after.g)),
                         abs(before.b - after.b));
        visible *= 1.0 - step(0.002, diff);
    }
    gl_FragColor = color * vec4(texture2D(tex0, texCoords).rgb * intensity * visible, 0.0);
    // Use the magic depth for the depth test so the first-person hand/item
    // also occludes the bloom layer when a depth attachment is available.
    gl_FragDepth = magicDepth;
}

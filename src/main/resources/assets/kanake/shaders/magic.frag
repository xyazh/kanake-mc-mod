#version 120

uniform sampler2D tex0;
uniform sampler2D depthTex;
uniform sampler2D handDepthTex;
uniform sampler2D handMaskTex;
uniform sampler2D sceneTex;
uniform int useHandDepth;
uniform int useHandMask;
uniform float brightness;
varying vec2 texCoords;
varying vec4 color;

void main() {
    // Raw magic layer: keep both color and alpha so the layer can be composited
    // over the final scene with normal alpha blending. This shader never goes
    // through OptiFine's gbuffers/composite pipeline.
    // brightness compensates for the missing bloom when bloom is disabled.
    vec4 c = texture2D(tex0, texCoords);
    float magicDepth = texture2D(depthTex, texCoords).r;
    float visible = 1.0;
    if (useHandDepth != 0) {
        // OptiFine depthtex2 = hand depth. Hide the magic where the hand/item
        // is in front of it.
        float handDepth = texture2D(handDepthTex, texCoords).r;
        visible = step(magicDepth, handDepth + 0.00001);
    }
    if (useHandMask != 0) {
        // Compare the current scene (world + hand) with the pre-hand copy.
        // Pixels changed by the hand/item rendering act as the hand mask.
        vec3 before = texture2D(handMaskTex, texCoords).rgb;
        vec3 after = texture2D(sceneTex, texCoords).rgb;
        float diff = max(max(abs(before.r - after.r), abs(before.g - after.g)),
                         abs(before.b - after.b));
        visible *= 1.0 - step(0.002, diff);
    }
    gl_FragColor = color * vec4(c.rgb * brightness, c.a) * visible;
    // Also write the magic depth so a valid main-framebuffer depth attachment
    // (non-OptiFine) can occlude it through the normal depth test.
    gl_FragDepth = magicDepth;
}

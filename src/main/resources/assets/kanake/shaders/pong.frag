#version 120

uniform sampler2D tex0;
uniform vec2 wh;
uniform float radius;
varying vec2 texCoords;
varying vec4 color;

void main() {
    // Clamp all sampling coordinates to the inner half-texel range. Without
    // this, the blur kernel can read outside the texture at the screen edge;
    // combined with an unexpected wrap mode this returns 0 and the edge
    // bloom disappears. CLAMP_TO_EDGE + half-texel clamp keeps the edge
    // pixels' energy instead.
    vec2 halfTexel = vec2(0.5) / wh;
    vec2 uvMin = halfTexel;
    vec2 uvMax = vec2(1.0) - halfTexel;
    vec2 offset = vec2(3.0 * radius);
    vec2 pixTex = texCoords * wh;
    vec2 lu = clamp((pixTex + vec2(offset.x, offset.y))/wh, uvMin, uvMax);
    vec2 ru = clamp((pixTex + vec2(offset.x, -offset.y))/wh, uvMin, uvMax);
    vec2 ld = clamp((pixTex + vec2(-offset.x, offset.y))/wh, uvMin, uvMax);
    vec2 rd = clamp((pixTex + vec2(-offset.x, -offset.y))/wh, uvMin, uvMax);
    vec2 ccUv = clamp(texCoords, uvMin, uvMax);
    vec4 c1 = texture2D(tex0,lu);
    vec4 c2 = texture2D(tex0,ru);
    vec4 c3 = texture2D(tex0,ld);
    vec4 c4 = texture2D(tex0,rd);
    vec4 cc = texture2D(tex0,ccUv);
    vec4 color1 = (cc + c1 + c2 + c3 + c4) * 0.2;
    gl_FragColor = color * color1;
}

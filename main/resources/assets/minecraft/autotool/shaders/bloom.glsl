#version 120

uniform sampler2D image;
uniform sampler2D image2;
uniform vec2 texel_size;
uniform vec2 direction;
uniform int count;
uniform float center;
uniform float weights[64];
uniform float offsets[64];
uniform float brightness;

void main(void) {
    vec2 uv = gl_TexCoord[0].st;

    if (direction.x == 0.0 && texture2D(image2, uv).a > 0.0) discard;

    vec2 stepv = texel_size * direction;

    vec4 c = texture2D(image, uv);
    vec4 sum = vec4(c.rgb * c.a, c.a) * center;

    for (int i = 0; i < count; i++) {
        vec2 o = stepv * offsets[i];
        vec4 l = texture2D(image, uv - o);
        vec4 r = texture2D(image, uv + o);
        sum += (vec4(l.rgb * l.a, l.a) + vec4(r.rgb * r.a, r.a)) * weights[i];
    }

    if (sum.a <= 0.0) discard;

    gl_FragColor = vec4(sum.rgb / sum.a, sum.a * brightness);
}
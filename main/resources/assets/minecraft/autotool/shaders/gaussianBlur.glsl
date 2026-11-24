#version 120

uniform sampler2D u_diffuse_sampler;
uniform sampler2D u_other_sampler;
uniform vec2 u_texel_size;
uniform vec2 u_direction;
uniform int u_composite;
uniform int u_count;
uniform float u_center;
uniform float u_weights[64];
uniform float u_offsets[64];

void main() {
    vec2 uv = gl_TexCoord[0].st;
    float alpha = 1.0;

    if (u_composite == 1) {
        alpha = texture2D(u_other_sampler, uv).a;
        if (alpha == 0.0) discard;
    }

    vec2 stepv = u_texel_size * u_direction;
    vec3 color = texture2D(u_diffuse_sampler, uv).rgb * u_center;

    for (int i = 0; i < u_count; i++) {
        vec2 o = stepv * u_offsets[i];
        color += (texture2D(u_diffuse_sampler, uv - o).rgb
        + texture2D(u_diffuse_sampler, uv + o).rgb) * u_weights[i];
    }

    gl_FragColor = vec4(color, alpha);
}
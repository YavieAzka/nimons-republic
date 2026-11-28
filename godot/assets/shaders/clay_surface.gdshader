shader_type spatial;
render_mode blend_mix, depth_draw_opaque, cull_back, diffuse_burley, specular_schlick_ggx;

// Studio Monochrome Clay — Warm Architectural Plaster / Matte Porcelain
uniform vec3 base_clay_color : source_color = vec3(0.949, 0.937, 0.918); // #F2EFEA
uniform float roughness_base : hint_range(0.0, 1.0) = 0.86;
uniform float specular_amount : hint_range(0.0, 1.0) = 0.22;
uniform float sss_strength : hint_range(0.0, 1.0) = 0.14;
uniform float micro_grain_strength : hint_range(0.0, 0.08) = 0.014;
uniform float micro_grain_scale : hint_range(5.0, 120.0) = 38.0;

// Per-instance selective pigment & highlight (zero material duplication!)
instance uniform vec3 accent_color : source_color = vec3(0.949, 0.937, 0.918);
instance uniform float accent_mix : hint_range(0.0, 1.0) = 0.0;
instance uniform float pulse_emission : hint_range(0.0, 1.0) = 0.0;

varying vec3 world_pos;

float hash31(vec3 p) {
	p = fract(p * 0.1031);
	p += dot(p, p.yzx + 33.33);
	return fract((p.x + p.y) * p.z);
}

float value_noise(vec3 x) {
	vec3 i = floor(x);
	vec3 f = fract(x);
	f = f * f * (3.0 - 2.0 * f);
	float n000 = hash31(i + vec3(0.0, 0.0, 0.0));
	float n100 = hash31(i + vec3(1.0, 0.0, 0.0));
	float n010 = hash31(i + vec3(0.0, 1.0, 0.0));
	float n110 = hash31(i + vec3(1.0, 1.0, 0.0));
	float n001 = hash31(i + vec3(0.0, 0.0, 1.0));
	float n101 = hash31(i + vec3(1.0, 0.0, 1.0));
	float n011 = hash31(i + vec3(0.0, 1.0, 1.0));
	float n111 = hash31(i + vec3(1.0, 1.0, 1.0));
	float nx00 = mix(n000, n100, f.x);
	float nx10 = mix(n010, n110, f.x);
	float nx01 = mix(n001, n101, f.x);
	float nx11 = mix(n011, n111, f.x);
	float nxy0 = mix(nx00, nx10, f.y);
	float nxy1 = mix(nx01, nx11, f.y);
	return mix(nxy0, nxy1, f.z);
}

void vertex() {
	world_pos = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	float grain = (value_noise(world_pos * micro_grain_scale) - 0.5) * 2.0;
	vec3 clay = base_clay_color + vec3(grain * micro_grain_strength);
	vec3 final_albedo = mix(clay, accent_color, clamp(accent_mix, 0.0, 1.0));

	ALBEDO = final_albedo;
	METALLIC = 0.0;
	ROUGHNESS = clamp(mix(roughness_base, 0.58, accent_mix * 0.55) + grain * 0.03, 0.35, 0.98);
	SPECULAR = specular_amount;
	SSS_STRENGTH = sss_strength;
	EMISSION = accent_color * clamp(pulse_emission, 0.0, 1.0) * 0.32;
}

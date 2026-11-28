shader_type spatial;
render_mode blend_mix, depth_draw_opaque, cull_back, diffuse_burley, specular_schlick_ggx;

// Sculpted Monochrome Clay Water Plane — gentle plaster-carved ripples around the island
uniform vec3 ocean_clay_color : source_color = vec3(0.922, 0.910, 0.888); // Slightly cooler/darker ivory than land
uniform float roughness_base : hint_range(0.0, 1.0) = 0.78;
uniform float ripple_height : hint_range(0.0, 0.08) = 0.018;
uniform float ripple_speed : hint_range(0.0, 2.0) = 0.35;
uniform float ripple_freq : hint_range(0.5, 8.0) = 2.4;

varying float wave_crest;

void vertex() {
	float dist = length(VERTEX.xz);
	float radial_wave = sin(dist * ripple_freq - TIME * ripple_speed);
	float cross_wave = cos(VERTEX.x * 1.1 + VERTEX.z * 0.9 + TIME * ripple_speed * 0.7);
	float h = (radial_wave * 0.6 + cross_wave * 0.4) * ripple_height;
	// Subtle sculpted terrace attenuation far from island
	float fade = smoothstep(22.0, 4.5, dist);
	VERTEX.y += h * fade;
	wave_crest = (radial_wave * 0.5 + 0.5) * fade;
}

void fragment() {
	vec3 col = ocean_clay_color + vec3(wave_crest * 0.018);
	ALBEDO = col;
	METALLIC = 0.0;
	ROUGHNESS = roughness_base - wave_crest * 0.06;
	SPECULAR = 0.28;
}

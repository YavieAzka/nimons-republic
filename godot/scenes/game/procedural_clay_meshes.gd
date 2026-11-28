class_name ProceduralClayMeshes
extends RefCounted
## Builds sculpted architectural white-clay miniatures for all 6 terrains, Watchtower,
## Laboratory, Transport Pipe, Harbor, Purple Nimon, and Number Tokens.
## Automatically uses drop-in Blender .glb models from res://assets/models/ if present!

const CLAY_MAT_PATH := "res://assets/materials/studio_clay_material.tres"
const MODEL_DIR := "res://assets/models/"

static var _cached_clay_mat: ShaderMaterial = null
static var _cached_hex_mesh: ArrayMesh = null


static func get_clay_material() -> ShaderMaterial:
	if _cached_clay_mat == null:
		_cached_clay_mat = ResourceLoader.load(CLAY_MAT_PATH) as ShaderMaterial
	return _cached_clay_mat


static func apply_clay_material_recursive(node: Node, mat: Material = null) -> Array[MeshInstance3D]:
	var target_mat: Material = mat if mat != null else get_clay_material()
	var meshes: Array[MeshInstance3D] = []
	if node is MeshInstance3D:
		var mi := node as MeshInstance3D
		mi.material_override = target_mat
		mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		meshes.append(mi)
	for child in node.get_children():
		meshes.append_array(apply_clay_material_recursive(child, target_mat))
	return meshes


static func set_meshes_pigment(meshes: Array[MeshInstance3D], color: Color, mix_amount: float, pulse: float = 0.0) -> void:
	for mi in meshes:
		if is_instance_valid(mi):
			mi.set_instance_shader_parameter("accent_color", color)
			mi.set_instance_shader_parameter("accent_mix", mix_amount)
			mi.set_instance_shader_parameter("pulse_emission", pulse)


static func _try_load_glb(file_name: String) -> Node3D:
	var full_path := MODEL_DIR + file_name
	if ResourceLoader.exists(full_path):
		var packed := ResourceLoader.load(full_path) as PackedScene
		if packed != null:
			var inst := packed.instantiate()
			if inst is Node3D:
				apply_clay_material_recursive(inst)
				return inst
	return null


# ==============================================================================
# HEX TILE MINIATURES (Radius 0.985m beveled slab + sculpted terrain silhouette)
# ==============================================================================

static func create_hex_tile_visual(tile: HexTileData) -> Node3D:
	var glb_name := "hex_%s.glb" % BananaEnums.terrain_name(tile.terrain).to_lower()
	var glb := _try_load_glb(glb_name)
	if glb != null:
		return glb

	var root := Node3D.new()
	root.name = "HexVisual_%d" % tile.id

	# 1. Beveled hex plinth slab
	var slab := MeshInstance3D.new()
	slab.name = "HexSlab"
	slab.mesh = _get_beveled_hex_mesh()
	root.add_child(slab)

	# Deterministic per-tile seed so procedural foliage/rocks never jitter across reloads
	var rng := RandomNumberGenerator.new()
	rng.seed = tile.id * 9187 + int(tile.terrain) * 313 + 42

	# 2. Distinct architectural white-clay terrain details (center kept clear for token medallion!)
	match tile.terrain:
		BananaEnums.TerrainType.FOREST:
			_populate_forest(root, rng)
		BananaEnums.TerrainType.HILL:
			_populate_hill(root, rng)
		BananaEnums.TerrainType.FIELD:
			_populate_field(root, rng)
		BananaEnums.TerrainType.MOUNTAIN:
			_populate_mountain(root, rng)
		BananaEnums.TerrainType.BANANAGARDEN:
			_populate_banana_garden(root, rng)
		BananaEnums.TerrainType.DESERT:
			_populate_desert(root, rng)

	apply_clay_material_recursive(root)
	return root


static func _get_beveled_hex_mesh() -> ArrayMesh:
	if _cached_hex_mesh != null:
		return _cached_hex_mesh

	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)

	var outer_r: float = 0.985 # Leaves a subtle 0.03m SSAO crevice between adjacent hexes
	var inner_r: float = 0.935
	var y_top: float = 0.0
	var y_bevel: float = -0.04
	var y_bottom: float = -0.28

	var top_in: Array[Vector3] = []
	var top_out: Array[Vector3] = []
	var bot_out: Array[Vector3] = []

	for i in range(6):
		var a := deg_to_rad(-30.0 + 60.0 * float(i))
		var ca := cos(a)
		var sa := sin(a)
		top_in.append(Vector3(inner_r * ca, y_top, inner_r * sa))
		top_out.append(Vector3(outer_r * ca, y_bevel, outer_r * sa))
		bot_out.append(Vector3(outer_r * ca, y_bottom, outer_r * sa))

	var center_top := Vector3(0.0, y_top, 0.0)
	var center_bot := Vector3(0.0, y_bottom, 0.0)

	for i in range(6):
		var j := (i + 1) % 6
		# Top flat face (CCW when viewed from +Y -> normal +Y)
		st.add_vertex(center_top)
		st.add_vertex(top_in[i])
		st.add_vertex(top_in[j])

		# Top bevel ring
		st.add_vertex(top_in[i])
		st.add_vertex(top_out[i])
		st.add_vertex(top_out[j])

		st.add_vertex(top_in[i])
		st.add_vertex(top_out[j])
		st.add_vertex(top_in[j])

		# Side wall
		st.add_vertex(top_out[i])
		st.add_vertex(bot_out[i])
		st.add_vertex(bot_out[j])

		st.add_vertex(top_out[i])
		st.add_vertex(bot_out[j])
		st.add_vertex(top_out[j])

		# Bottom cap
		st.add_vertex(center_bot)
		st.add_vertex(bot_out[j])
		st.add_vertex(bot_out[i])

	st.generate_normals()
	_cached_hex_mesh = st.commit()
	return _cached_hex_mesh


static func _add_primitive(parent: Node3D, mesh: Mesh, pos: Vector3, rot_deg: Vector3 = Vector3.ZERO, scl: Vector3 = Vector3.ONE) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	mi.mesh = mesh
	mi.position = pos
	mi.rotation_degrees = rot_deg
	mi.scale = scl
	parent.add_child(mi)
	return mi


static func _populate_forest(root: Node3D, rng: RandomNumberGenerator) -> void:
	# Clustered puffy clay foliage trees (echoing the reference image's sculpted leaf clusters!)
	var trunk_mesh := CylinderMesh.new()
	trunk_mesh.top_radius = 0.025
	trunk_mesh.bottom_radius = 0.042
	trunk_mesh.height = 0.22
	trunk_mesh.radial_segments = 8

	var puff_mesh := SphereMesh.new()
	puff_mesh.radius = 0.095
	puff_mesh.height = 0.17
	puff_mesh.radial_segments = 10
	puff_mesh.rings = 6

	var pebble_mesh := SphereMesh.new()
	pebble_mesh.radius = 0.032
	pebble_mesh.height = 0.042
	pebble_mesh.radial_segments = 6
	pebble_mesh.rings = 4

	var ring_angles := [0.0, 55.0, 115.0, 180.0, 238.0, 302.0]
	for ang_deg in ring_angles:
		var ang := deg_to_rad(ang_deg + rng.randf_range(-10.0, 10.0))
		var dist := rng.randf_range(0.42, 0.64)
		var base := Vector3(cos(ang) * dist, 0.0, sin(ang) * dist)
		var h_scale := rng.randf_range(0.85, 1.25)

		_add_primitive(root, trunk_mesh, base + Vector3(0.0, 0.10 * h_scale, 0.0), Vector3(rng.randf_range(-5, 5), 0, rng.randf_range(-5, 5)), Vector3(1, h_scale, 1))

		# 5-sphere puffy botanical cluster
		var crown := base + Vector3(0.0, 0.23 * h_scale, 0.0)
		_add_primitive(root, puff_mesh, crown + Vector3(0.0, 0.05, 0.0), Vector3.ZERO, Vector3(1.1, 1.0, 1.1) * h_scale)
		for k in range(4):
			var pa := deg_to_rad(k * 90.0 + rng.randf_range(-18, 18))
			var off := Vector3(cos(pa) * 0.075, rng.randf_range(-0.02, 0.03), sin(pa) * 0.075)
			_add_primitive(root, puff_mesh, crown + off, Vector3.ZERO, Vector3(0.82, 0.78, 0.82) * h_scale)

	# Ground pebbles around perimeter
	for _p in range(10):
		var a := rng.randf_range(0.0, TAU)
		var d := rng.randf_range(0.32, 0.74)
		_add_primitive(root, pebble_mesh, Vector3(cos(a) * d, 0.01, sin(a) * d), Vector3(0, rng.randf_range(0, 180), 0), Vector3(1.2, 0.65, 0.9))


static func _populate_hill(root: Node3D, rng: RandomNumberGenerator) -> void:
	# Stepped terraced clay hillocks + miniature stacked brick piles
	var mound_mesh := CylinderMesh.new()
	mound_mesh.top_radius = 0.22
	mound_mesh.bottom_radius = 0.30
	mound_mesh.height = 0.12
	mound_mesh.radial_segments = 12

	var cap_mesh := SphereMesh.new()
	cap_mesh.radius = 0.22
	cap_mesh.height = 0.18
	cap_mesh.radial_segments = 12
	cap_mesh.rings = 6

	var brick_mesh := BoxMesh.new()
	brick_mesh.size = Vector3(0.09, 0.042, 0.048)

	var hills := [
		{"pos": Vector3(-0.36, 0.0, -0.26), "s": 1.15},
		{"pos": Vector3(0.38, 0.0, -0.22), "s": 0.95},
		{"pos": Vector3(0.02, 0.0, 0.44), "s": 1.05},
	]
	for h in hills:
		var p: Vector3 = h["pos"]
		var s: float = h["s"]
		_add_primitive(root, mound_mesh, p + Vector3(0.0, 0.05 * s, 0.0), Vector3.ZERO, Vector3(s, s, s))
		_add_primitive(root, mound_mesh, p + Vector3(0.0, 0.13 * s, 0.0), Vector3.ZERO, Vector3(s * 0.72, s * 0.85, s * 0.72))
		_add_primitive(root, cap_mesh, p + Vector3(0.0, 0.19 * s, 0.0), Vector3.ZERO, Vector3(s * 0.7, s * 0.65, s * 0.7))

	# Neat stacked brick batches along edges
	for b_idx in range(3):
		var a := deg_to_rad(30.0 + b_idx * 120.0)
		var base := Vector3(cos(a) * 0.56, 0.021, sin(a) * 0.56)
		var yaw := rng.randf_range(0.0, 180.0)
		_add_primitive(root, brick_mesh, base, Vector3(0, yaw, 0))
		_add_primitive(root, brick_mesh, base + Vector3(0.02, 0.043, 0.01), Vector3(0, yaw + 15.0, 0))


static func _populate_field(root: Node3D, rng: RandomNumberGenerator) -> void:
	# Sculpted parallel plowed ridges + round hay bales + mini clay windmill silhouette
	var ridge_mesh := CapsuleMesh.new()
	ridge_mesh.radius = 0.028
	ridge_mesh.height = 0.52

	for row in range(-3, 4):
		if absi(row) <= 1:
			continue # Keep center clear for number token
		var z_off := float(row) * 0.15
		_add_primitive(root, ridge_mesh, Vector3(0.0, 0.015, z_off), Vector3(0.0, 0.0, 90.0), Vector3(1.0, 1.15 - absf(row) * 0.14, 1.0))

	# Hay bales
	var bale_mesh := CylinderMesh.new()
	bale_mesh.top_radius = 0.068
	bale_mesh.bottom_radius = 0.068
	bale_mesh.height = 0.10
	bale_mesh.radial_segments = 10
	for pos in [Vector3(-0.50, 0.068, 0.04), Vector3(-0.36, 0.068, 0.14), Vector3(0.48, 0.068, -0.06)]:
		_add_primitive(root, bale_mesh, pos, Vector3(90.0, rng.randf_range(0, 180), 0.0))

	# Miniature windmill on one edge
	var mill_body := CylinderMesh.new()
	mill_body.top_radius = 0.045
	mill_body.bottom_radius = 0.08
	mill_body.height = 0.28
	mill_body.radial_segments = 8
	var mill_pos := Vector3(0.48, 0.0, 0.24)
	_add_primitive(root, mill_body, mill_pos + Vector3(0.0, 0.14, 0.0))
	var blade := BoxMesh.new()
	blade.size = Vector3(0.24, 0.032, 0.012)
	_add_primitive(root, blade, mill_pos + Vector3(0.0, 0.23, 0.06), Vector3(0, 0, 28))
	_add_primitive(root, blade, mill_pos + Vector3(0.0, 0.23, 0.06), Vector3(0, 0, 118))


static func _populate_mountain(root: Node3D, rng: RandomNumberGenerator) -> void:
	# Faceted sculptural peaks (kept <= 0.64m so camera sightlines stay clean)
	var peak_mesh := CylinderMesh.new()
	peak_mesh.top_radius = 0.035
	peak_mesh.bottom_radius = 0.26
	peak_mesh.height = 0.56
	peak_mesh.radial_segments = 6

	var peaks := [
		{"pos": Vector3(-0.36, 0.0, -0.26), "h": 1.12, "r": 1.10},
		{"pos": Vector3(0.38, 0.0, -0.18), "h": 0.92, "r": 0.96},
		{"pos": Vector3(0.04, 0.0, 0.45), "h": 1.02, "r": 1.04},
		{"pos": Vector3(-0.46, 0.0, 0.28), "h": 0.65, "r": 0.78},
		{"pos": Vector3(0.42, 0.0, 0.30), "h": 0.60, "r": 0.72},
	]
	for pk in peaks:
		var p: Vector3 = pk["pos"]
		var h: float = pk["h"]
		var r: float = pk["r"]
		_add_primitive(root, peak_mesh, p + Vector3(0.0, 0.27 * h, 0.0), Vector3(0.0, rng.randf_range(0, 60), 0.0), Vector3(r, h, r))


static func _populate_banana_garden(root: Node3D, rng: RandomNumberGenerator) -> void:
	# Distinct sculpted banana/palm trees with curved trunks and radial arched fronds!
	var seg_mesh := CylinderMesh.new()
	seg_mesh.top_radius = 0.024
	seg_mesh.bottom_radius = 0.032
	seg_mesh.height = 0.14
	seg_mesh.radial_segments = 8

	var frond_mesh := BoxMesh.new()
	frond_mesh.size = Vector3(0.055, 0.016, 0.22)

	var bunch_mesh := CapsuleMesh.new()
	bunch_mesh.radius = 0.022
	bunch_mesh.height = 0.075

	var tree_angles := [25.0, 145.0, 265.0]
	for ang_deg in tree_angles:
		var ang := deg_to_rad(ang_deg + rng.randf_range(-12, 12))
		var base := Vector3(cos(ang) * 0.48, 0.0, sin(ang) * 0.48)
		var lean_dir := Vector3(cos(ang), 0.0, sin(ang))

		# 3-segment gracefully leaning trunk
		_add_primitive(root, seg_mesh, base + Vector3(0.0, 0.06, 0.0), Vector3(lean_dir.z * 8.0, 0.0, -lean_dir.x * 8.0))
		_add_primitive(root, seg_mesh, base + lean_dir * 0.03 + Vector3(0.0, 0.18, 0.0), Vector3(lean_dir.z * 16.0, 0.0, -lean_dir.x * 16.0))
		var top := base + lean_dir * 0.07 + Vector3(0.0, 0.30, 0.0)
		_add_primitive(root, seg_mesh, top - Vector3(0.0, 0.03, 0.0), Vector3(lean_dir.z * 22.0, 0.0, -lean_dir.x * 22.0), Vector3(0.85, 0.8, 0.85))

		# 5 arched banana fronds
		for f_i in range(5):
			var fa := deg_to_rad(f_i * 72.0 + rng.randf_range(-10, 10))
			var f_off := Vector3(sin(fa) * 0.11, 0.01, cos(fa) * 0.11)
			_add_primitive(root, frond_mesh, top + f_off, Vector3(24.0, rad_to_deg(fa), 0.0))

		# Hanging sculpted banana bunch beneath crown
		_add_primitive(root, bunch_mesh, top + Vector3(0.0, -0.055, 0.035), Vector3(15, 0, 10))
		_add_primitive(root, bunch_mesh, top + Vector3(-0.025, -0.055, -0.02), Vector3(-12, 0, -15))


static func _populate_desert(root: Node3D, rng: RandomNumberGenerator) -> void:
	# Smooth sculpted sand dunes + small beach stones
	var dune_mesh := SphereMesh.new()
	dune_mesh.radius = 0.42
	dune_mesh.height = 0.20
	dune_mesh.radial_segments = 14
	dune_mesh.rings = 6

	_add_primitive(root, dune_mesh, Vector3(-0.24, -0.03, -0.22), Vector3(0, 25, 0), Vector3(1.15, 0.65, 0.85))
	_add_primitive(root, dune_mesh, Vector3(0.28, -0.035, 0.24), Vector3(0, -35, 0), Vector3(1.05, 0.6, 0.8))

	var stone_mesh := SphereMesh.new()
	stone_mesh.radius = 0.055
	stone_mesh.height = 0.075
	stone_mesh.radial_segments = 8
	stone_mesh.rings = 5
	for _i in range(4):
		var a := rng.randf_range(0, TAU)
		var d := rng.randf_range(0.45, 0.68)
		_add_primitive(root, stone_mesh, Vector3(cos(a) * d, 0.018, sin(a) * d), Vector3(0, rng.randf_range(0, 180), 0), Vector3(1.2, 0.7, 0.9))


# ==============================================================================
# BUILDINGS, ROADS, HARBORS, NUMBER TOKENS, & PURPLE NIMON
# ==============================================================================

static func create_watchtower_visual() -> Node3D:
	var glb := _try_load_glb("watchtower.glb")
	if glb != null:
		return glb

	var root := Node3D.new()
	root.name = "WatchtowerVisual"

	# Stepped architectural plinth
	var base := CylinderMesh.new()
	base.top_radius = 0.145
	base.bottom_radius = 0.165
	base.height = 0.055
	base.radial_segments = 8
	_add_primitive(root, base, Vector3(0, 0.027, 0))

	# Tower shaft
	var body := CylinderMesh.new()
	body.top_radius = 0.095
	body.bottom_radius = 0.12
	body.height = 0.22
	body.radial_segments = 8
	_add_primitive(root, body, Vector3(0, 0.155, 0))

	# Balcony collar
	var collar := CylinderMesh.new()
	collar.top_radius = 0.135
	collar.bottom_radius = 0.12
	collar.height = 0.045
	collar.radial_segments = 8
	_add_primitive(root, collar, Vector3(0, 0.275, 0))

	# Pyramidal roof + finial orb
	var roof := CylinderMesh.new()
	roof.top_radius = 0.012
	roof.bottom_radius = 0.155
	roof.height = 0.13
	roof.radial_segments = 8
	_add_primitive(root, roof, Vector3(0, 0.36, 0))

	var finial := SphereMesh.new()
	finial.radius = 0.028
	finial.height = 0.056
	_add_primitive(root, finial, Vector3(0, 0.435, 0))

	apply_clay_material_recursive(root)
	return root


static func create_laboratory_visual() -> Node3D:
	var glb := _try_load_glb("laboratory.glb")
	if glb != null:
		return glb

	var root := Node3D.new()
	root.name = "LaboratoryVisual"

	# Wide stepped podium
	var base := BoxMesh.new()
	base.size = Vector3(0.34, 0.065, 0.28)
	_add_primitive(root, base, Vector3(0, 0.032, 0))

	# Main research hall
	var hall := BoxMesh.new()
	hall.size = Vector3(0.28, 0.19, 0.21)
	_add_primitive(root, hall, Vector3(-0.02, 0.15, 0))

	# Observatory dome drum + spherical clay dome
	var drum := CylinderMesh.new()
	drum.top_radius = 0.125
	drum.bottom_radius = 0.135
	drum.height = 0.12
	drum.radial_segments = 14
	_add_primitive(root, drum, Vector3(0.04, 0.28, 0))

	var dome := SphereMesh.new()
	dome.radius = 0.128
	dome.height = 0.22
	dome.radial_segments = 14
	dome.rings = 8
	_add_primitive(root, dome, Vector3(0.04, 0.34, 0))

	# Tall research spire (makes Lab unmistakably taller than Watchtower even in pure white!)
	var spire := CylinderMesh.new()
	spire.top_radius = 0.012
	spire.bottom_radius = 0.026
	spire.height = 0.22
	spire.radial_segments = 8
	_add_primitive(root, spire, Vector3(-0.09, 0.35, 0))

	var orb := SphereMesh.new()
	orb.radius = 0.032
	orb.height = 0.064
	_add_primitive(root, orb, Vector3(-0.09, 0.47, 0))

	apply_clay_material_recursive(root)
	return root


static func create_road_visual() -> Node3D:
	var glb := _try_load_glb("transport_pipe.glb")
	if glb != null:
		return glb

	var root := Node3D.new()
	root.name = "RoadVisual"

	# Main transport pipe oriented along +Z (rotated to connect endpoints in Board3D)
	var pipe := CylinderMesh.new()
	pipe.top_radius = 0.048
	pipe.bottom_radius = 0.048
	pipe.height = 0.68
	pipe.radial_segments = 10
	_add_primitive(root, pipe, Vector3(0, 0.052, 0), Vector3(90.0, 0.0, 0.0))

	# Two flanged end rings for crisp clay silhouette
	var flange := CylinderMesh.new()
	flange.top_radius = 0.066
	flange.bottom_radius = 0.066
	flange.height = 0.042
	flange.radial_segments = 10
	_add_primitive(root, flange, Vector3(0, 0.052, -0.26), Vector3(90.0, 0.0, 0.0))
	_add_primitive(root, flange, Vector3(0, 0.052, 0.26), Vector3(90.0, 0.0, 0.0))

	apply_clay_material_recursive(root)
	return root


static func create_purple_nimon_visual() -> Node3D:
	var glb := _try_load_glb("purple_nimon.glb")
	if glb != null:
		return glb

	var root := Node3D.new()
	root.name = "PurpleNimonVisual"

	# Sculpted Nimon clay figurine (pure white at rest; blooms Studio Plum during robber move/lens!)
	var ped := CylinderMesh.new()
	ped.top_radius = 0.16
	ped.bottom_radius = 0.18
	ped.height = 0.045
	ped.radial_segments = 14
	_add_primitive(root, ped, Vector3(0, 0.022, 0))

	var body := CapsuleMesh.new()
	body.radius = 0.115
	body.height = 0.36
	body.radial_segments = 14
	body.rings = 6
	_add_primitive(root, body, Vector3(0, 0.23, 0))

	# Goggle strap + single big goggle ring
	var strap := CylinderMesh.new()
	strap.top_radius = 0.122
	strap.bottom_radius = 0.122
	strap.height = 0.038
	strap.radial_segments = 14
	_add_primitive(root, strap, Vector3(0, 0.31, 0))

	var goggle := CylinderMesh.new()
	goggle.top_radius = 0.062
	goggle.bottom_radius = 0.062
	goggle.height = 0.055
	goggle.radial_segments = 12
	_add_primitive(root, goggle, Vector3(0, 0.31, 0.095), Vector3(90.0, 0.0, 0.0))

	# Wild little clay hair tufts on top (signature Purple Nimon silhouette!)
	var tuft := CapsuleMesh.new()
	tuft.radius = 0.022
	tuft.height = 0.09
	_add_primitive(root, tuft, Vector3(-0.04, 0.43, 0.0), Vector3(0, 0, 26))
	_add_primitive(root, tuft, Vector3(0.0, 0.445, 0.0), Vector3(-10, 0, 0))
	_add_primitive(root, tuft, Vector3(0.04, 0.43, 0.0), Vector3(0, 0, -26))

	apply_clay_material_recursive(root)
	return root


static func create_harbor_visual(harbor: HarborData, pos_a: Vector3, pos_b: Vector3, ship_pos: Vector3) -> Node3D:
	var root := Node3D.new()
	root.name = "HarborVisual"

	# Twin sculpted clay piers from coastal vertices to ship dock
	var pier_mesh := BoxMesh.new()
	pier_mesh.size = Vector3(0.065, 0.036, 1.0)
	var pier_starts: Array[Vector3] = [pos_a, pos_b]
	for pt in pier_starts:
		var mid: Vector3 = (pt + ship_pos) * 0.5
		mid.y = -0.04
		var dist: float = pt.distance_to(ship_pos)
		var pier := MeshInstance3D.new()
		pier.mesh = pier_mesh
		pier.position = mid
		pier.scale = Vector3(1.0, 1.0, dist)
		root.add_child(pier)
		pier.look_at_from_position(mid, Vector3(ship_pos.x, mid.y, ship_pos.z), Vector3.UP)

	# Sculpted miniature clay sailboat
	var boat := _try_load_glb("harbor_ship.glb")
	if boat == null:
		boat = Node3D.new()
		var hull := CapsuleMesh.new()
		hull.radius = 0.10
		hull.height = 0.34
		_add_primitive(boat, hull, Vector3(0, -0.02, 0), Vector3(90, 0, 0), Vector3(1.1, 1.0, 0.65))
		var mast := CylinderMesh.new()
		mast.top_radius = 0.012
		mast.bottom_radius = 0.016
		mast.height = 0.30
		_add_primitive(boat, mast, Vector3(0, 0.14, 0))
		var sail := BoxMesh.new()
		sail.size = Vector3(0.18, 0.18, 0.018)
		_add_primitive(boat, sail, Vector3(0.02, 0.17, 0.02), Vector3(0, 12, 0))
	boat.position = Vector3(ship_pos.x, -0.03, ship_pos.z)
	root.add_child(boat)

	apply_clay_material_recursive(root)

	# Crisp floating architectural label (3:1 or 2:1 WOOD)
	var lbl := Label3D.new()
	var tag := "%d:1\n%s" % [harbor.trade_ratio, "ANY" if harbor.is_general() else BananaEnums.resource_name(harbor.resource_type)]
	lbl.text = tag
	lbl.font_size = 34
	lbl.pixel_size = 0.0042
	lbl.modulate = Color("#3D3731")
	lbl.outline_size = 6
	lbl.outline_modulate = Color("#FAF8F4")
	lbl.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	lbl.position = Vector3(ship_pos.x, 0.36, ship_pos.z)
	lbl.no_depth_test = false
	root.add_child(lbl)

	return root


static func create_number_token_visual(token_num: int) -> Node3D:
	var root := Node3D.new()
	root.name = "Token_%d" % token_num

	var disc := CylinderMesh.new()
	disc.top_radius = 0.205
	disc.bottom_radius = 0.22
	disc.height = 0.048
	disc.radial_segments = 20
	_add_primitive(root, disc, Vector3(0, 0.024, 0))

	apply_clay_material_recursive(root)

	var is_hot: bool = (token_num == 6 or token_num == 8)
	var num_lbl := Label3D.new()
	num_lbl.text = str(token_num)
	num_lbl.font_size = 56
	num_lbl.pixel_size = 0.0044
	num_lbl.modulate = Color("#B83B35") if is_hot else Color("#2F2A26")
	num_lbl.outline_size = 0
	num_lbl.rotation_degrees = Vector3(-90.0, 0.0, 0.0)
	num_lbl.position = Vector3(0.0, 0.052, -0.022)
	root.add_child(num_lbl)

	var dots_count := BananaEnums.dice_probability_dots(token_num)
	var dots_lbl := Label3D.new()
	dots_lbl.text = ".".repeat(dots_count)
	dots_lbl.font_size = 32
	dots_lbl.pixel_size = 0.0038
	dots_lbl.modulate = Color("#B83B35") if is_hot else Color("#6E675F")
	dots_lbl.outline_size = 0
	dots_lbl.rotation_degrees = Vector3(-90.0, 0.0, 0.0)
	dots_lbl.position = Vector3(0.0, 0.052, 0.095)
	root.add_child(dots_lbl)

	return root


static func create_slot_marker_mesh(is_path: bool) -> Mesh:
	if is_path:
		var m := CapsuleMesh.new()
		m.radius = 0.055
		m.height = 0.62
		return m
	var orb := SphereMesh.new()
	orb.radius = 0.125
	orb.height = 0.20
	orb.radial_segments = 14
	orb.rings = 8
	return orb

class_name DiceRoller3D
extends Node3D
## Two sculpted studio-white clay dice resting on a ceramic tray beside the island.
## Animates tactile hops/spins and always lands with exact (d1, d2) face pointing +Y.

var _die1: Node3D
var _die2: Node3D
var _die1_base: Vector3 = Vector3(-0.24, 0.16, 0.0)
var _die2_base: Vector3 = Vector3(0.24, 0.16, 0.0)
var _tray_meshes: Array[MeshInstance3D] = []


func _ready() -> void:
	_build_tray_and_dice()


func _build_tray_and_dice() -> void:
	# Small sculpted clay dish holding the 2 dice
	var tray := MeshInstance3D.new()
	var dish := CylinderMesh.new()
	dish.top_radius = 0.56
	dish.bottom_radius = 0.48
	dish.height = 0.06
	dish.radial_segments = 24
	tray.mesh = dish
	tray.position = Vector3(0.0, 0.0, 0.0)
	add_child(tray)
	_tray_meshes = ProceduralClayMeshes.apply_clay_material_recursive(tray)

	_die1 = _create_single_die("Die1")
	_die1.position = _die1_base
	add_child(_die1)

	_die2 = _create_single_die("Die2")
	_die2.position = _die2_base
	add_child(_die2)


func _create_single_die(node_name: String) -> Node3D:
	var root := Node3D.new()
	root.name = node_name

	var body := MeshInstance3D.new()
	var box := BoxMesh.new()
	box.size = Vector3(0.26, 0.26, 0.26)
	body.mesh = box
	root.add_child(body)
	ProceduralClayMeshes.apply_clay_material_recursive(body)

	# Embossed dark charcoal pips on all 6 faces
	var pip_mat := StandardMaterial3D.new()
	pip_mat.albedo_color = Color("#342F2A")
	pip_mat.roughness = 0.85

	var pip_mesh := SphereMesh.new()
	pip_mesh.radius = 0.022
	pip_mesh.height = 0.016
	pip_mesh.radial_segments = 8
	pip_mesh.rings = 4

	var s: float = 0.062
	var h: float = 0.131
	# Face +Y = 1, -Y = 6, +Z = 2, -Z = 5, +X = 3, -X = 4
	_add_pips_on_face(root, pip_mesh, pip_mat, [Vector2(0, 0)], Vector3(0, h, 0), Vector3.ZERO) # 1 (+Y)
	_add_pips_on_face(root, pip_mesh, pip_mat, [Vector2(-s, -s), Vector2(s, -s), Vector2(-s, 0), Vector2(s, 0), Vector2(-s, s), Vector2(s, s)], Vector3(0, -h, 0), Vector3(180, 0, 0)) # 6 (-Y)
	_add_pips_on_face(root, pip_mesh, pip_mat, [Vector2(-s, -s), Vector2(s, s)], Vector3(0, 0, h), Vector3(90, 0, 0)) # 2 (+Z)
	_add_pips_on_face(root, pip_mesh, pip_mat, [Vector2(-s, -s), Vector2(s, -s), Vector2(0, 0), Vector2(-s, s), Vector2(s, s)], Vector3(0, 0, -h), Vector3(-90, 0, 0)) # 5 (-Z)
	_add_pips_on_face(root, pip_mesh, pip_mat, [Vector2(-s, -s), Vector2(0, 0), Vector2(s, s)], Vector3(h, 0, 0), Vector3(0, 0, -90)) # 3 (+X)
	_add_pips_on_face(root, pip_mesh, pip_mat, [Vector2(-s, -s), Vector2(s, -s), Vector2(-s, s), Vector2(s, s)], Vector3(-h, 0, 0), Vector3(0, 0, 90)) # 4 (-X)

	return root


func _add_pips_on_face(parent: Node3D, mesh: Mesh, mat: Material, coords: Array, offset: Vector3, rot_deg: Vector3) -> void:
	var holder := Node3D.new()
	holder.position = offset
	holder.rotation_degrees = rot_deg
	parent.add_child(holder)
	for uv in coords:
		var mi := MeshInstance3D.new()
		mi.mesh = mesh
		mi.material_override = mat
		mi.position = Vector3(uv.x, 0.0, uv.y)
		holder.add_child(mi)


func roll_to(d1: int, d2: int, accent_color: Color = Color("#DFA832")) -> void:
	_animate_die(_die1, _die1_base, d1, 0.0)
	_animate_die(_die2, _die2_base, d2, 0.06)

	# Brief subtle warm tint pulse on dice tray
	var tw := create_tween()
	tw.tween_method(func(v: float) -> void:
		ProceduralClayMeshes.set_meshes_pigment(_tray_meshes, accent_color, v * 0.45, v * 0.25)
	, 0.0, 1.0, 0.18)
	tw.tween_method(func(v: float) -> void:
		ProceduralClayMeshes.set_meshes_pigment(_tray_meshes, accent_color, v * 0.45, v * 0.25)
	, 1.0, 0.0, 0.55)


func _animate_die(die: Node3D, base_pos: Vector3, face_value: int, delay: float) -> void:
	if die == null:
		return
	var target_rot := _rotation_for_face(face_value) + Vector3(0.0, randf_range(-18.0, 18.0), 0.0)
	var spin_start := die.rotation_degrees
	var spin_target := target_rot + Vector3(360.0 * randi_range(1, 2), 360.0, 360.0 * randi_range(1, 2))

	# Parabolic hop
	var hop := create_tween()
	if delay > 0.0:
		hop.tween_interval(delay)
	hop.tween_property(die, "position:y", base_pos.y + 0.55, 0.24).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	hop.tween_property(die, "position:y", base_pos.y, 0.26).set_trans(Tween.TRANS_BOUNCE).set_ease(Tween.EASE_OUT)

	# Spin to exact landed face
	var rot_tw := create_tween()
	if delay > 0.0:
		rot_tw.tween_interval(delay)
	rot_tw.tween_property(die, "rotation_degrees", spin_target, 0.48).from(spin_start).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	rot_tw.tween_callback(func() -> void:
		die.rotation_degrees = target_rot
	)


func _rotation_for_face(face_value: int) -> Vector3:
	match face_value:
		1:
			return Vector3(0.0, 0.0, 0.0)
		2:
			return Vector3(-90.0, 0.0, 0.0)
		3:
			return Vector3(0.0, 0.0, 90.0)
		4:
			return Vector3(0.0, 0.0, -90.0)
		5:
			return Vector3(90.0, 0.0, 0.0)
		6:
			return Vector3(180.0, 0.0, 0.0)
		_:
			return Vector3.ZERO

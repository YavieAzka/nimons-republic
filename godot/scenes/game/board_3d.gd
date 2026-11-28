class_name Board3D
extends Node3D
## Interactive 3D Studio Monochrome Clay Board.
## At rest, ALL 19 hexes, ocean, harbors, buildings, roads, and Purple Nimon are 100% pure white clay.
## Selective color appears ONLY on interactive placement highlights, hover feedback, production pulses,
## and Ownership Color Lens (Tab / Eye button / hovering a player card).

signal piece_hover_changed(tooltip_text: String)
signal click_action_feedback(message: String, is_error: bool)

enum ClickMode {
	NONE,
	PLACE_WATCHTOWER,
	PLACE_ROAD,
	UPGRADE_LAB,
	MOVE_ROBBER,
}

const OCEAN_MAT_PATH := "res://assets/materials/clay_ocean_material.tres"

var board_model: BoardModel = null
var click_mode: int = ClickMode.NONE

# Lookup tables for dynamic visuals & per-instance shader pigment animation
var _tile_nodes: Dictionary = {}            # tile_id -> Node3D
var _tile_meshes: Dictionary = {}           # tile_id -> Array[MeshInstance3D]
var _inter_marker_meshes: Dictionary = {}   # inter_id -> MeshInstance3D
var _inter_marker_areas: Dictionary = {}    # inter_id -> Area3D
var _path_marker_meshes: Dictionary = {}    # path_id -> MeshInstance3D
var _path_marker_areas: Dictionary = {}     # path_id -> Area3D

var _building_nodes: Dictionary = {}        # inter_id -> Node3D
var _building_meshes: Dictionary = {}       # inter_id -> Array[MeshInstance3D]
var _building_owners: Dictionary = {}       # inter_id -> String

var _road_nodes: Dictionary = {}            # path_id -> Node3D
var _road_meshes: Dictionary = {}           # path_id -> Array[MeshInstance3D]
var _road_owners: Dictionary = {}           # path_id -> String

var _robber_node: Node3D = null
var _robber_meshes: Array[MeshInstance3D] = []

var _valid_inter_ids: Dictionary = {}       # inter_id -> true
var _valid_path_ids: Dictionary = {}        # path_id -> true
var _hovered_inter_id: int = -1
var _hovered_path_id: int = -1
var _hovered_tile_id: int = -1

var _lens_enabled: bool = false
var _lens_focus_player: String = ""
var _lens_blend: float = 0.0
var _lens_tween: Tween = null
var _hover_owner_focus: String = ""

var _board_root: Node3D


func _ready() -> void:
	_build_ocean()
	_board_root = Node3D.new()
	_board_root.name = "BoardContents"
	add_child(_board_root)


func _build_ocean() -> void:
	var ocean := MeshInstance3D.new()
	ocean.name = "ClayOceanPlane"
	var plane := PlaneMesh.new()
	plane.size = Vector2(54.0, 54.0)
	plane.subdivide_width = 72
	plane.subdivide_depth = 72
	ocean.mesh = plane
	ocean.position = Vector3(0.0, -0.14, 0.0)
	var mat := ResourceLoader.load(OCEAN_MAT_PATH) as ShaderMaterial
	if mat != null:
		ocean.material_override = mat
	ocean.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(ocean)


func build_from_model(model: BoardModel, interactive: bool = true) -> void:
	board_model = model
	_clear_board_contents()
	if model == null:
		return

	# 1. Build 19 HexTiles + Number Tokens + Click Colliders
	for tile in model.tiles:
		var world_pos := HexMath.cube_to_world(tile.cube)
		var tile_root := Node3D.new()
		tile_root.name = "Tile_%d" % tile.id
		tile_root.position = world_pos
		_board_root.add_child(tile_root)

		var visual := ProceduralClayMeshes.create_hex_tile_visual(tile)
		tile_root.add_child(visual)

		var meshes := ProceduralClayMeshes.apply_clay_material_recursive(visual)
		_tile_nodes[tile.id] = tile_root
		_tile_meshes[tile.id] = meshes

		if tile.num_token > 0:
			var token := ProceduralClayMeshes.create_number_token_visual(tile.num_token)
			token.position = Vector3(0.0, 0.004, 0.0)
			tile_root.add_child(token)

		if interactive:
			var area := Area3D.new()
			area.name = "TileArea_%d" % tile.id
			var col := CollisionShape3D.new()
			var cyl := CylinderShape3D.new()
			cyl.radius = 0.84
			cyl.height = 0.32
			col.shape = cyl
			col.position = Vector3(0.0, 0.02, 0.0)
			area.add_child(col)
			area.mouse_entered.connect(_on_tile_hover.bind(tile.id, true))
			area.mouse_exited.connect(_on_tile_hover.bind(tile.id, false))
			area.input_event.connect(_on_tile_input.bind(tile.id))
			tile_root.add_child(area)

	# 2. Build 9 Coastal Harbors
	for harbor in model.harbors:
		var inter_a := model.get_intersection(harbor.intersection_a)
		var inter_b := model.get_intersection(harbor.intersection_b)
		if inter_a == null or inter_b == null:
			continue
		var pos_a := HexMath.geo_to_world(inter_a.geo_coord)
		var pos_b := HexMath.geo_to_world(inter_b.geo_coord)
		var mid := (pos_a + pos_b) * 0.5
		var anchor_tile := model.get_tile(harbor.anchor_tile_id)
		var anchor_center := HexMath.cube_to_world(anchor_tile.cube) if anchor_tile != null else Vector3.ZERO
		var outward := (mid - anchor_center)
		outward.y = 0.0
		outward = outward.normalized() if outward.length() > 0.01 else mid.normalized()
		var ship_pos := mid + outward * 0.62
		var harbor_node := ProceduralClayMeshes.create_harbor_visual(harbor, pos_a, pos_b, ship_pos)
		_board_root.add_child(harbor_node)

	# 3. Build 54 Intersection Slots & Existing Buildings
	var inter_marker_mesh := ProceduralClayMeshes.create_slot_marker_mesh(false)
	for inter in model.intersections:
		var pos := HexMath.geo_to_world(inter.geo_coord)
		var slot := Node3D.new()
		slot.name = "Intersection_%d" % inter.id
		slot.position = pos
		_board_root.add_child(slot)

		var marker := MeshInstance3D.new()
		marker.name = "Marker"
		marker.mesh = inter_marker_mesh
		marker.material_override = ProceduralClayMeshes.get_clay_material()
		marker.position = Vector3(0.0, 0.08, 0.0)
		marker.visible = false
		slot.add_child(marker)
		_inter_marker_meshes[inter.id] = marker

		if interactive:
			var area := Area3D.new()
			area.name = "InterArea_%d" % inter.id
			var col := CollisionShape3D.new()
			var sph := SphereShape3D.new()
			sph.radius = 0.24
			col.shape = sph
			col.position = Vector3(0.0, 0.14, 0.0)
			area.add_child(col)
			area.mouse_entered.connect(_on_inter_hover.bind(inter.id, true))
			area.mouse_exited.connect(_on_inter_hover.bind(inter.id, false))
			area.input_event.connect(_on_inter_input.bind(inter.id))
			slot.add_child(area)
			_inter_marker_areas[inter.id] = area

		if not inter.is_empty():
			spawn_building_visual(inter.id, inter.owner_name, inter.building_type, false)

	# 4. Build 72 Path Slots & Existing Roads
	var path_marker_mesh := ProceduralClayMeshes.create_slot_marker_mesh(true)
	for path in model.paths:
		var inter_a := model.get_intersection(path.intersection_a)
		var inter_b := model.get_intersection(path.intersection_b)
		if inter_a == null or inter_b == null:
			continue
		var pos_a := HexMath.geo_to_world(inter_a.geo_coord)
		var pos_b := HexMath.geo_to_world(inter_b.geo_coord)
		var mid := (pos_a + pos_b) * 0.5

		var slot := Node3D.new()
		slot.name = "Path_%d" % path.id
		slot.position = mid
		_board_root.add_child(slot)
		slot.look_at_from_position(mid, Vector3(pos_b.x, mid.y, pos_b.z), Vector3.UP)

		var marker := MeshInstance3D.new()
		marker.name = "Marker"
		marker.mesh = path_marker_mesh
		marker.material_override = ProceduralClayMeshes.get_clay_material()
		marker.rotation_degrees = Vector3(90.0, 0.0, 0.0)
		marker.position = Vector3(0.0, 0.055, 0.0)
		marker.visible = false
		slot.add_child(marker)
		_path_marker_meshes[path.id] = marker

		if interactive:
			var area := Area3D.new()
			area.name = "PathArea_%d" % path.id
			var col := CollisionShape3D.new()
			var box := BoxShape3D.new()
			box.size = Vector3(0.22, 0.18, 0.68)
			col.shape = box
			col.position = Vector3(0.0, 0.06, 0.0)
			area.add_child(col)
			area.mouse_entered.connect(_on_path_hover.bind(path.id, true))
			area.mouse_exited.connect(_on_path_hover.bind(path.id, false))
			area.input_event.connect(_on_path_input.bind(path.id))
			slot.add_child(area)
			_path_marker_areas[path.id] = area

		if not path.is_empty():
			spawn_road_visual(path.id, path.owner_name, false)

	# 5. Build Purple Nimon (Robber) figurine at single-source-of-truth robber_tile_id
	_robber_node = ProceduralClayMeshes.create_purple_nimon_visual()
	_robber_meshes = ProceduralClayMeshes.apply_clay_material_recursive(_robber_node)
	_board_root.add_child(_robber_node)
	move_robber_visual(model.robber_tile_id, false)

	_refresh_all_piece_pigments()


func _clear_board_contents() -> void:
	for child in _board_root.get_children():
		child.queue_free()
	_tile_nodes.clear()
	_tile_meshes.clear()
	_inter_marker_meshes.clear()
	_inter_marker_areas.clear()
	_path_marker_meshes.clear()
	_path_marker_areas.clear()
	_building_nodes.clear()
	_building_meshes.clear()
	_building_owners.clear()
	_road_nodes.clear()
	_road_meshes.clear()
	_road_owners.clear()
	_valid_inter_ids.clear()
	_valid_path_ids.clear()
	_robber_node = null
	_robber_meshes.clear()


# ==============================================================================
# SPAWN & ANIMATE PIECES (Drop + Elastic Clay Squash & Stretch)
# ==============================================================================

func spawn_building_visual(inter_id: int, owner_name: String, building_type: int, animate: bool = true) -> void:
	if _building_nodes.has(inter_id) and is_instance_valid(_building_nodes[inter_id]):
		_building_nodes[inter_id].queue_free()

	var inter := board_model.get_intersection(inter_id)
	if inter == null:
		return
	var pos := HexMath.geo_to_world(inter.geo_coord)

	var node := ProceduralClayMeshes.create_laboratory_visual() if building_type == BananaEnums.BuildingType.LABORATORY else ProceduralClayMeshes.create_watchtower_visual()
	node.position = pos
	_board_root.add_child(node)

	var meshes := ProceduralClayMeshes.apply_clay_material_recursive(node)
	_building_nodes[inter_id] = node
	_building_meshes[inter_id] = meshes
	_building_owners[inter_id] = owner_name

	if animate:
		_animate_clay_pop_in(node, meshes, _get_player_pigment(owner_name))
	else:
		_refresh_single_building_pigment(inter_id)


func spawn_road_visual(path_id: int, owner_name: String, animate: bool = true) -> void:
	if _road_nodes.has(path_id) and is_instance_valid(_road_nodes[path_id]):
		_road_nodes[path_id].queue_free()

	var path := board_model.get_path(path_id)
	if path == null:
		return
	var pos_a := HexMath.geo_to_world(board_model.get_intersection(path.intersection_a).geo_coord)
	var pos_b := HexMath.geo_to_world(board_model.get_intersection(path.intersection_b).geo_coord)
	var mid := (pos_a + pos_b) * 0.5

	var node := ProceduralClayMeshes.create_road_visual()
	node.position = mid
	_board_root.add_child(node)
	node.look_at_from_position(mid, Vector3(pos_b.x, mid.y, pos_b.z), Vector3.UP)

	var meshes := ProceduralClayMeshes.apply_clay_material_recursive(node)
	_road_nodes[path_id] = node
	_road_meshes[path_id] = meshes
	_road_owners[path_id] = owner_name

	if animate:
		_animate_clay_pop_in(node, meshes, _get_player_pigment(owner_name))
	else:
		_refresh_single_road_pigment(path_id)


func move_robber_visual(tile_id: int, animate: bool = true) -> void:
	if _robber_node == null or board_model == null:
		return
	var tile := board_model.get_tile(tile_id)
	if tile == null:
		return
	var target := HexMath.cube_to_world(tile.cube) + Vector3(0.0, 0.05 if tile.num_token > 0 else 0.01, 0.25 if tile.num_token > 0 else 0.0)

	if not animate:
		_robber_node.position = target
		_refresh_robber_pigment()
		return

	# Parabolic arc jump with brief Studio Plum pigment bloom, then settle back to white clay!
	var start := _robber_node.position
	var plum := BananaEnums.robber_pigment_color()
	var tw := create_tween()
	tw.tween_method(func(t: float) -> void:
		var p := start.lerp(target, t)
		p.y += sin(t * PI) * 0.85
		_robber_node.position = p
		ProceduralClayMeshes.set_meshes_pigment(_robber_meshes, plum, 0.88, 0.35)
	, 0.0, 1.0, 0.45).set_trans(Tween.TRANS_SINE)
	tw.tween_method(func(v: float) -> void:
		var target_mix := 0.85 if _lens_enabled else 0.0
		ProceduralClayMeshes.set_meshes_pigment(_robber_meshes, plum, lerpf(target_mix, 0.88, v), v * 0.2)
	, 1.0, 0.0, 0.55)


func pulse_producing_tiles(tile_ids: Array) -> void:
	var warm_gold := Color("#E6BE5A")
	for tid in tile_ids:
		var meshes: Array = _tile_meshes.get(int(tid), [])
		if meshes.is_empty():
			continue
		var tw := create_tween()
		tw.tween_method(func(v: float) -> void:
			ProceduralClayMeshes.set_meshes_pigment(meshes, warm_gold, v * 0.48, v * 0.35)
		, 0.0, 1.0, 0.22).set_trans(Tween.TRANS_SINE)
		tw.tween_method(func(v: float) -> void:
			ProceduralClayMeshes.set_meshes_pigment(meshes, warm_gold, v * 0.48, v * 0.35)
		, 1.0, 0.0, 0.65).set_trans(Tween.TRANS_SINE)


func _animate_clay_pop_in(node: Node3D, meshes: Array[MeshInstance3D], pigment: Color) -> void:
	var target_y := node.position.y
	node.position.y = target_y + 0.32
	node.scale = Vector3(0.4, 1.35, 0.4)

	var pos_tw := create_tween()
	pos_tw.tween_property(node, "position:y", target_y, 0.26).set_trans(Tween.TRANS_BOUNCE).set_ease(Tween.EASE_OUT)

	var scl_tw := create_tween()
	scl_tw.tween_property(node, "scale", Vector3(1.16, 0.86, 1.16), 0.16).set_trans(Tween.TRANS_SINE)
	scl_tw.tween_property(node, "scale", Vector3.ONE, 0.22).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)

	# Brief pigment flash upon placement, then fade back to serene pure white clay (unless lens active)
	var col_tw := create_tween()
	col_tw.tween_method(func(v: float) -> void:
		var base_mix := _lens_blend if _lens_enabled else 0.0
		ProceduralClayMeshes.set_meshes_pigment(meshes, pigment, maxf(base_mix, v * 0.85), v * 0.25)
	, 1.0, 0.0, 0.85)


# ==============================================================================
# CLICK MODE & SELECTIVE HIGHLIGHTING
# ==============================================================================

func set_click_mode(mode: int) -> void:
	click_mode = mode
	_hovered_inter_id = -1
	_hovered_path_id = -1
	_hovered_tile_id = -1
	_rebuild_valid_highlights()


func _rebuild_valid_highlights() -> void:
	_valid_inter_ids.clear()
	_valid_path_ids.clear()

	# Hide all slot markers & reset tile highlights first
	for iid in _inter_marker_meshes.keys():
		_inter_marker_meshes[iid].visible = false
	for pid in _path_marker_meshes.keys():
		_path_marker_meshes[pid].visible = false
	for tid in _tile_meshes.keys():
		ProceduralClayMeshes.set_meshes_pigment(_tile_meshes[tid], Color("#F2EFEA"), 0.0, 0.0)

	var session := GameManager.session
	if session == null or board_model == null or session.is_game_over():
		_refresh_all_piece_pigments()
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		_refresh_all_piece_pigments()
		return

	var pigment := BananaEnums.player_pigment_color(active.color)

	match click_mode:
		ClickMode.PLACE_WATCHTOWER:
			var valid := BuildValidator.get_valid_watchtower_ids(board_model, active, session.is_setup_phase())
			for iid in valid:
				_valid_inter_ids[iid] = true
				var m: MeshInstance3D = _inter_marker_meshes.get(iid)
				if m != null:
					m.visible = true
					m.scale = Vector3.ONE
					m.set_instance_shader_parameter("accent_color", pigment)
					m.set_instance_shader_parameter("accent_mix", 0.72)
					m.set_instance_shader_parameter("pulse_emission", 0.25)

		ClickMode.UPGRADE_LAB:
			var valid := BuildValidator.get_valid_laboratory_ids(board_model, active)
			for iid in valid:
				_valid_inter_ids[iid] = true
				if _building_meshes.has(iid):
					ProceduralClayMeshes.set_meshes_pigment(_building_meshes[iid], pigment, 0.85, 0.35)

		ClickMode.PLACE_ROAD:
			var valid := BuildValidator.get_valid_road_ids(board_model, active, session.is_setup_phase(), session.pending_setup_intersection_id)
			for pid in valid:
				_valid_path_ids[pid] = true
				var m: MeshInstance3D = _path_marker_meshes.get(pid)
				if m != null:
					m.visible = true
					m.scale = Vector3.ONE
					m.set_instance_shader_parameter("accent_color", pigment)
					m.set_instance_shader_parameter("accent_mix", 0.72)
					m.set_instance_shader_parameter("pulse_emission", 0.25)

		ClickMode.MOVE_ROBBER:
			var plum := BananaEnums.robber_pigment_color()
			ProceduralClayMeshes.set_meshes_pigment(_robber_meshes, plum, 0.90, 0.35)
			for tile in board_model.tiles:
				if tile.id != board_model.robber_tile_id:
					ProceduralClayMeshes.set_meshes_pigment(_tile_meshes[tile.id], plum, 0.14, 0.05)

		ClickMode.NONE:
			_refresh_all_piece_pigments()


# ==============================================================================
# OWNERSHIP COLOR LENS (Pure White at Rest <-> Selective Studio Pigment)
# ==============================================================================

func set_ownership_lens(enabled: bool, focus_player: String = "") -> void:
	_lens_enabled = enabled
	_lens_focus_player = focus_player

	if _lens_tween != null and _lens_tween.is_running():
		_lens_tween.kill()

	var target := 0.84 if enabled else 0.0
	_lens_tween = create_tween()
	_lens_tween.tween_method(func(v: float) -> void:
		_lens_blend = v
		_refresh_all_piece_pigments()
	, _lens_blend, target, 0.24).set_trans(Tween.TRANS_SINE)


func _refresh_all_piece_pigments() -> void:
	for iid in _building_meshes.keys():
		_refresh_single_building_pigment(iid)
	for pid in _road_meshes.keys():
		_refresh_single_road_pigment(pid)
	_refresh_robber_pigment()


func _refresh_single_building_pigment(inter_id: int) -> void:
	if not _building_meshes.has(inter_id):
		return
	var owner_name: String = String(_building_owners.get(inter_id, ""))
	var pigment := _get_player_pigment(owner_name)
	var mix_val: float = 0.0
	var pulse: float = 0.0

	if click_mode == ClickMode.UPGRADE_LAB and _valid_inter_ids.has(inter_id):
		mix_val = 0.95 if _hovered_inter_id == inter_id else 0.78
		pulse = 0.55 if _hovered_inter_id == inter_id else 0.28
	elif not _hover_owner_focus.is_empty() and owner_name == _hover_owner_focus:
		mix_val = 0.82
		pulse = 0.15
	elif _lens_blend > 0.001:
		if _lens_focus_player.is_empty() or _lens_focus_player == owner_name:
			mix_val = _lens_blend

	ProceduralClayMeshes.set_meshes_pigment(_building_meshes[inter_id], pigment, mix_val, pulse)


func _refresh_single_road_pigment(path_id: int) -> void:
	if not _road_meshes.has(path_id):
		return
	var owner_name: String = String(_road_owners.get(path_id, ""))
	var pigment := _get_player_pigment(owner_name)
	var mix_val: float = 0.0
	var pulse: float = 0.0

	if not _hover_owner_focus.is_empty() and owner_name == _hover_owner_focus:
		mix_val = 0.82
		pulse = 0.15
	elif _lens_blend > 0.001:
		if _lens_focus_player.is_empty() or _lens_focus_player == owner_name:
			mix_val = _lens_blend

	ProceduralClayMeshes.set_meshes_pigment(_road_meshes[path_id], pigment, mix_val, pulse)


func _refresh_robber_pigment() -> void:
	if _robber_meshes.is_empty():
		return
	var plum := BananaEnums.robber_pigment_color()
	var mix_val: float = 0.90 if click_mode == ClickMode.MOVE_ROBBER else (_lens_blend if _lens_focus_player.is_empty() else 0.0)
	var pulse: float = 0.35 if click_mode == ClickMode.MOVE_ROBBER else 0.0
	ProceduralClayMeshes.set_meshes_pigment(_robber_meshes, plum, mix_val, pulse)


func _get_player_pigment(owner_name: String) -> Color:
	var session := GameManager.session
	if session != null:
		var p := session.get_player_by_name(owner_name)
		if p != null:
			return BananaEnums.player_pigment_color(p.color)
	return Color("#999085")


# ==============================================================================
# MOUSE HOVER & CLICK HANDLERS
# ==============================================================================

func _on_inter_hover(inter_id: int, entered: bool) -> void:
	_hovered_inter_id = inter_id if entered else (-1 if _hovered_inter_id == inter_id else _hovered_inter_id)
	var inter := board_model.get_intersection(inter_id) if board_model != null else null

	if click_mode == ClickMode.PLACE_WATCHTOWER and _valid_inter_ids.has(inter_id):
		var m: MeshInstance3D = _inter_marker_meshes.get(inter_id)
		if m != null:
			m.scale = Vector3(1.28, 1.28, 1.28) if entered else Vector3.ONE
			m.set_instance_shader_parameter("accent_mix", 0.96 if entered else 0.72)
			m.set_instance_shader_parameter("pulse_emission", 0.60 if entered else 0.25)
		piece_hover_changed.emit("Place Watchtower (#%d)" % inter_id if entered else "")
	elif click_mode == ClickMode.UPGRADE_LAB and _valid_inter_ids.has(inter_id):
		_refresh_single_building_pigment(inter_id)
		piece_hover_changed.emit("Upgrade to Laboratory (#%d)" % inter_id if entered else "")
	elif click_mode == ClickMode.NONE and inter != null and not inter.is_empty():
		_hover_owner_focus = inter.owner_name if entered else ""
		_refresh_all_piece_pigments()
		var kind := "Laboratory (2 VP)" if inter.is_laboratory() else "Watchtower (1 VP)"
		piece_hover_changed.emit("%s's %s" % [inter.owner_name, kind] if entered else "")
	elif not entered:
		if not _hover_owner_focus.is_empty():
			_hover_owner_focus = ""
			_refresh_all_piece_pigments()
		piece_hover_changed.emit("")


func _on_inter_input(_cam: Node, event: InputEvent, _pos: Vector3, _normal: Vector3, _shape_idx: int, inter_id: int) -> void:
	if not (event is InputEventMouseButton):
		return
	var mb := event as InputEventMouseButton
	if not mb.pressed or mb.button_index != MOUSE_BUTTON_LEFT:
		return

	var session := GameManager.session
	if session == null:
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		return

	if click_mode == ClickMode.PLACE_WATCHTOWER and _valid_inter_ids.has(inter_id):
		var res := session.build_watchtower(active, inter_id)
		if not res["ok"]:
			click_action_feedback.emit(String(res.get("error", "Cannot build Watchtower.")), true)
	elif click_mode == ClickMode.UPGRADE_LAB and _valid_inter_ids.has(inter_id):
		var res := session.upgrade_to_laboratory(active, inter_id)
		if not res["ok"]:
			click_action_feedback.emit(String(res.get("error", "Cannot upgrade to Laboratory.")), true)


func _on_path_hover(path_id: int, entered: bool) -> void:
	_hovered_path_id = path_id if entered else (-1 if _hovered_path_id == path_id else _hovered_path_id)
	var path := board_model.get_path(path_id) if board_model != null else null

	if click_mode == ClickMode.PLACE_ROAD and _valid_path_ids.has(path_id):
		var m: MeshInstance3D = _path_marker_meshes.get(path_id)
		if m != null:
			m.scale = Vector3(1.22, 1.08, 1.22) if entered else Vector3.ONE
			m.set_instance_shader_parameter("accent_mix", 0.96 if entered else 0.72)
			m.set_instance_shader_parameter("pulse_emission", 0.60 if entered else 0.25)
		piece_hover_changed.emit("Build Transport Pipe (#%d)" % path_id if entered else "")
	elif click_mode == ClickMode.NONE and path != null and not path.is_empty():
		_hover_owner_focus = path.owner_name if entered else ""
		_refresh_all_piece_pigments()
		piece_hover_changed.emit("%s's Transport Pipe" % path.owner_name if entered else "")
	elif not entered:
		if not _hover_owner_focus.is_empty():
			_hover_owner_focus = ""
			_refresh_all_piece_pigments()
		piece_hover_changed.emit("")


func _on_path_input(_cam: Node, event: InputEvent, _pos: Vector3, _normal: Vector3, _shape_idx: int, path_id: int) -> void:
	if not (event is InputEventMouseButton):
		return
	var mb := event as InputEventMouseButton
	if not mb.pressed or mb.button_index != MOUSE_BUTTON_LEFT:
		return

	var session := GameManager.session
	if session == null:
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		return

	if click_mode == ClickMode.PLACE_ROAD and _valid_path_ids.has(path_id):
		var res := session.build_road(active, path_id)
		if not res["ok"]:
			click_action_feedback.emit(String(res.get("error", "Cannot build Transport Pipe.")), true)


func _on_tile_hover(tile_id: int, entered: bool) -> void:
	_hovered_tile_id = tile_id if entered else (-1 if _hovered_tile_id == tile_id else _hovered_tile_id)
	if board_model == null:
		return
	var tile := board_model.get_tile(tile_id)
	if tile == null:
		return

	if click_mode == ClickMode.MOVE_ROBBER and tile_id != board_model.robber_tile_id:
		var plum := BananaEnums.robber_pigment_color()
		ProceduralClayMeshes.set_meshes_pigment(_tile_meshes[tile_id], plum, 0.58 if entered else 0.14, 0.35 if entered else 0.05)
		piece_hover_changed.emit("Move Purple Nimon to %s (%d)" % [BananaEnums.terrain_display_name(tile.terrain), tile.num_token] if entered else "")
	elif click_mode == ClickMode.NONE:
		if entered:
			var token_str := " [%d]" % tile.num_token if tile.num_token > 0 else ""
			var rob_str := " • Robber" if tile_id == board_model.robber_tile_id else ""
			piece_hover_changed.emit("%s%s%s" % [BananaEnums.terrain_display_name(tile.terrain), token_str, rob_str])
		else:
			piece_hover_changed.emit("")


func _on_tile_input(_cam: Node, event: InputEvent, _pos: Vector3, _normal: Vector3, _shape_idx: int, tile_id: int) -> void:
	if not (event is InputEventMouseButton):
		return
	var mb := event as InputEventMouseButton
	if not mb.pressed or mb.button_index != MOUSE_BUTTON_LEFT:
		return
	if click_mode != ClickMode.MOVE_ROBBER:
		return

	var session := GameManager.session
	if session == null:
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		return
	if tile_id == board_model.robber_tile_id:
		click_action_feedback.emit("Purple Nimon must move to a different tile.", true)
		return

	var res := session.move_robber(active, tile_id)
	if not res["ok"]:
		click_action_feedback.emit(String(res.get("error", "Cannot move Purple Nimon.")), true)

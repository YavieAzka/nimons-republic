extends Node3D
## Ending Ceremony: 3D Studio Monochrome Clay Podium + Sculpted Nimon Figurines +
## Ceramic Confetti Fireworks + VP Recap Table. Uses centralized AudioManager (zero leaked audio!).

@onready var camera_rig: ClayCameraRig = $CameraRig
@onready var podium_root: Node3D = $PodiumRoot
@onready var ui_layer: CanvasLayer = $UILayer

var _ranked_players: Array[PlayerData] = []
var _firework_timer: float = 0.0
var _sparks: Array[Dictionary] = []
var _recap_panel: PanelContainer


func _ready() -> void:
	_ranked_players = _resolve_ranked_players()
	camera_rig.input_enabled = false
	camera_rig.default_distance = 7.6
	camera_rig.default_pitch_deg = -24.0
	camera_rig.default_yaw_deg = 12.0
	camera_rig.auto_turntable_speed_deg = 6.0
	camera_rig.reset_view()

	_build_3d_clay_podium()
	_build_ui()
	_spawn_firework_burst(Vector3(0.0, 2.3, -0.4))


func _resolve_ranked_players() -> Array[PlayerData]:
	var src: Array[PlayerData] = []
	if GameManager.session != null and not GameManager.session.players.is_empty():
		src = GameManager.session.players
	elif not GameManager.last_players_snapshot.is_empty():
		src = GameManager.last_players_snapshot
	else:
		# Standalone preview fallback
		var p1 := PlayerData.new("DandelionKing", BananaEnums.PlayerColor.BLUE)
		p1.watchtower_count = 3; p1.laboratory_count = 3; p1.has_longest_road = true
		var p2 := PlayerData.new("BananaLord", BananaEnums.PlayerColor.RED)
		p2.watchtower_count = 4; p2.laboratory_count = 2
		var p3 := PlayerData.new("TropiQueen", BananaEnums.PlayerColor.GREEN)
		p3.watchtower_count = 3; p3.laboratory_count = 1; p3.has_largest_army = true
		src = [p1, p2, p3]
	return ScoreManager.new().get_ranked_players(src)


func _build_3d_clay_podium() -> void:
	# Circular studio plinth floor
	var floor_mi := MeshInstance3D.new()
	var floor_cyl := CylinderMesh.new()
	floor_cyl.top_radius = 12.0
	floor_cyl.bottom_radius = 12.0
	floor_cyl.height = 0.2
	floor_cyl.radial_segments = 48
	floor_mi.mesh = floor_cyl
	floor_mi.position = Vector3(0.0, -0.1, 0.0)
	podium_root.add_child(floor_mi)
	ProceduralClayMeshes.apply_clay_material_recursive(floor_mi)

	# 3-tier sculptural clay podium (visual order: 2nd left, 1st center, 3rd right)
	var slots := [
		{"rank_idx": 1, "x": -1.35, "h": 0.95},
		{"rank_idx": 0, "x": 0.0, "h": 1.45},
		{"rank_idx": 2, "x": 1.35, "h": 0.65},
	]

	for s in slots:
		var ridx: int = int(s["rank_idx"])
		if ridx >= _ranked_players.size():
			continue
		var p := _ranked_players[ridx]
		var h: float = float(s["h"])
		var x: float = float(s["x"])
		var pigment := BananaEnums.player_pigment_color(p.color)

		# Stepped clay block
		var block := MeshInstance3D.new()
		var box := BoxMesh.new()
		box.size = Vector3(1.12, h, 1.12)
		block.mesh = box
		block.position = Vector3(x, h * 0.5, 0.0)
		podium_root.add_child(block)
		var b_meshes := ProceduralClayMeshes.apply_clay_material_recursive(block)
		# Subtle ceramic pigment accent ONLY on the #1 pedestal rim / highlight
		if ridx == 0:
			ProceduralClayMeshes.set_meshes_pigment(b_meshes, pigment, 0.14, 0.0)

		# Sculpted Nimon figurine standing on podium
		var nimon := ProceduralClayMeshes.create_purple_nimon_visual()
		nimon.position = Vector3(x, h, 0.0)
		nimon.scale = Vector3(1.55, 1.55, 1.55) if ridx == 0 else Vector3(1.25, 1.25, 1.25)
		podium_root.add_child(nimon)
		var n_meshes := ProceduralClayMeshes.apply_clay_material_recursive(nimon)
		ProceduralClayMeshes.set_meshes_pigment(n_meshes, pigment, 0.55 if ridx == 0 else 0.25, 0.08 if ridx == 0 else 0.0)

		# Sculpted clay crown atop the 1st-place winner
		if ridx == 0:
			var crown := MeshInstance3D.new()
			var torus := TorusMesh.new()
			torus.inner_radius = 0.09
			torus.outer_radius = 0.145
			crown.mesh = torus
			crown.position = Vector3(x, h + 0.72, 0.0)
			podium_root.add_child(crown)
			var c_meshes := ProceduralClayMeshes.apply_clay_material_recursive(crown)
			ProceduralClayMeshes.set_meshes_pigment(c_meshes, Color("#DFA832"), 0.88, 0.22)

		var lbl := Label3D.new()
		lbl.text = "#%d\n%s\n%d VP" % [ridx + 1, p.player_name, p.get_total_vp()]
		lbl.font_size = 36
		lbl.pixel_size = 0.005
		lbl.modulate = Color("#2B2622")
		lbl.outline_size = 6
		lbl.outline_modulate = Color("#FAF8F4")
		lbl.position = Vector3(x, h * 0.5, 0.58)
		podium_root.add_child(lbl)


func _process(delta: float) -> void:
	_firework_timer += delta
	if _firework_timer >= 1.65:
		_firework_timer = 0.0
		_spawn_firework_burst(Vector3(randf_range(-2.6, 2.6), randf_range(1.9, 3.0), randf_range(-1.8, -0.4)))

	var alive: Array[Dictionary] = []
	for sp in _sparks:
		var node: MeshInstance3D = sp["node"]
		if not is_instance_valid(node):
			continue
		sp["age"] = float(sp["age"]) + delta
		var life: float = float(sp["life"])
		if float(sp["age"]) >= life:
			node.queue_free()
			continue
		var vel: Vector3 = sp["vel"]
		vel.y -= 2.4 * delta
		vel *= pow(0.45, delta)
		sp["vel"] = vel
		node.position += vel * delta
		var fade := 1.0 - (float(sp["age"]) / life)
		node.scale = Vector3.ONE * clampf(fade, 0.05, 1.0)
		alive.append(sp)
	_sparks = alive


func _spawn_firework_burst(origin: Vector3) -> void:
	AudioManager.play_firework_sfx()
	var palette := [Color("#D6554E"), Color("#427EC4"), Color("#509B5A"), Color("#DFA832"), Color("#8C54AC")]
	var burst_col: Color = palette[randi_range(0, palette.size() - 1)]
	var sph := SphereMesh.new()
	sph.radius = 0.048
	sph.height = 0.096
	sph.radial_segments = 6
	sph.rings = 4

	for _i in range(28):
		var mi := MeshInstance3D.new()
		mi.mesh = sph
		mi.position = origin
		mi.material_override = ProceduralClayMeshes.get_clay_material()
		mi.set_instance_shader_parameter("accent_color", burst_col)
		mi.set_instance_shader_parameter("accent_mix", 0.92)
		mi.set_instance_shader_parameter("pulse_emission", 0.55)
		podium_root.add_child(mi)

		var dir := Vector3(randf_range(-1, 1), randf_range(-0.4, 1.2), randf_range(-1, 1)).normalized()
		_sparks.append({
			"node": mi,
			"vel": dir * randf_range(1.6, 3.6),
			"age": 0.0,
			"life": randf_range(0.85, 1.45),
		})


func _build_ui() -> void:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	ui_layer.add_child(root)

	var margin := MarginContainer.new()
	margin.set_anchors_preset(Control.PRESET_FULL_RECT)
	margin.add_theme_constant_override("margin_left", 42)
	margin.add_theme_constant_override("margin_right", 42)
	margin.add_theme_constant_override("margin_top", 28)
	margin.add_theme_constant_override("margin_bottom", 28)
	root.add_child(margin)

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 14)
	margin.add_child(vb)

	# Top Banner
	var winner_name := _ranked_players[0].player_name if not _ranked_players.is_empty() else "Unknown"
	var banner := PanelContainer.new()
	banner.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	banner.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color(0.985, 0.976, 0.96, 0.94), 20, ClayUI.COL_BORDER, 1, 18, 28, 14))
	var bvb := VBoxContainer.new()
	bvb.alignment = BoxContainer.ALIGNMENT_CENTER
	var t1 := ClayUI.make_label("BANANA REPUBLIC IS FOUNDED BY %s!" % winner_name.to_upper(), 22, "bold", ClayUI.COL_TEXT_DARK)
	t1.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	bvb.add_child(t1)
	banner.add_child(bvb)
	vb.add_child(banner)

	var sp := Control.new()
	sp.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vb.add_child(sp)

	# Score Breakdown Table (toggleable via Show/Hide Recap)
	_recap_panel = PanelContainer.new()
	_recap_panel.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	_recap_panel.custom_minimum_size = Vector2(720, 0)
	_recap_panel.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color(0.985, 0.976, 0.96, 0.95), 20, ClayUI.COL_BORDER, 1, 20, 22, 18))
	var rvb := VBoxContainer.new()
	rvb.add_theme_constant_override("separation", 8)
	_recap_panel.add_child(rvb)

	rvb.add_child(_build_score_row("Rank", "Player", "Watchtower", "Lab", "Special", "Secret VP", "Total", true, Color.TRANSPARENT))
	rvb.add_child(ClayUI.make_divider())

	for i in range(_ranked_players.size()):
		var p := _ranked_players[i]
		rvb.add_child(_build_score_row(
			"#%d" % (i + 1),
			p.player_name,
			str(p.get_watchtower_vp()),
			str(p.get_laboratory_vp()),
			str(p.get_special_vp()),
			str(p.get_secret_vp()),
			str(p.get_total_vp()),
			false,
			BananaEnums.player_pigment_color(p.color)
		))
	vb.add_child(_recap_panel)

	# Bottom Actions
	var actions := HBoxContainer.new()
	actions.alignment = BoxContainer.ALIGNMENT_CENTER
	actions.add_theme_constant_override("separation", 12)
	vb.add_child(actions)

	var recap_btn := ClayUI.make_button("Hide Recap", false, ClayUI.COL_ACCENT_DARK, Vector2(140, 44), 13)
	recap_btn.pressed.connect(func() -> void:
		_recap_panel.visible = not _recap_panel.visible
		recap_btn.text = "Hide Recap" if _recap_panel.visible else "Show Recap"
	)
	actions.add_child(recap_btn)

	var play_again_btn := ClayUI.make_button("New Match (Lobby)", true, ClayUI.COL_ACCENT_DARK, Vector2(180, 44), 13)
	play_again_btn.pressed.connect(func() -> void:
		GameManager.clear_session()
		SceneFlow.go_to_lobby()
	)
	actions.add_child(play_again_btn)

	var menu_btn := ClayUI.make_button("Main Menu", false, ClayUI.COL_ACCENT_DARK, Vector2(130, 44), 13)
	menu_btn.pressed.connect(func() -> void:
		GameManager.clear_session()
		SceneFlow.go_to_main_menu()
	)
	actions.add_child(menu_btn)


func _build_score_row(rank_s: String, name_s: String, wt_s: String, lab_s: String, sp_s: String, sec_s: String, tot_s: String, is_header: bool, dot_col: Color) -> HBoxContainer:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	var w := "bold" if is_header else "medium"
	var c := ClayUI.COL_TEXT_MUTED if is_header else ClayUI.COL_TEXT_DARK
	var sz := 11 if is_header else 13

	var r_lbl := ClayUI.make_label(rank_s, sz, "bold", c)
	r_lbl.custom_minimum_size = Vector2(46, 0)
	row.add_child(r_lbl)

	var name_box := HBoxContainer.new()
	name_box.custom_minimum_size = Vector2(180, 0)
	name_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	name_box.add_theme_constant_override("separation", 8)
	if not is_header:
		name_box.add_child(ClayUI.make_color_dot(dot_col, 10))
	name_box.add_child(ClayUI.make_label(name_s, sz, "bold" if not is_header else "bold", c))
	row.add_child(name_box)

	for pair in [[wt_s, 86], [lab_s, 68], [sp_s, 72], [sec_s, 76], [tot_s, 64]]:
		var l := ClayUI.make_label(String(pair[0]), sz, "bold" if pair[0] == tot_s else w, c)
		l.custom_minimum_size = Vector2(int(pair[1]), 0)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		row.add_child(l)
	return row

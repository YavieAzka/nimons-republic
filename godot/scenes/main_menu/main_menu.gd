extends Node3D
## Main Menu featuring a live slowly-rotating Studio Monochrome Clay 3D Island diorama
## with Tilt-Shift DOF behind a minimalist floating porcelain-clay menu panel.

@onready var camera_rig: ClayCameraRig = $CameraRig
@onready var board_3d: Board3D = $Board3D
@onready var ui_layer: CanvasLayer = $UILayer

var _status_lbl: Label


func _ready() -> void:
	GameManager.clear_session()
	AudioManager.play_bgm()
	_setup_showcase_diorama()
	_build_menu_ui()


func _setup_showcase_diorama() -> void:
	camera_rig.input_enabled = false
	camera_rig.default_distance = 11.4
	camera_rig.default_pitch_deg = -40.0
	camera_rig.auto_turntable_speed_deg = 5.5
	camera_rig.reset_view()

	var preview_board := StandardMapGenerator.new().generate_board()
	# Place a few scenic white-clay buildings & pipes for architectural silhouette richness
	preview_board.get_intersection(0).place_watchtower("Showcase")
	preview_board.get_intersection(5).place_watchtower("Showcase")
	preview_board.get_intersection(5).upgrade_to_laboratory()
	preview_board.get_intersection(14).place_watchtower("Showcase")
	preview_board.get_intersection(22).place_watchtower("Showcase")
	preview_board.get_intersection(22).upgrade_to_laboratory()
	for pid in [0, 1, 2, 7, 8, 15, 16]:
		if preview_board.get_path(pid) != null:
			preview_board.get_path(pid).place_road("Showcase")
	board_3d.build_from_model(preview_board, false)


func _build_menu_ui() -> void:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	ui_layer.add_child(root)

	var margin := MarginContainer.new()
	margin.set_anchors_preset(Control.PRESET_FULL_RECT)
	margin.add_theme_constant_override("margin_left", 72)
	margin.add_theme_constant_override("margin_right", 72)
	margin.add_theme_constant_override("margin_top", 56)
	margin.add_theme_constant_override("margin_bottom", 56)
	root.add_child(margin)

	var align := VBoxContainer.new()
	align.alignment = BoxContainer.ALIGNMENT_CENTER
	align.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	margin.add_child(align)

	var card := PanelContainer.new()
	card.custom_minimum_size = Vector2(410, 0)
	card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color(0.985, 0.976, 0.96, 0.94), 26, ClayUI.COL_BORDER, 1, 28, 34, 34))
	align.add_child(card)

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 14)
	card.add_child(vb)

	var badge_row := HBoxContainer.new()
	badge_row.add_theme_constant_override("separation", 6)
	for col in BananaEnums.ALL_PLAYER_COLORS:
		badge_row.add_child(ClayUI.make_color_dot(BananaEnums.player_pigment_color(col), 9))
	badge_row.add_child(ClayUI.make_label("STUDIO CLAY EDITION", 10, "bold", ClayUI.COL_TEXT_MUTED))
	vb.add_child(badge_row)

	var title := ClayUI.make_label("BANANA\nREPUBLIC", 44, "bold", ClayUI.COL_TEXT_DARK)
	title.add_theme_constant_override("line_spacing", -4)
	vb.add_child(title)

	var sub := ClayUI.make_label("A Nimons Tabletop Strategy Diorama", 14, "medium", ClayUI.COL_TEXT_MUTED)
	vb.add_child(sub)

	var spacer := Control.new()
	spacer.custom_minimum_size = Vector2(0, 12)
	vb.add_child(spacer)

	var new_btn := ClayUI.make_button("New Game", true, ClayUI.COL_ACCENT_DARK, Vector2(0, 50), 15)
	new_btn.pressed.connect(func() -> void:
		SceneFlow.go_to_lobby()
	)
	vb.add_child(new_btn)

	var load_btn := ClayUI.make_button("Load Saved Game (.json)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 48), 14)
	load_btn.pressed.connect(_on_load_game_pressed)
	vb.add_child(load_btn)

	var mute_btn := ClayUI.make_button("Audio: %s" % ("OFF" if AudioManager.is_muted() else "ON"), false, ClayUI.COL_ACCENT_DARK, Vector2(0, 42), 13)
	mute_btn.pressed.connect(func() -> void:
		AudioManager.set_muted(not AudioManager.is_muted())
		mute_btn.text = "Audio: %s" % ("OFF" if AudioManager.is_muted() else "ON")
	)
	vb.add_child(mute_btn)

	var exit_btn := ClayUI.make_button("Exit to Desktop", false, ClayUI.COL_DANGER, Vector2(0, 42), 13)
	exit_btn.pressed.connect(func() -> void:
		get_tree().quit()
	)
	vb.add_child(exit_btn)

	_status_lbl = ClayUI.make_label("", 12, "medium", ClayUI.COL_DANGER)
	_status_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	vb.add_child(_status_lbl)

	ClayUI.animate_pop_in(card)


func _on_load_game_pressed() -> void:
	var fd := FileDialog.new()
	fd.access = FileDialog.ACCESS_FILESYSTEM
	fd.file_mode = FileDialog.FILE_MODE_OPEN_FILE
	fd.filters = PackedStringArray(["*.json ; Banana Republic Save Files"])
	fd.use_native_dialog = true
	fd.file_selected.connect(func(path: String) -> void:
		var res := SaveLoadService.load_session(path)
		if res["ok"]:
			GameManager.adopt_loaded_session(res["session"], path)
			SceneFlow.go_to_game()
		else:
			_status_lbl.text = String(res.get("error", "Failed to load save file."))
		fd.queue_free()
	)
	fd.canceled.connect(fd.queue_free)
	ui_layer.add_child(fd)
	fd.popup_centered_ratio(0.6)

extends Node3D
## Lobby screen with live rotating Studio Clay diorama background:
## Setup 3-4 players, unique names/colors, Human vs Bot (Greedy/Builder/Passive/Custom Mod),
## and Map / Bot / Card Mod loading (.gd / .pck).

@onready var camera_rig: ClayCameraRig = $CameraRig
@onready var board_3d: Board3D = $Board3D
@onready var ui_layer: CanvasLayer = $UILayer

var _player_count: int = 3
var _name_inputs: Array[LineEdit] = []
var _color_indices: Array[int] = [0, 1, 2, 3]
var _is_bot_flags: Array[bool] = [false, true, true, false]
var _bot_strategy_ids: Array[String] = ["greedy", "greedy", "builder", "builder"]
var _row_panels: Array[PanelContainer] = []
var _color_dot_groups: Array = []
var _type_buttons: Array[Button] = []
var _strat_options: Array[OptionButton] = []

var _selected_map_mode: String = "standard" # "standard", "donut", or custom path
var _custom_map_board: BoardModel = null
var _custom_map_label: Label
var _custom_bot_label: Label
var _custom_card_label: Label
var _summary_label: Label
var _error_label: Label


func _ready() -> void:
	GameManager.clear_session()
	GameManager.loaded_custom_map_script = null
	GameManager.loaded_custom_map_path = ""
	camera_rig.input_enabled = false
	camera_rig.default_distance = 13.0
	camera_rig.default_pitch_deg = -44.0
	camera_rig.auto_turntable_speed_deg = 4.0
	camera_rig.reset_view()

	board_3d.build_from_model(StandardMapGenerator.new().generate_board(), false)
	_build_ui()
	_refresh_rows()


func _build_ui() -> void:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	ui_layer.add_child(root)

	var veil := ColorRect.new()
	veil.set_anchors_preset(Control.PRESET_FULL_RECT)
	veil.color = Color(0.95, 0.94, 0.92, 0.35)
	root.add_child(veil)

	var center := CenterContainer.new()
	center.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(center)

	var outer := VBoxContainer.new()
	outer.add_theme_constant_override("separation", 18)
	center.add_child(outer)

	var title := ClayUI.make_label("EXPEDITION LOBBY", 30, "bold", ClayUI.COL_TEXT_DARK)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	outer.add_child(title)

	var columns := HBoxContainer.new()
	columns.add_theme_constant_override("separation", 20)
	outer.add_child(columns)

	# LEFT CARD: Session & Players
	var left_card := PanelContainer.new()
	left_card.custom_minimum_size = Vector2(610, 0)
	left_card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color(0.985, 0.976, 0.96, 0.96), 22, ClayUI.COL_BORDER, 1, 22, 26, 24))
	columns.add_child(left_card)

	var lvb := VBoxContainer.new()
	lvb.add_theme_constant_override("separation", 12)
	left_card.add_child(lvb)

	var hdr := HBoxContainer.new()
	hdr.add_child(ClayUI.make_label("Session Setup", 18, "bold", ClayUI.COL_TEXT_DARK))
	var sp := Control.new()
	sp.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	hdr.add_child(sp)
	var count_opt := OptionButton.new()
	count_opt.add_item("3 Players", 3)
	count_opt.add_item("4 Players", 4)
	count_opt.custom_minimum_size = Vector2(130, 34)
	count_opt.item_selected.connect(func(idx: int) -> void:
		_player_count = count_opt.get_item_id(idx)
		_refresh_rows()
	)
	hdr.add_child(count_opt)
	lvb.add_child(hdr)
	lvb.add_child(ClayUI.make_divider())

	var default_names := ["El Presidente", "Bot Gru", "Bot Kevin", "Commander Bob"]
	for i in range(4):
		var row_card := PanelContainer.new()
		row_card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 14, ClayUI.COL_BORDER, 1, 0, 12, 10))
		var r := HBoxContainer.new()
		r.add_theme_constant_override("separation", 10)
		r.alignment = BoxContainer.ALIGNMENT_CENTER
		row_card.add_child(r)

		r.add_child(ClayUI.make_label("P%d" % (i + 1), 13, "bold", ClayUI.COL_TEXT_MUTED))

		var name_ed := LineEdit.new()
		name_ed.text = default_names[i]
		name_ed.placeholder_text = "Player name"
		name_ed.custom_minimum_size = Vector2(165, 34)
		name_ed.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		name_ed.add_theme_font_override("font", ClayUI.font("medium"))
		name_ed.add_theme_font_size_override("font_size", 13)
		name_ed.add_theme_color_override("font_color", ClayUI.COL_TEXT_DARK)
		name_ed.add_theme_stylebox_override("normal", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 8, ClayUI.COL_BORDER_STRONG, 1, 0, 10, 4))
		r.add_child(name_ed)
		_name_inputs.append(name_ed)

		# 4 clickable Studio Pigment color dots
		var dots_row := HBoxContainer.new()
		dots_row.add_theme_constant_override("separation", 5)
		var dot_btns: Array[Button] = []
		for ci in range(4):
			var dbtn := Button.new()
			dbtn.custom_minimum_size = Vector2(22, 22)
			dbtn.focus_mode = Control.FOCUS_NONE
			dbtn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
			var col_idx := ci
			var p_idx := i
			dbtn.pressed.connect(func() -> void:
				_color_indices[p_idx] = col_idx
				_refresh_rows()
			)
			dots_row.add_child(dbtn)
			dot_btns.append(dbtn)
		r.add_child(dots_row)
		_color_dot_groups.append(dot_btns)

		# Human / Bot toggle
		var tbtn := ClayUI.make_button("HUMAN", false, ClayUI.COL_ACCENT_DARK, Vector2(78, 34), 11)
		var p_idx_t := i
		tbtn.pressed.connect(func() -> void:
			_is_bot_flags[p_idx_t] = not _is_bot_flags[p_idx_t]
			_refresh_rows()
		)
		r.add_child(tbtn)
		_type_buttons.append(tbtn)

		# Bot Strategy dropdown
		var sopt := OptionButton.new()
		sopt.custom_minimum_size = Vector2(118, 34)
		_populate_strategy_option(sopt, i)
		var p_idx_s := i
		sopt.item_selected.connect(func(sel: int) -> void:
			_bot_strategy_ids[p_idx_s] = String(sopt.get_item_metadata(sel))
		)
		r.add_child(sopt)
		_strat_options.append(sopt)

		_row_panels.append(row_card)
		lvb.add_child(row_card)

	_error_label = ClayUI.make_label("", 12, "semibold", ClayUI.COL_DANGER)
	lvb.add_child(_error_label)

	# RIGHT CARD: Map & Mod Matrix + Launch Actions
	var right_card := PanelContainer.new()
	right_card.custom_minimum_size = Vector2(380, 0)
	right_card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color(0.985, 0.976, 0.96, 0.96), 22, ClayUI.COL_BORDER, 1, 22, 26, 24))
	columns.add_child(right_card)

	var rvb := VBoxContainer.new()
	rvb.add_theme_constant_override("separation", 12)
	right_card.add_child(rvb)

	rvb.add_child(ClayUI.make_label("World & Mod Matrix", 18, "bold", ClayUI.COL_TEXT_DARK))
	rvb.add_child(ClayUI.make_divider())

	rvb.add_child(ClayUI.make_label("ISLAND MAP", 11, "bold", ClayUI.COL_TEXT_MUTED))
	var map_row := HBoxContainer.new()
	map_row.add_theme_constant_override("separation", 8)
	var std_map_btn := ClayUI.make_button("Standard (19)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 36), 11)
	std_map_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	std_map_btn.pressed.connect(func() -> void:
		_selected_map_mode = "standard"
		_custom_map_board = null
		GameManager.loaded_custom_map_script = null
		GameManager.loaded_custom_map_path = ""
		board_3d.build_from_model(StandardMapGenerator.new().generate_board(), false)
		_custom_map_label.text = "Map: Standard Banana Island (19 Hex)"
		_refresh_summary()
	)
	var donut_btn := ClayUI.make_button("Donut Mod", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 36), 11)
	donut_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	donut_btn.pressed.connect(func() -> void:
		_load_map_mod_path("res://mods/donut_island_map.gd")
	)
	var browse_map_btn := ClayUI.make_button("Browse .gd", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 36), 11)
	browse_map_btn.pressed.connect(func() -> void:
		_open_mod_picker(func(path: String) -> void: _load_map_mod_path(path))
	)
	map_row.add_child(std_map_btn)
	map_row.add_child(donut_btn)
	map_row.add_child(browse_map_btn)
	rvb.add_child(map_row)

	_custom_map_label = ClayUI.make_label("Map: Standard Banana Island (19 Hex)", 11, "medium", ClayUI.COL_TEXT_MUTED)
	rvb.add_child(_custom_map_label)

	# Bot & Card Mod loaders
	var bot_mod_btn := ClayUI.make_button("Load Bot Strategy Mod (.gd / .pck)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 38), 12)
	bot_mod_btn.pressed.connect(func() -> void:
		_open_mod_picker(_load_bot_mod_path)
	)
	rvb.add_child(bot_mod_btn)
	_custom_bot_label = ClayUI.make_label("Built-in Bots ready: Greedy, Builder, Passive", 11, "medium", ClayUI.COL_TEXT_MUTED)
	rvb.add_child(_custom_bot_label)

	var card_mod_btn := ClayUI.make_button("Add Experiment Card Mod (.gd / .pck)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 38), 12)
	card_mod_btn.pressed.connect(func() -> void:
		_open_mod_picker(_load_card_mod_path)
	)
	rvb.add_child(card_mod_btn)
	_custom_card_label = ClayUI.make_label("Extra Card Mods: %d" % GameManager.loaded_custom_card_scripts.size(), 11, "medium", ClayUI.COL_TEXT_MUTED)
	rvb.add_child(_custom_card_label)

	rvb.add_child(ClayUI.make_divider())
	_summary_label = ClayUI.make_label("", 11, "semibold", ClayUI.COL_TEXT_MUTED)
	rvb.add_child(_summary_label)

	var sp_v := Control.new()
	sp_v.size_flags_vertical = Control.SIZE_EXPAND_FILL
	rvb.add_child(sp_v)

	var start_btn := ClayUI.make_button("Set Sail  →", true, ClayUI.COL_ACCENT_DARK, Vector2(0, 48), 15)
	start_btn.pressed.connect(_on_start_game)
	rvb.add_child(start_btn)

	var back_btn := ClayUI.make_button("Back to Main Menu", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 40), 12)
	back_btn.pressed.connect(func() -> void:
		SceneFlow.go_to_main_menu()
	)
	rvb.add_child(back_btn)

	ClayUI.animate_pop_in(outer)


func _populate_strategy_option(opt: OptionButton, player_idx: int) -> void:
	opt.clear()
	var items := [
		{"label": "Greedy Bot", "id": "greedy"},
		{"label": "Builder Bot", "id": "builder"},
		{"label": "Passive Bot", "id": "passive"},
	]
	for cid in GameManager.loaded_custom_bot_scripts.keys():
		items.append({"label": String(cid).get_file().get_basename(), "id": String(cid)})

	var sel_idx := 0
	for idx in range(items.size()):
		opt.add_item(items[idx]["label"])
		opt.set_item_metadata(idx, items[idx]["id"])
		if items[idx]["id"] == _bot_strategy_ids[player_idx]:
			sel_idx = idx
	opt.select(sel_idx)


func _refresh_rows() -> void:
	for i in range(4):
		var active := i < _player_count
		_row_panels[i].modulate.a = 1.0 if active else 0.38
		_name_inputs[i].editable = active
		_type_buttons[i].disabled = not active
		_type_buttons[i].text = "BOT" if _is_bot_flags[i] else "HUMAN"
		_strat_options[i].disabled = not active or not _is_bot_flags[i]
		_strat_options[i].visible = _is_bot_flags[i]

		var dots: Array = _color_dot_groups[i]
		for ci in range(4):
			var btn: Button = dots[ci]
			btn.disabled = not active
			var col := BananaEnums.player_pigment_color(BananaEnums.ALL_PLAYER_COLORS[ci])
			var is_sel := (_color_indices[i] == ci)
			var sb := StyleBoxFlat.new()
			sb.bg_color = col
			sb.corner_radius_top_left = 14
			sb.corner_radius_top_right = 14
			sb.corner_radius_bottom_right = 14
			sb.corner_radius_bottom_left = 14
			sb.border_color = ClayUI.COL_TEXT_DARK if is_sel else Color(1, 1, 1, 0.7)
			sb.border_width_left = 3 if is_sel else 1
			sb.border_width_top = 3 if is_sel else 1
			sb.border_width_right = 3 if is_sel else 1
			sb.border_width_bottom = 3 if is_sel else 1
			btn.add_theme_stylebox_override("normal", sb)
			btn.add_theme_stylebox_override("hover", sb)
			btn.add_theme_stylebox_override("pressed", sb)
			btn.add_theme_stylebox_override("disabled", sb)

	_refresh_summary()


func _refresh_summary() -> void:
	var bots := 0
	for i in range(_player_count):
		if _is_bot_flags[i]:
			bots += 1
	_summary_label.text = "PLAYERS: %d   •   BOTS: %d   •   MAP: %s" % [_player_count, bots, _selected_map_mode.to_upper()]


func _load_map_mod_path(path: String) -> void:
	if path.ends_with(".pck"):
		var pr := ModLoader.load_pck(path)
		_custom_map_label.text = "Mounted PCK: " + path.get_file() if pr["ok"] else String(pr["error"])
		return
	var res := ModLoader.load_map_mod(path)
	if res["ok"]:
		_selected_map_mode = String(res["name"])
		_custom_map_board = res["board"]
		GameManager.loaded_custom_map_script = res["script"]
		GameManager.loaded_custom_map_path = path
		board_3d.build_from_model(_custom_map_board, false)
		_custom_map_label.text = "Map: " + String(res["name"])
		_refresh_summary()
	else:
		_error_label.text = String(res["error"])


func _load_bot_mod_path(path: String) -> void:
	if path.ends_with(".pck"):
		ModLoader.load_pck(path)
		return
	var res := ModLoader.load_bot_mod(path)
	if res["ok"]:
		GameManager.loaded_custom_bot_scripts[String(res["id"])] = res["script"]
		for i in range(4):
			_populate_strategy_option(_strat_options[i], i)
		_custom_bot_label.text = "Loaded Bot Mod: " + String(res["name"])
	else:
		_error_label.text = String(res["error"])


func _load_card_mod_path(path: String) -> void:
	if path.ends_with(".pck"):
		ModLoader.load_pck(path)
		return
	var res := ModLoader.load_card_mod(path, null)
	if res["ok"]:
		GameManager.loaded_custom_card_scripts.append(res["script"])
		_custom_card_label.text = "Extra Card Mods: %d (latest: %s)" % [GameManager.loaded_custom_card_scripts.size(), String(res["name"])]
	else:
		_error_label.text = String(res["error"])


func _open_mod_picker(on_picked: Callable) -> void:
	var fd := FileDialog.new()
	fd.access = FileDialog.ACCESS_FILESYSTEM
	fd.file_mode = FileDialog.FILE_MODE_OPEN_FILE
	fd.filters = PackedStringArray(["*.gd ; GDScript Mod", "*.pck ; Godot Pack"])
	fd.use_native_dialog = true
	fd.file_selected.connect(func(path: String) -> void:
		on_picked.call(path)
		fd.queue_free()
	)
	fd.canceled.connect(fd.queue_free)
	ui_layer.add_child(fd)
	fd.popup_centered_ratio(0.6)


func _on_start_game() -> void:
	var seen_names := {}
	var seen_colors := {}
	var players: Array[PlayerData] = []

	for i in range(_player_count):
		var nm := _name_inputs[i].text.strip_edges()
		if nm.is_empty():
			_error_label.text = "Player %d must have a name." % (i + 1)
			return
		if seen_names.has(nm.to_lower()):
			_error_label.text = "Duplicate player name: '%s'." % nm
			return
		seen_names[nm.to_lower()] = true

		var col := BananaEnums.ALL_PLAYER_COLORS[_color_indices[i]]
		if seen_colors.has(col):
			_error_label.text = "Each player must choose a unique color."
			return
		seen_colors[col] = true

		players.append(PlayerData.new(nm, col, _is_bot_flags[i], _bot_strategy_ids[i]))

	_error_label.text = ""
	var board_to_use: BoardModel = null
	if _custom_map_board != null and GameManager.loaded_custom_map_script != null:
		board_to_use = GameManager.loaded_custom_map_script.new().generate_board()
	GameManager.start_new_game(players, board_to_use)
	SceneFlow.go_to_game()

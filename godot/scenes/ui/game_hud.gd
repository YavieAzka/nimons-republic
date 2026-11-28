class_name GameHUD
extends Control
## Minimalist Floating Porcelain-Clay HUD layered over the full-bleed 3D Studio Clay Board.
## Features: Top-left Turn/Phase/Timer/Lens pill, Top-right Hover-to-Illuminate Player Roster +
## collapsible Bank & Activity Log drawers, and Bottom-center Resource Dock + Action Bar.

var _world: Node3D = null

# Top-left nodes
var _active_dot: Panel
var _active_player_lbl: Label
var _phase_lbl: Label
var _timer_lbl: Label
var _lens_btn: Button
var _instruction_lbl: Label
var _hover_tooltip_panel: PanelContainer
var _hover_tooltip_lbl: Label

# Top-right nodes
var _roster_box: VBoxContainer
var _bank_drawer: PanelContainer
var _bank_count_labels: Dictionary = {} # ResourceType -> Label
var _bank_deck_lbl: Label
var _log_drawer: PanelContainer
var _log_list: VBoxContainer

# Bottom-center nodes
var _res_count_labels: Dictionary = {} # ResourceType -> Label
var _roll_btn: Button
var _manual_btn: Button
var _road_btn: Button
var _watch_btn: Button
var _lab_btn: Button
var _trade_btn: Button
var _cards_btn: Button
var _end_turn_btn: Button
var _bot_lock_banner: PanelContainer
var _bot_lock_lbl: Label

var _log_entries_count: int = 0
var _hover_saved_lens_enabled: bool = false


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_build_layout()
	_connect_events()
	refresh_all()


func _exit_tree() -> void:
	_disconnect_events()


func bind_world(world_node: Node3D) -> void:
	_world = world_node
	if _world != null and _world.has_node("Board3D"):
		var b3d: Board3D = _world.get_node("Board3D")
		b3d.piece_hover_changed.connect(_on_board_hover_changed)
		b3d.click_action_feedback.connect(_on_click_feedback)
	refresh_all()


func _build_layout() -> void:
	var margin := MarginContainer.new()
	margin.set_anchors_preset(Control.PRESET_FULL_RECT)
	margin.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margin.add_theme_constant_override("margin_left", 22)
	margin.add_theme_constant_override("margin_right", 22)
	margin.add_theme_constant_override("margin_top", 18)
	margin.add_theme_constant_override("margin_bottom", 18)
	add_child(margin)

	var root_box := Control.new()
	root_box.set_anchors_preset(Control.PRESET_FULL_RECT)
	root_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margin.add_child(root_box)

	_build_top_left(root_box)
	_build_top_right(root_box)
	_build_bottom_dock(root_box)


# ==============================================================================
# TOP-LEFT: TURN PILL, PHASE, TIMER, OWNERSHIP LENS, & INSTRUCTION BANNER
# ==============================================================================

func _build_top_left(parent: Control) -> void:
	var col := VBoxContainer.new()
	col.set_anchors_preset(Control.PRESET_TOP_LEFT)
	col.mouse_filter = Control.MOUSE_FILTER_IGNORE
	col.add_theme_constant_override("separation", 8)
	parent.add_child(col)

	var pill := PanelContainer.new()
	pill.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 18, ClayUI.COL_BORDER, 1, 14, 16, 10))
	col.add_child(pill)

	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	pill.add_child(row)

	_active_dot = ClayUI.make_color_dot(ClayUI.COL_TEXT_MUTED, 14)
	row.add_child(_active_dot)

	var title_col := VBoxContainer.new()
	title_col.add_theme_constant_override("separation", 1)
	_active_player_lbl = ClayUI.make_label("Player", 15, "bold", ClayUI.COL_TEXT_DARK)
	_phase_lbl = ClayUI.make_label("SETUP", 11, "semibold", ClayUI.COL_TEXT_MUTED)
	title_col.add_child(_active_player_lbl)
	title_col.add_child(_phase_lbl)
	row.add_child(title_col)

	row.add_child(ClayUI.make_divider(true))

	_timer_lbl = ClayUI.make_label("01:30", 16, "bold", ClayUI.COL_TEXT_DARK)
	_timer_lbl.custom_minimum_size = Vector2(54, 0)
	_timer_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	row.add_child(_timer_lbl)

	row.add_child(ClayUI.make_divider(true))

	_lens_btn = ClayUI.make_button("Colors [Tab]", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 34), 12)
	_lens_btn.tooltip_text = "Toggle Ownership Color Lens (or hold Tab) to inspect player colors on the monochrome board."
	_lens_btn.pressed.connect(func() -> void:
		if _world != null and _world.has_method("toggle_ownership_lens_button"):
			_world.toggle_ownership_lens_button()
	)
	row.add_child(_lens_btn)

	var cam_btn := ClayUI.make_button("Reset View", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 34), 12)
	cam_btn.pressed.connect(func() -> void:
		if _world != null and _world.has_node("CameraRig"):
			_world.get_node("CameraRig").reset_view()
	)
	row.add_child(cam_btn)

	var settings_btn := ClayUI.make_button("Menu", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 34), 12)
	settings_btn.pressed.connect(func() -> void:
		if _world != null and _world.modal_manager != null:
			_world.modal_manager.show_settings_dialog()
	)
	row.add_child(settings_btn)

	# Sleek instruction bar below Turn pill
	var instr_panel := PanelContainer.new()
	instr_panel.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color(0.98, 0.97, 0.95, 0.92), 12, ClayUI.COL_BORDER, 1, 8, 14, 7))
	_instruction_lbl = ClayUI.make_label("Preparing island...", 12, "medium", ClayUI.COL_TEXT_MUTED)
	instr_panel.add_child(_instruction_lbl)
	col.add_child(instr_panel)

	# 3D piece hover pill (appears only when hovering board elements)
	_hover_tooltip_panel = PanelContainer.new()
	_hover_tooltip_panel.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_ACCENT_DARK, 10, ClayUI.COL_ACCENT_DARK, 0, 6, 12, 5))
	_hover_tooltip_lbl = ClayUI.make_label("", 12, "semibold", ClayUI.COL_SURFACE)
	_hover_tooltip_panel.add_child(_hover_tooltip_lbl)
	_hover_tooltip_panel.visible = false
	col.add_child(_hover_tooltip_panel)


# ==============================================================================
# TOP-RIGHT: HOVER-TO-ILLUMINATE PLAYER ROSTER + COLLAPSIBLE BANK & LOG DRAWERS
# ==============================================================================

func _build_top_right(parent: Control) -> void:
	var col := VBoxContainer.new()
	col.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	col.offset_left = -286
	col.offset_right = 0
	col.custom_minimum_size = Vector2(286, 0)
	col.mouse_filter = Control.MOUSE_FILTER_IGNORE
	col.add_theme_constant_override("separation", 8)
	parent.add_child(col)

	_roster_box = VBoxContainer.new()
	_roster_box.add_theme_constant_override("separation", 6)
	_roster_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	col.add_child(_roster_box)

	# Toggle row for Bank & Activity Log drawers
	var toggles := HBoxContainer.new()
	toggles.alignment = BoxContainer.ALIGNMENT_END
	toggles.add_theme_constant_override("separation", 6)
	col.add_child(toggles)

	var bank_btn := ClayUI.make_button("Bank Stock", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 32), 11)
	bank_btn.pressed.connect(func() -> void:
		_bank_drawer.visible = not _bank_drawer.visible
	)
	toggles.add_child(bank_btn)

	var log_btn := ClayUI.make_button("Activity Log", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 32), 11)
	log_btn.pressed.connect(func() -> void:
		_log_drawer.visible = not _log_drawer.visible
	)
	toggles.add_child(log_btn)

	# Collapsible Bank Stock Drawer
	_bank_drawer = PanelContainer.new()
	_bank_drawer.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 14, ClayUI.COL_BORDER, 1, 10, 12, 10))
	_bank_drawer.visible = false
	col.add_child(_bank_drawer)

	var bank_vb := VBoxContainer.new()
	bank_vb.add_theme_constant_override("separation", 6)
	_bank_drawer.add_child(bank_vb)
	bank_vb.add_child(ClayUI.make_label("BANK & DECK STOCK", 10, "bold", ClayUI.COL_TEXT_MUTED))

	var grid := GridContainer.new()
	grid.columns = 3
	grid.add_theme_constant_override("h_separation", 6)
	grid.add_theme_constant_override("v_separation", 6)
	bank_vb.add_child(grid)

	for res in BananaEnums.ALL_RESOURCES:
		var chip := ClayUI.make_resource_badge(res, 19, true)
		chip.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		_bank_count_labels[res] = chip.find_child("CountLabel", true, false)
		grid.add_child(chip)

	var deck_card := PanelContainer.new()
	deck_card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 12, ClayUI.COL_BORDER, 1, 0, 8, 4))
	var dvb := VBoxContainer.new()
	dvb.alignment = BoxContainer.ALIGNMENT_CENTER
	dvb.add_theme_constant_override("separation", 2)
	var dtitle := ClayUI.make_label("CARDS", 10, "semibold", ClayUI.COL_TEXT_MUTED)
	dtitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_bank_deck_lbl = ClayUI.make_label("25", 15, "bold", ClayUI.COL_TEXT_DARK)
	_bank_deck_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	dvb.add_child(dtitle)
	dvb.add_child(_bank_deck_lbl)
	deck_card.add_child(dvb)
	grid.add_child(deck_card)

	# Collapsible Activity Log Drawer
	_log_drawer = PanelContainer.new()
	_log_drawer.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 14, ClayUI.COL_BORDER, 1, 10, 12, 10))
	_log_drawer.visible = true
	col.add_child(_log_drawer)

	var log_vb := VBoxContainer.new()
	log_vb.add_theme_constant_override("separation", 6)
	_log_drawer.add_child(log_vb)
	log_vb.add_child(ClayUI.make_label("ACTIVITY LOG", 10, "bold", ClayUI.COL_TEXT_MUTED))

	var scroll := ScrollPaneHelper.create_scroll(150)
	_log_list = VBoxContainer.new()
	_log_list.add_theme_constant_override("separation", 4)
	_log_list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(_log_list)
	log_vb.add_child(scroll)


# ==============================================================================
# BOTTOM-CENTER: RESOURCE HAND DOCK + CONTEXTUAL ACTION BAR
# ==============================================================================

func _build_bottom_dock(parent: Control) -> void:
	var anchor := VBoxContainer.new()
	anchor.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	anchor.grow_horizontal = Control.GROW_DIRECTION_BOTH
	anchor.grow_vertical = Control.GROW_DIRECTION_BEGIN
	anchor.offset_top = -110
	anchor.offset_bottom = 0
	anchor.alignment = BoxContainer.ALIGNMENT_END
	anchor.mouse_filter = Control.MOUSE_FILTER_IGNORE
	anchor.add_theme_constant_override("separation", 6)
	parent.add_child(anchor)

	# Bot turn lock notice
	_bot_lock_banner = PanelContainer.new()
	_bot_lock_banner.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	_bot_lock_banner.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_ACCENT_DARK, 12, ClayUI.COL_ACCENT_DARK, 0, 8, 16, 6))
	_bot_lock_lbl = ClayUI.make_label("Bot is thinking...", 12, "semibold", ClayUI.COL_SURFACE)
	_bot_lock_banner.add_child(_bot_lock_lbl)
	_bot_lock_banner.visible = false
	anchor.add_child(_bot_lock_banner)

	var dock := PanelContainer.new()
	dock.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 20, ClayUI.COL_BORDER, 1, 18, 16, 12))
	anchor.add_child(dock)

	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 10)
	dock.add_child(row)

	# 5 Resource Hand Cards
	var res_row := HBoxContainer.new()
	res_row.add_theme_constant_override("separation", 6)
	for res in BananaEnums.ALL_RESOURCES:
		var badge := ClayUI.make_resource_badge(res, 0, false)
		badge.custom_minimum_size = Vector2(76, 52)
		_res_count_labels[res] = badge.find_child("CountLabel", true, false)
		res_row.add_child(badge)
	row.add_child(res_row)

	row.add_child(ClayUI.make_divider(true))

	# Action Buttons
	var act_row := HBoxContainer.new()
	act_row.add_theme_constant_override("separation", 6)
	row.add_child(act_row)

	_roll_btn = ClayUI.make_button("Roll Dice", true, ClayUI.COL_ACCENT_DARK, Vector2(96, 48), 13)
	_roll_btn.pressed.connect(_on_roll_pressed)
	act_row.add_child(_roll_btn)

	_manual_btn = ClayUI.make_button("Manual", false, ClayUI.COL_ACCENT_DARK, Vector2(68, 48), 12)
	_manual_btn.tooltip_text = "Set custom dice values (1-6) for testing or demo."
	_manual_btn.pressed.connect(func() -> void:
		if _world != null and _world.modal_manager != null:
			_world.modal_manager.show_manual_dice_dialog()
	)
	act_row.add_child(_manual_btn)

	_road_btn = ClayUI.make_button("Pipe", false, ClayUI.COL_ACCENT_DARK, Vector2(68, 48), 12)
	_road_btn.tooltip_text = "Build Transport Pipe — Cost: 1 Wood, 1 Brick"
	_road_btn.pressed.connect(func() -> void:
		if _world != null:
			_world.request_build_mode(Board3D.ClickMode.PLACE_ROAD)
			set_status_hint("Click any highlighted edge to build a Transport Pipe (Esc to cancel).")
	)
	act_row.add_child(_road_btn)

	_watch_btn = ClayUI.make_button("Watch", false, ClayUI.COL_ACCENT_DARK, Vector2(72, 48), 12)
	_watch_btn.tooltip_text = "Build Watchtower (1 VP) — Cost: 1 Wood, 1 Brick, 1 Wheat, 1 Banana"
	_watch_btn.pressed.connect(func() -> void:
		if _world != null:
			_world.request_build_mode(Board3D.ClickMode.PLACE_WATCHTOWER)
			set_status_hint("Click any highlighted vertex to place a Watchtower (Esc to cancel).")
	)
	act_row.add_child(_watch_btn)

	_lab_btn = ClayUI.make_button("Lab", false, ClayUI.COL_ACCENT_DARK, Vector2(64, 48), 12)
	_lab_btn.tooltip_text = "Upgrade Watchtower to Laboratory (2 VP) — Cost: 3 Ore, 2 Wheat"
	_lab_btn.pressed.connect(func() -> void:
		if _world != null:
			_world.request_build_mode(Board3D.ClickMode.UPGRADE_LAB)
			set_status_hint("Click one of your highlighted Watchtowers to upgrade to a Laboratory (Esc to cancel).")
	)
	act_row.add_child(_lab_btn)

	_trade_btn = ClayUI.make_button("Trade", false, ClayUI.COL_ACCENT_DARK, Vector2(72, 48), 12)
	_trade_btn.tooltip_text = "Trade resources with other players or Harbors / Bank."
	_trade_btn.pressed.connect(func() -> void:
		if _world != null and _world.modal_manager != null:
			_world.modal_manager.show_trade_dialog()
	)
	act_row.add_child(_trade_btn)

	_cards_btn = ClayUI.make_button("Cards", false, ClayUI.COL_ACCENT_DARK, Vector2(72, 48), 12)
	_cards_btn.tooltip_text = "View your Experiment Cards or buy one (1 Ore, 1 Wheat, 1 Banana)."
	_cards_btn.pressed.connect(func() -> void:
		if _world != null and _world.modal_manager != null:
			_world.modal_manager.show_card_dialog()
	)
	act_row.add_child(_cards_btn)

	_end_turn_btn = ClayUI.make_button("End Turn", true, Color("#4D463F"), Vector2(90, 48), 12)
	_end_turn_btn.pressed.connect(_on_end_turn_pressed)
	act_row.add_child(_end_turn_btn)


# ==============================================================================
# STATE REFRESH & EVENT HANDLERS
# ==============================================================================

func refresh_all() -> void:
	var session := GameManager.session
	if session == null:
		return

	var active := session.get_current_player()
	if active != null:
		var pigment := BananaEnums.player_pigment_color(active.color)
		var dot_sb := _active_dot.get_theme_stylebox("panel") as StyleBoxFlat
		if dot_sb != null:
			dot_sb.bg_color = pigment
		_active_player_lbl.text = "%s%s" % [active.player_name, " (Bot)" if active.is_bot else ""]
		_phase_lbl.text = "%s  •  Turn %d" % [session.get_phase_label(), session.turn_number]

		# Update bottom resource HUD
		for res in BananaEnums.ALL_RESOURCES:
			var lbl: Label = _res_count_labels.get(res)
			if lbl != null:
				lbl.text = str(active.get_resource_count(res))

		# Update action buttons
		var is_human: bool = not active.is_bot and not session.is_game_over()
		var can_roll := is_human and (
			(session.current_phase == BananaEnums.TurnPhase.SETUP and session.setup_step == BananaEnums.SetupStep.DETERMINE_ORDER)
			or (session.current_phase == BananaEnums.TurnPhase.ROLL and not session.has_rolled_this_turn)
		)
		var in_trade_build := is_human and session.current_phase == BananaEnums.TurnPhase.TRADE_BUILD
		var must_place_free_roads := in_trade_build and session.free_roads_remaining > 0

		_roll_btn.disabled = not can_roll
		_manual_btn.disabled = not can_roll
		_road_btn.disabled = not (in_trade_build and session.build_manager.can_build_road(active, session.free_roads_remaining > 0, session.debug_free_build))
		_watch_btn.disabled = not (in_trade_build and not must_place_free_roads and session.build_manager.can_build_watchtower(active, false, session.debug_free_build))
		_lab_btn.disabled = not (in_trade_build and not must_place_free_roads and session.build_manager.can_upgrade_laboratory(active, session.debug_free_build))
		_trade_btn.disabled = not (in_trade_build and not must_place_free_roads)
		_cards_btn.disabled = not (in_trade_build and not must_place_free_roads)
		_end_turn_btn.disabled = not (in_trade_build and not must_place_free_roads)

		_bot_lock_banner.visible = active.is_bot and not session.is_game_over()
		if active.is_bot:
			_bot_lock_lbl.text = "%s (%s) is thinking..." % [active.player_name, active.bot_strategy_id.capitalize()]

	# Update timer
	_update_timer_display(session.timer_seconds_left)

	# Update bank stock
	for res in BananaEnums.ALL_RESOURCES:
		var blbl: Label = _bank_count_labels.get(res)
		if blbl != null:
			blbl.text = str(session.economy.get_stock(res))
	if _bank_deck_lbl != null:
		_bank_deck_lbl.text = str(session.deck.size())

	# Rebuild roster cards with Hover-to-Illuminate bindings
	_rebuild_roster(session, active)


func _rebuild_roster(session: GameSession, active: PlayerData) -> void:
	for child in _roster_box.get_children():
		child.queue_free()

	for p in session.players:
		var is_active := (active != null and p.player_name == active.player_name)
		var pigment := BananaEnums.player_pigment_color(p.color)
		var card := PanelContainer.new()
		card.mouse_filter = Control.MOUSE_FILTER_STOP
		card.add_theme_stylebox_override(
			"panel",
			ClayUI.make_panel_style(
				ClayUI.COL_SURFACE,
				14,
				pigment if is_active else ClayUI.COL_BORDER,
				2 if is_active else 1,
				10 if is_active else 6,
				12,
				8
			)
		)

		# Hover-to-Illuminate player's buildings & pipes on the white clay 3D board!
		card.mouse_entered.connect(func() -> void:
			_hover_saved_lens_enabled = GameManager.is_ownership_lens_enabled()
			GameManager.set_ownership_lens(true, p.player_name)
		)
		card.mouse_exited.connect(func() -> void:
			GameManager.set_ownership_lens(_hover_saved_lens_enabled, "")
		)

		var vb := VBoxContainer.new()
		vb.add_theme_constant_override("separation", 4)
		card.add_child(vb)

		var top := HBoxContainer.new()
		top.add_theme_constant_override("separation", 8)
		top.add_child(ClayUI.make_color_dot(pigment, 11))
		var name_lbl := ClayUI.make_label(p.player_name + (" [BOT]" if p.is_bot else ""), 13, "bold" if is_active else "semibold", ClayUI.COL_TEXT_DARK)
		name_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		top.add_child(name_lbl)

		var vp_lbl := ClayUI.make_label("%d VP" % p.get_public_vp(), 12, "bold", pigment if is_active else ClayUI.COL_TEXT_DARK)
		top.add_child(vp_lbl)
		vb.add_child(top)

		var badges := ""
		if p.has_longest_road:
			badges += "  • Road+"
		if p.has_largest_army:
			badges += "  • Army+"
		var stats_text := "Res %d  •  Cards %d  •  Knights %d  •  Road %d%s" % [
			p.get_total_resources(),
			p.hand_cards.size(),
			p.knights_played,
			p.longest_road_length,
			badges,
		]
		vb.add_child(ClayUI.make_label(stats_text, 10, "medium", ClayUI.COL_TEXT_MUTED))

		_roster_box.add_child(card)


func set_status_hint(text: String) -> void:
	if not text.is_empty():
		_instruction_lbl.text = text


func add_log_entry(message: String, category: String = "info") -> void:
	var col := ClayUI.COL_TEXT_DARK
	match category:
		"warning", "robber":
			col = ClayUI.COL_DANGER
		"trade":
			col = ClayUI.COL_SUCCESS
		"achievement", "victory":
			col = Color("#B58017")
		"system":
			col = ClayUI.COL_TEXT_MUTED

	var lbl := ClayUI.make_label("• " + message, 11, "medium", col)
	lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_log_list.add_child(lbl)
	_log_list.move_child(lbl, 0)
	_log_entries_count += 1
	if _log_entries_count > 40:
		var last := _log_list.get_child(_log_list.get_child_count() - 1)
		last.queue_free()
		_log_entries_count -= 1


func _update_timer_display(seconds_left: int) -> void:
	var mins := int(seconds_left / 60)
	var secs := seconds_left % 60
	_timer_lbl.text = "%02d:%02d" % [mins, secs]
	_timer_lbl.add_theme_color_override("font_color", ClayUI.COL_DANGER if seconds_left <= 15 else ClayUI.COL_TEXT_DARK)


func _on_roll_pressed() -> void:
	var session := GameManager.session
	if session == null:
		return
	var res := session.roll_dice()
	if not res["ok"]:
		set_status_hint(String(res.get("error", "")))


func _on_end_turn_pressed() -> void:
	var session := GameManager.session
	if session == null:
		return
	var res := session.end_turn(session.get_current_player())
	if not res["ok"]:
		set_status_hint(String(res.get("error", "")))


func _on_board_hover_changed(tooltip_text: String) -> void:
	_hover_tooltip_panel.visible = not tooltip_text.is_empty()
	_hover_tooltip_lbl.text = tooltip_text


func _on_click_feedback(message: String, _is_error: bool) -> void:
	set_status_hint(message)


func _connect_events() -> void:
	EventBus.turn_started.connect(_on_turn_started)
	EventBus.phase_changed.connect(_on_phase_changed)
	EventBus.timer_tick.connect(_update_timer_display)
	EventBus.activity_logged.connect(add_log_entry)
	EventBus.state_refreshed.connect(refresh_all)
	EventBus.dice_rolled.connect(_on_dice_rolled)
	EventBus.production_resolved.connect(_on_production_resolved)
	EventBus.ownership_lens_changed.connect(_on_lens_changed)


func _disconnect_events() -> void:
	if EventBus.turn_started.is_connected(_on_turn_started):
		EventBus.turn_started.disconnect(_on_turn_started)
	if EventBus.phase_changed.is_connected(_on_phase_changed):
		EventBus.phase_changed.disconnect(_on_phase_changed)
	if EventBus.timer_tick.is_connected(_update_timer_display):
		EventBus.timer_tick.disconnect(_update_timer_display)
	if EventBus.activity_logged.is_connected(add_log_entry):
		EventBus.activity_logged.disconnect(add_log_entry)
	if EventBus.state_refreshed.is_connected(refresh_all):
		EventBus.state_refreshed.disconnect(refresh_all)
	if EventBus.dice_rolled.is_connected(_on_dice_rolled):
		EventBus.dice_rolled.disconnect(_on_dice_rolled)
	if EventBus.production_resolved.is_connected(_on_production_resolved):
		EventBus.production_resolved.disconnect(_on_production_resolved)
	if EventBus.ownership_lens_changed.is_connected(_on_lens_changed):
		EventBus.ownership_lens_changed.disconnect(_on_lens_changed)


func _on_turn_started(_player_name: String, instruction: String) -> void:
	_instruction_lbl.text = instruction
	refresh_all()


func _on_phase_changed(_phase: String) -> void:
	var session := GameManager.session
	if session != null:
		match session.current_phase:
			BananaEnums.TurnPhase.ROBBER_DISCARD:
				_instruction_lbl.text = "Dice 7! Players with more than 7 cards must discard half."
			BananaEnums.TurnPhase.ROBBER_MOVE:
				_instruction_lbl.text = "Click a highlighted terrain tile to relocate the Purple Nimon."
			BananaEnums.TurnPhase.ROBBER_STEAL:
				_instruction_lbl.text = "Select an adjacent opponent to steal 1 random resource card."
			BananaEnums.TurnPhase.TRADE_BUILD:
				if session.free_roads_remaining > 0:
					_instruction_lbl.text = "Road Building: Place %d free Transport Pipe(s) on the board." % session.free_roads_remaining
				else:
					_instruction_lbl.text = "Build structures, trade resources, play a card, or end your turn."
	refresh_all()


func _on_dice_rolled(_pname: String, _d1: int, _d2: int, _total: int, _is_setup: bool) -> void:
	refresh_all()


func _on_production_resolved(payload: Dictionary) -> void:
	var dist: Dictionary = payload.get("distribution", {})
	for pname in dist.keys():
		var pmap: Dictionary = dist[pname]
		var parts: Array[String] = []
		for res in pmap.keys():
			parts.append("+%d %s" % [int(pmap[res]), BananaEnums.resource_display_name(int(res))])
		if not parts.is_empty():
			add_log_entry("%s received %s." % [String(pname), ", ".join(parts)], "info")
	refresh_all()


func _on_lens_changed(enabled: bool, _focus: String) -> void:
	_lens_btn.text = "Colors ON" if enabled else "Colors [Tab]"


class ScrollPaneHelper:
	static func create_scroll(min_h: int) -> ScrollContainer:
		var sc := ScrollContainer.new()
		sc.custom_minimum_size = Vector2(0, min_h)
		sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
		return sc

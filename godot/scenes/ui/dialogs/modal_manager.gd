class_name ModalManager
extends Control
## Unified modal overlay & toast orchestrator for GameWorld.
## Handles Turn Handover, Manual Dice, Dice-7 Discard Queue, Mandatory Steal,
## Experiment Cards, Domestic/Maritime Trade Flow, Settings/Save/Load/ModLoader, and Victory Reveal.

var _world: Node3D = null
var _modal_host: Control
var _toast_host: VBoxContainer


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE

	_modal_host = Control.new()
	_modal_host.set_anchors_preset(Control.PRESET_FULL_RECT)
	_modal_host.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_modal_host)

	_toast_host = VBoxContainer.new()
	_toast_host.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_toast_host.grow_horizontal = Control.GROW_DIRECTION_BOTH
	_toast_host.offset_top = 18
	_toast_host.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_toast_host.add_theme_constant_override("separation", 8)
	add_child(_toast_host)

	EventBus.longest_road_changed.connect(_on_longest_road_changed)
	EventBus.largest_army_changed.connect(_on_largest_army_changed)


func _exit_tree() -> void:
	if EventBus.longest_road_changed.is_connected(_on_longest_road_changed):
		EventBus.longest_road_changed.disconnect(_on_longest_road_changed)
	if EventBus.largest_army_changed.is_connected(_on_largest_army_changed):
		EventBus.largest_army_changed.disconnect(_on_largest_army_changed)


func bind_world(world_node: Node3D) -> void:
	_world = world_node


# ==============================================================================
# TOAST NOTIFICATIONS (Non-blocking Porcelain Cards)
# ==============================================================================

func show_toast(title: String, subtitle: String, accent: Color = ClayUI.COL_ACCENT_DARK, duration: float = 3.0) -> void:
	var card := PanelContainer.new()
	card.custom_minimum_size = Vector2(360, 0)
	card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 14, accent, 2, 12, 16, 10))
	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 2)
	vb.add_child(ClayUI.make_label(title, 13, "bold", ClayUI.COL_TEXT_DARK))
	if not subtitle.is_empty():
		var sub := ClayUI.make_label(subtitle, 11, "medium", ClayUI.COL_TEXT_MUTED)
		sub.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		vb.add_child(sub)
	card.add_child(vb)
	_toast_host.add_child(card)
	ClayUI.animate_pop_in(card)

	var tw := create_tween()
	tw.tween_interval(duration)
	tw.tween_property(card, "modulate:a", 0.0, 0.25)
	tw.tween_callback(card.queue_free)


func _on_longest_road_changed(holder: String, length: int) -> void:
	if not holder.is_empty():
		show_toast("Longest Road Claimed (+2 VP)", "%s now holds Longest Road with %d continuous pipes." % [holder, length], Color("#DFA832"), 3.6)


func _on_largest_army_changed(holder: String, knights: int) -> void:
	if not holder.is_empty():
		show_toast("Largest Army Claimed (+2 VP)", "%s now holds Largest Army with %d Knights played." % [holder, knights], BananaEnums.robber_pigment_color(), 3.6)


# ==============================================================================
# 1. HOT-SEAT TURN HANDOVER CURTAIN
# ==============================================================================

func show_turn_handover(next_player: PlayerData, on_ready: Callable, subtitle: String = "Pass the device to the next player.") -> void:
	GameManager.pause_turn_timer()
	var pigment := BananaEnums.player_pigment_color(next_player.color)
	var overlay := _create_modal_shell(440, 0, true)
	var vb: VBoxContainer = overlay.get_meta("body")
	vb.alignment = BoxContainer.ALIGNMENT_CENTER

	var dot_row := HBoxContainer.new()
	dot_row.alignment = BoxContainer.ALIGNMENT_CENTER
	dot_row.add_child(ClayUI.make_color_dot(pigment, 20))
	vb.add_child(dot_row)

	var title := ClayUI.make_label("%s's Turn" % next_player.player_name, 24, "bold", ClayUI.COL_TEXT_DARK)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(title)

	var sub := ClayUI.make_label(subtitle, 13, "medium", ClayUI.COL_TEXT_MUTED)
	sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	sub.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	vb.add_child(sub)

	var btn := ClayUI.make_button("I Am Ready — Continue", true, pigment, Vector2(240, 44), 14)
	btn.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	btn.pressed.connect(func() -> void:
		overlay.queue_free()
		GameManager.resume_turn_timer()
		if on_ready.is_valid():
			on_ready.call()
	)
	vb.add_child(btn)


# ==============================================================================
# 2. MANUAL DICE DIALOG (Setup-aware — fixes Java ManualDiceDialog bug!)
# ==============================================================================

func show_manual_dice_dialog() -> void:
	var session := GameManager.session
	if session == null:
		return
	var overlay := _create_modal_shell(380, 0, false)
	var vb: VBoxContainer = overlay.get_meta("body")

	vb.add_child(ClayUI.make_label("Manual Dice Roll", 18, "bold", ClayUI.COL_TEXT_DARK))
	vb.add_child(ClayUI.make_label("Choose values 1–6 for each die (works in Setup & Normal turns).", 12, "regular", ClayUI.COL_TEXT_MUTED))

	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 14)
	var d1_spin := SpinBox.new()
	d1_spin.min_value = 1
	d1_spin.max_value = 6
	d1_spin.value = 3
	var d2_spin := SpinBox.new()
	d2_spin.min_value = 1
	d2_spin.max_value = 6
	d2_spin.value = 4
	row.add_child(ClayUI.make_label("Die 1:", 13, "semibold"))
	row.add_child(d1_spin)
	row.add_child(ClayUI.make_label("Die 2:", 13, "semibold"))
	row.add_child(d2_spin)
	vb.add_child(row)

	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_END
	footer.add_theme_constant_override("separation", 8)
	var cancel := ClayUI.make_button("Cancel", false, ClayUI.COL_ACCENT_DARK, Vector2(90, 38), 12)
	cancel.pressed.connect(overlay.queue_free)
	var ok := ClayUI.make_button("Roll", true, ClayUI.COL_ACCENT_DARK, Vector2(96, 38), 13)
	ok.pressed.connect(func() -> void:
		var d1 := int(d1_spin.value)
		var d2 := int(d2_spin.value)
		overlay.queue_free()
		session.roll_dice(d1, d2)
	)
	footer.add_child(cancel)
	footer.add_child(ok)
	vb.add_child(footer)


# ==============================================================================
# 3. DICE-7 DISCARD QUEUE (Sequential for Human Players; Bots Auto-Discard)
# ==============================================================================

func process_human_discards() -> void:
	var session := GameManager.session
	if session == null or session.current_phase != BananaEnums.TurnPhase.ROBBER_DISCARD:
		return

	var next_human: PlayerData = null
	for pname in session.pending_discards.keys():
		var p := session.get_player_by_name(String(pname))
		if p != null and not p.is_bot:
			next_human = p
			break

	if next_human == null:
		return # Remaining discards belong to bots (handled by BotController)

	var required: int = int(session.pending_discards[next_human.player_name])
	_show_single_discard_modal(next_human, required)


func _show_single_discard_modal(player: PlayerData, required: int) -> void:
	var session := GameManager.session
	var discard_map: Dictionary = {}
	for res in BananaEnums.ALL_RESOURCES:
		discard_map[res] = 0

	var overlay := _create_modal_shell(660, 0, true)
	var vb: VBoxContainer = overlay.get_meta("body")

	vb.add_child(ClayUI.make_label("Hand Limit Exceeded — %s" % player.player_name, 19, "bold", ClayUI.COL_TEXT_DARK))
	var counter_lbl := ClayUI.make_label("Select exactly %d cards to discard (0 / %d selected)." % [required, required], 13, "semibold", ClayUI.COL_DANGER)
	vb.add_child(counter_lbl)

	var val_labels: Dictionary = {}
	var confirm_btn: Button

	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	vb.add_child(row)

	var update_state := func() -> void:
		var total := 0
		for r in BananaEnums.ALL_RESOURCES:
			var v := int(discard_map[r])
			total += v
			val_labels[r].text = str(v)
		counter_lbl.text = "Select exactly %d cards to discard (%d / %d selected)." % [required, total, required]
		counter_lbl.add_theme_color_override("font_color", ClayUI.COL_SUCCESS if total == required else ClayUI.COL_DANGER)
		confirm_btn.disabled = (total != required)

	for res in BananaEnums.ALL_RESOURCES:
		var card := PanelContainer.new()
		card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 12, ClayUI.COL_BORDER, 1, 0, 8, 8))
		var cvb := VBoxContainer.new()
		cvb.alignment = BoxContainer.ALIGNMENT_CENTER
		cvb.add_theme_constant_override("separation", 4)
		card.add_child(cvb)

		var nm := ClayUI.make_label(BananaEnums.resource_display_name(res), 11, "bold", ClayUI.COL_TEXT_DARK)
		nm.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cvb.add_child(nm)
		var have_lbl := ClayUI.make_label("Have: %d" % player.get_resource_count(res), 10, "regular", ClayUI.COL_TEXT_MUTED)
		have_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cvb.add_child(have_lbl)

		var ctrl := HBoxContainer.new()
		ctrl.alignment = BoxContainer.ALIGNMENT_CENTER
		ctrl.add_theme_constant_override("separation", 6)
		var minus := ClayUI.make_button("-", false, ClayUI.COL_ACCENT_DARK, Vector2(28, 28), 12)
		var vl := ClayUI.make_label("0", 15, "bold", ClayUI.COL_TEXT_DARK)
		vl.custom_minimum_size = Vector2(22, 0)
		vl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		var plus := ClayUI.make_button("+", false, ClayUI.COL_ACCENT_DARK, Vector2(28, 28), 12)
		val_labels[res] = vl

		minus.pressed.connect(func() -> void:
			discard_map[res] = maxi(int(discard_map[res]) - 1, 0)
			update_state.call()
		)
		plus.pressed.connect(func() -> void:
			var sum_now := 0
			for r2 in BananaEnums.ALL_RESOURCES:
				sum_now += int(discard_map[r2])
			if sum_now < required and int(discard_map[res]) < player.get_resource_count(res):
				discard_map[res] = int(discard_map[res]) + 1
				update_state.call()
		)
		ctrl.add_child(minus)
		ctrl.add_child(vl)
		ctrl.add_child(plus)
		cvb.add_child(ctrl)
		row.add_child(card)

	confirm_btn = ClayUI.make_button("Confirm Discard", true, ClayUI.COL_DANGER, Vector2(160, 42), 13)
	confirm_btn.size_flags_horizontal = Control.SIZE_SHRINK_END
	confirm_btn.disabled = true
	confirm_btn.pressed.connect(func() -> void:
		var res := session.submit_discard(player, discard_map)
		if res["ok"]:
			overlay.queue_free()
			process_human_discards()
	)
	vb.add_child(confirm_btn)


# ==============================================================================
# 4. MANDATORY STEAL TARGET DIALOG (No skip button — enforces Catan rules!)
# ==============================================================================

func show_steal_dialog(thief: PlayerData, candidate_names: Array) -> void:
	var session := GameManager.session
	if session == null or candidate_names.is_empty():
		return

	var overlay := _create_modal_shell(500, 0, true)
	var vb: VBoxContainer = overlay.get_meta("body")
	vb.add_child(ClayUI.make_label("Steal a Resource Card", 19, "bold", ClayUI.COL_TEXT_DARK))
	vb.add_child(ClayUI.make_label("Choose an opponent bordering the Purple Nimon to steal 1 random resource:", 12, "regular", ClayUI.COL_TEXT_MUTED))

	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 12)
	vb.add_child(row)

	for cname in candidate_names:
		var victim := session.get_player_by_name(String(cname))
		if victim == null:
			continue
		var pigment := BananaEnums.player_pigment_color(victim.color)
		var btn := ClayUI.make_button("%s\n(%d cards)" % [victim.player_name, victim.get_total_resources()], true, pigment, Vector2(140, 62), 13)
		btn.pressed.connect(func() -> void:
			var res := session.steal_from(thief, victim)
			overlay.queue_free()
			if res["ok"]:
				show_toast("Resource Stolen!", "You stole 1 %s from %s." % [BananaEnums.resource_display_name(int(res["stolen_resource"])), victim.player_name], BananaEnums.robber_pigment_color())
		)
		row.add_child(btn)


# ==============================================================================
# 5. EXPERIMENT CARDS MODAL
# ==============================================================================

func show_card_dialog() -> void:
	var session := GameManager.session
	if session == null:
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		return
	var dlg := CardDialogUI.new()
	dlg.setup(session, active, func(card: CardData) -> void:
		show_toast("Card Acquired: %s" % card.card_name, card.description, Color("#DFA832"), 3.6)
	)
	_modal_host.add_child(dlg)


# ==============================================================================
# 6. TRADE MODAL & DOMESTIC NEGOTIATION FLOW (Human Handover + Bot Utility AI)
# ==============================================================================

func show_trade_dialog() -> void:
	var session := GameManager.session
	if session == null:
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		return
	var dlg := TradeDialogUI.new()
	dlg.setup(session, active, self)
	_modal_host.add_child(dlg)


func run_domestic_trade_flow(session: GameSession, offering: PlayerData, target: PlayerData, offer_map: Dictionary, request_map: Dictionary) -> void:
	if target.is_bot:
		var strat := BotFactory.create(target.bot_strategy_id, GameManager.loaded_custom_bot_scripts)
		var resp := strat.decide_trade(target, offer_map, request_map)
		match int(resp["decision"]):
			BananaEnums.TradeDecision.ACCEPT:
				var res := session.accept_player_trade(offering, target, offer_map, request_map)
				if res["ok"]:
					show_toast("Trade Accepted!", "%s accepted your offer." % target.player_name, ClayUI.COL_SUCCESS)
				else:
					show_toast("Trade Failed", String(res.get("error", "")), ClayUI.COL_DANGER)
			BananaEnums.TradeDecision.REJECT:
				show_toast("Trade Rejected", "%s declined your trade proposal." % target.player_name, ClayUI.COL_DANGER)
			BananaEnums.TradeDecision.COUNTER:
				_show_incoming_offer_modal(session, target, offering, resp["counter_offer"], resp["counter_request"], true)
	else:
		show_turn_handover(
			target,
			func() -> void:
				_show_incoming_offer_modal(session, offering, target, offer_map, request_map, false),
			"Incoming trade proposal from %s. Pass the device to %s." % [offering.player_name, target.player_name]
		)


func _show_incoming_offer_modal(session: GameSession, proposer: PlayerData, responder: PlayerData, offer_map: Dictionary, request_map: Dictionary, from_bot: bool) -> void:
	GameManager.pause_turn_timer()
	var overlay := _create_modal_shell(540, 0, true)
	var vb: VBoxContainer = overlay.get_meta("body")

	var heading := "%s's Counter-Offer" % proposer.player_name if from_bot else "Trade Proposal from %s" % proposer.player_name
	vb.add_child(ClayUI.make_label(heading, 19, "bold", ClayUI.COL_TEXT_DARK))
	vb.add_child(ClayUI.make_label("Review the terms for %s:" % responder.player_name, 12, "medium", ClayUI.COL_TEXT_MUTED))

	vb.add_child(ClayUI.make_label("YOU RECEIVE:  " + _format_res_map(offer_map), 13, "bold", ClayUI.COL_SUCCESS))
	vb.add_child(ClayUI.make_label("YOU GIVE:  " + _format_res_map(request_map), 13, "bold", ClayUI.COL_DANGER))

	var can_accept := session.trade_manager.can_accept_trade(responder, request_map) and session.trade_manager.can_accept_trade(proposer, offer_map)

	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_END
	footer.add_theme_constant_override("separation", 10)

	var reject_btn := ClayUI.make_button("Reject", false, ClayUI.COL_DANGER, Vector2(96, 40), 12)
	reject_btn.pressed.connect(func() -> void:
		overlay.queue_free()
		GameManager.resume_turn_timer()
		if from_bot:
			show_toast("Counter-Offer Declined", "You rejected %s's counter-offer." % proposer.player_name, ClayUI.COL_TEXT_MUTED)
		else:
			show_turn_handover(proposer, func() -> void:
				show_toast("Trade Rejected", "%s declined your offer." % responder.player_name, ClayUI.COL_DANGER)
			, "%s rejected the offer. Return device to %s." % [responder.player_name, proposer.player_name])
	)
	footer.add_child(reject_btn)

	var counter_btn := ClayUI.make_button("Counter", false, ClayUI.COL_ACCENT_DARK, Vector2(96, 40), 12)
	counter_btn.pressed.connect(func() -> void:
		overlay.queue_free()
		GameManager.resume_turn_timer()
		var dlg := TradeDialogUI.new()
		# Reverse perspectives for counter-offer editor
		dlg.setup(session, responder, self, proposer, request_map, offer_map)
		_modal_host.add_child(dlg)
	)
	footer.add_child(counter_btn)

	var accept_btn := ClayUI.make_button("Accept Trade", true, ClayUI.COL_SUCCESS, Vector2(130, 40), 13)
	accept_btn.disabled = not can_accept
	accept_btn.pressed.connect(func() -> void:
		overlay.queue_free()
		GameManager.resume_turn_timer()
		var finish_exec := func() -> void:
			var res := session.accept_player_trade(proposer, responder, offer_map, request_map)
			if res["ok"]:
				show_toast("Trade Successful!", "Resources exchanged between %s and %s." % [proposer.player_name, responder.player_name], ClayUI.COL_SUCCESS)
			else:
				show_toast("Trade Failed", String(res.get("error", "")), ClayUI.COL_DANGER)
		if from_bot:
			finish_exec.call()
		else:
			show_turn_handover(proposer, finish_exec, "%s ACCEPTED the trade! Return device to %s." % [responder.player_name, proposer.player_name])
	)
	footer.add_child(accept_btn)
	vb.add_child(footer)


func _format_res_map(m: Dictionary) -> String:
	var parts: Array[String] = []
	for res in BananaEnums.ALL_RESOURCES:
		var amt := int(m.get(res, 0))
		if amt > 0:
			parts.append("%dx %s" % [amt, BananaEnums.resource_display_name(res)])
	return ", ".join(parts) if not parts.is_empty() else "Nothing"


# ==============================================================================
# 7. SETTINGS, SAVE/LOAD, MOD LOADER, & EXIT TO MAIN MENU (Fixes Java exit trap!)
# ==============================================================================

func show_settings_dialog() -> void:
	var session := GameManager.session
	GameManager.pause_turn_timer()
	var overlay := _create_modal_shell(520, 0, false)
	var vb: VBoxContainer = overlay.get_meta("body")

	vb.add_child(ClayUI.make_label("Settings, Save & Mods", 20, "bold", ClayUI.COL_TEXT_DARK))
	vb.add_child(ClayUI.make_divider())

	var status_lbl := ClayUI.make_label("", 12, "medium", ClayUI.COL_SUCCESS)
	status_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART

	# Save / Load JSON row
	var sl_row := HBoxContainer.new()
	sl_row.add_theme_constant_override("separation", 10)
	var save_btn := ClayUI.make_button("Save Game (.json)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 42), 12)
	save_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	save_btn.pressed.connect(func() -> void:
		_open_file_dialog(FileDialog.FILE_MODE_SAVE_FILE, PackedStringArray(["*.json ; JSON Save Files"]), func(path: String) -> void:
			var res := SaveLoadService.save_session(session, path)
			if res["ok"]:
				EventBus.game_saved.emit(path)
				status_lbl.add_theme_color_override("font_color", ClayUI.COL_SUCCESS)
				status_lbl.text = "Saved to: " + path.get_file()
			else:
				status_lbl.add_theme_color_override("font_color", ClayUI.COL_DANGER)
				status_lbl.text = String(res["error"])
		)
	)
	var load_btn := ClayUI.make_button("Load Game (.json)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 42), 12)
	load_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	load_btn.pressed.connect(func() -> void:
		_open_file_dialog(FileDialog.FILE_MODE_OPEN_FILE, PackedStringArray(["*.json ; JSON Save Files"]), func(path: String) -> void:
			var res := SaveLoadService.load_session(path)
			if res["ok"]:
				overlay.queue_free()
				GameManager.resume_turn_timer()
				GameManager.adopt_loaded_session(res["session"], path)
				show_toast("Game Loaded", "Restored match from %s." % path.get_file(), ClayUI.COL_SUCCESS)
			else:
				status_lbl.add_theme_color_override("font_color", ClayUI.COL_DANGER)
				status_lbl.text = String(res["error"])
		)
	)
	sl_row.add_child(save_btn)
	sl_row.add_child(load_btn)
	vb.add_child(sl_row)

	# Mod Loader (Card .gd / .pck)
	var mod_btn := ClayUI.make_button("Load Card Mod (.gd / .pck)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 40), 12)
	mod_btn.pressed.connect(func() -> void:
		_open_file_dialog(FileDialog.FILE_MODE_OPEN_FILE, PackedStringArray(["*.gd ; GDScript Mod", "*.pck ; Godot Pack"]), func(path: String) -> void:
			if path.ends_with(".pck"):
				var pr := ModLoader.load_pck(path)
				status_lbl.text = "Mounted PCK: " + path.get_file() if pr["ok"] else String(pr["error"])
			else:
				var cr := ModLoader.load_card_mod(path, session)
				if cr["ok"]:
					EventBus.mod_loaded.emit(String(cr["name"]), "CARD")
					EventBus.activity_logged.emit("Loaded custom card mod: %s." % String(cr["name"]), "system")
					EventBus.state_refreshed.emit()
					status_lbl.add_theme_color_override("font_color", ClayUI.COL_SUCCESS)
					status_lbl.text = "Added card '%s' to deck!" % String(cr["name"])
				else:
					status_lbl.add_theme_color_override("font_color", ClayUI.COL_DANGER)
					status_lbl.text = String(cr["error"])
		)
	)
	vb.add_child(mod_btn)

	# Toggles: Audio, Tilt-Shift DOF, Debug Free Build
	var toggles_row := HBoxContainer.new()
	toggles_row.add_theme_constant_override("separation", 8)

	var mute_btn := ClayUI.make_button("Audio: %s" % ("OFF" if AudioManager.is_muted() else "ON"), false, ClayUI.COL_ACCENT_DARK, Vector2(0, 38), 12)
	mute_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	mute_btn.pressed.connect(func() -> void:
		AudioManager.set_muted(not AudioManager.is_muted())
		mute_btn.text = "Audio: %s" % ("OFF" if AudioManager.is_muted() else "ON")
	)
	toggles_row.add_child(mute_btn)

	var cam_rig: ClayCameraRig = _world.get_node_or_null("CameraRig") if _world != null else null
	var dof_btn := ClayUI.make_button("Tilt-Shift: %s" % ("ON" if (cam_rig == null or cam_rig.is_dof_enabled()) else "OFF"), false, ClayUI.COL_ACCENT_DARK, Vector2(0, 38), 12)
	dof_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	dof_btn.pressed.connect(func() -> void:
		if cam_rig != null:
			cam_rig.set_dof_enabled(not cam_rig.is_dof_enabled())
			dof_btn.text = "Tilt-Shift: %s" % ("ON" if cam_rig.is_dof_enabled() else "OFF")
	)
	toggles_row.add_child(dof_btn)
	vb.add_child(toggles_row)

	vb.add_child(status_lbl)
	vb.add_child(ClayUI.make_divider())

	# Navigation footer: Return to Main Menu, Quit, Resume
	var nav_row := HBoxContainer.new()
	nav_row.add_theme_constant_override("separation", 8)
	var menu_btn := ClayUI.make_button("Main Menu", false, ClayUI.COL_DANGER, Vector2(115, 42), 12)
	menu_btn.pressed.connect(func() -> void:
		overlay.queue_free()
		GameManager.clear_session()
		SceneFlow.go_to_main_menu()
	)
	var quit_btn := ClayUI.make_button("Quit Desktop", false, ClayUI.COL_DANGER, Vector2(115, 42), 12)
	quit_btn.pressed.connect(func() -> void:
		get_tree().quit()
	)
	var sp := Control.new()
	sp.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var resume_btn := ClayUI.make_button("Resume", true, ClayUI.COL_ACCENT_DARK, Vector2(110, 42), 13)
	resume_btn.pressed.connect(func() -> void:
		overlay.queue_free()
		GameManager.resume_turn_timer()
	)
	nav_row.add_child(menu_btn)
	nav_row.add_child(quit_btn)
	nav_row.add_child(sp)
	nav_row.add_child(resume_btn)
	vb.add_child(nav_row)


# ==============================================================================
# 8. VICTORY SECRET VP REVEAL DIALOG
# ==============================================================================

func show_victory_dialog(winner: PlayerData) -> void:
	var overlay := _create_modal_shell(520, 0, true)
	var vb: VBoxContainer = overlay.get_meta("body")
	vb.alignment = BoxContainer.ALIGNMENT_CENTER

	var pigment := BananaEnums.player_pigment_color(winner.color)
	var title := ClayUI.make_label("%s Founded Banana Republic!" % winner.player_name, 22, "bold", ClayUI.COL_TEXT_DARK)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(title)

	var total_lbl := ClayUI.make_label("Total Victory Points: %d / %d" % [winner.get_total_vp(), ScoreManager.WINNING_VP], 16, "semibold", pigment)
	total_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(total_lbl)

	var stats := PanelContainer.new()
	stats.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 14, ClayUI.COL_BORDER, 1, 0, 16, 12))
	var svb := VBoxContainer.new()
	svb.add_theme_constant_override("separation", 6)
	svb.add_child(ClayUI.make_label("Public Points (Buildings + Special Cards):  %d VP" % winner.get_public_vp(), 13, "semibold", ClayUI.COL_TEXT_DARK))
	svb.add_child(ClayUI.make_label("Revealed Secret VP Cards:  +%d VP" % winner.get_secret_vp(), 13, "bold", Color("#B58017")))
	stats.add_child(svb)
	vb.add_child(stats)

	var btn := ClayUI.make_button("Claim Victory & View Podium", true, pigment, Vector2(260, 46), 14)
	btn.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	btn.pressed.connect(func() -> void:
		overlay.queue_free()
		SceneFlow.go_to_ending()
	)
	vb.add_child(btn)


# ==============================================================================
# SHARED MODAL SHELL & NATIVE FILE CHOOSER
# ==============================================================================

func _create_modal_shell(min_w: int, min_h: int, non_dismissible: bool) -> Control:
	var overlay := Control.new()
	overlay.set_anchors_preset(Control.PRESET_FULL_RECT)
	overlay.mouse_filter = Control.MOUSE_FILTER_STOP

	var bg := ColorRect.new()
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.color = ClayUI.COL_BACKDROP
	overlay.add_child(bg)

	var center := CenterContainer.new()
	center.set_anchors_preset(Control.PRESET_FULL_RECT)
	overlay.add_child(center)

	var panel := PanelContainer.new()
	panel.custom_minimum_size = Vector2(min_w, min_h)
	panel.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 22, ClayUI.COL_BORDER, 1, 24, 26, 22))
	center.add_child(panel)

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 14)
	panel.add_child(vb)

	if not non_dismissible:
		bg.gui_input.connect(func(ev: InputEvent) -> void:
			if ev is InputEventMouseButton and ev.pressed and ev.button_index == MOUSE_BUTTON_LEFT:
				overlay.queue_free()
				GameManager.resume_turn_timer()
		)

	overlay.set_meta("body", vb)
	_modal_host.add_child(overlay)
	ClayUI.animate_pop_in(panel)
	return overlay


func _open_file_dialog(mode: FileDialog.FileMode, filters: PackedStringArray, on_selected: Callable) -> void:
	var fd := FileDialog.new()
	fd.access = FileDialog.ACCESS_FILESYSTEM
	fd.file_mode = mode
	fd.filters = filters
	fd.use_native_dialog = true
	fd.file_selected.connect(func(path: String) -> void:
		if on_selected.is_valid():
			on_selected.call(path)
		fd.queue_free()
	)
	fd.canceled.connect(fd.queue_free)
	add_child(fd)
	fd.popup_centered_ratio(0.6)

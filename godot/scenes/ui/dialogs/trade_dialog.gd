class_name TradeDialogUI
extends Control
## Complete Porcelain-Clay Trade Modal supporting:
## 1) Domestic Trade (anti-gift, anti-same-resource, eligible target filtering)
## 2) Counter-Offer negotiation loop (both vs Human hot-seat handover and vs Bot utility AI)
## 3) Maritime Trade (Bank 4:1, General Harbor 3:1, Specific Harbors 2:1)

signal finished()

var _session: GameSession
var _offering_player: PlayerData
var _locked_target: PlayerData = null
var _is_counter_mode: bool = false
var _modal_manager: Node = null

var _offer_counts: Dictionary = {}
var _request_counts: Dictionary = {}
var _selected_target: PlayerData = null

# Domestic UI refs
var _domestic_pane: VBoxContainer
var _maritime_pane: VBoxContainer
var _tab_dom_btn: Button
var _tab_mar_btn: Button
var _offer_labels: Dictionary = {}
var _request_labels: Dictionary = {}
var _target_box: HBoxContainer
var _dom_error_lbl: Label
var _submit_dom_btn: Button

# Maritime UI refs
var _mar_give_res: int = BananaEnums.ResourceType.WOOD
var _mar_recv_res: int = BananaEnums.ResourceType.BRICK
var _mar_ratio_lbl: Label
var _mar_status_lbl: Label
var _submit_mar_btn: Button
var _mar_give_opt: OptionButton
var _mar_recv_opt: OptionButton


func setup(
	session: GameSession,
	offering: PlayerData,
	modal_mgr: Node,
	locked_target: PlayerData = null,
	init_offer: Dictionary = {},
	init_request: Dictionary = {}
) -> void:
	_session = session
	_offering_player = offering
	_modal_manager = modal_mgr
	_locked_target = locked_target
	_selected_target = locked_target
	_is_counter_mode = (locked_target != null)

	for res in BananaEnums.ALL_RESOURCES:
		_offer_counts[res] = mini(int(init_offer.get(res, 0)), offering.get_resource_count(res))
		_request_counts[res] = int(init_request.get(res, 0))


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	_build_ui()
	_refresh_domestic()
	_refresh_maritime()


func _build_ui() -> void:
	var bg := ColorRect.new()
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.color = ClayUI.COL_BACKDROP
	add_child(bg)

	var center := CenterContainer.new()
	center.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(center)

	var panel := PanelContainer.new()
	panel.custom_minimum_size = Vector2(760, 500)
	panel.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 22, ClayUI.COL_BORDER, 1, 24, 24, 22))
	center.add_child(panel)

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 14)
	panel.add_child(vb)

	# Header + Tabs
	var hdr := HBoxContainer.new()
	hdr.add_theme_constant_override("separation", 10)
	var title_txt := "Counter-Offer — %s" % _offering_player.player_name if _is_counter_mode else "Trade Center — %s" % _offering_player.player_name
	hdr.add_child(ClayUI.make_label(title_txt, 20, "bold", ClayUI.COL_TEXT_DARK))
	var sp := Control.new()
	sp.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	hdr.add_child(sp)

	_tab_dom_btn = ClayUI.make_button("Player Trade", true, ClayUI.COL_ACCENT_DARK, Vector2(120, 34), 12)
	_tab_dom_btn.pressed.connect(func() -> void: _switch_tab(true))
	hdr.add_child(_tab_dom_btn)

	if not _is_counter_mode:
		_tab_mar_btn = ClayUI.make_button("Bank & Ports", false, ClayUI.COL_ACCENT_DARK, Vector2(120, 34), 12)
		_tab_mar_btn.pressed.connect(func() -> void: _switch_tab(false))
		hdr.add_child(_tab_mar_btn)

	vb.add_child(hdr)
	vb.add_child(ClayUI.make_divider())

	# Domestic Pane
	_domestic_pane = VBoxContainer.new()
	_domestic_pane.add_theme_constant_override("separation", 12)
	_domestic_pane.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vb.add_child(_domestic_pane)
	_build_domestic_pane()

	# Maritime Pane
	_maritime_pane = VBoxContainer.new()
	_maritime_pane.add_theme_constant_override("separation", 14)
	_maritime_pane.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_maritime_pane.visible = false
	vb.add_child(_maritime_pane)
	_build_maritime_pane()

	ClayUI.animate_pop_in(panel)


func _switch_tab(show_domestic: bool) -> void:
	_domestic_pane.visible = show_domestic
	_maritime_pane.visible = not show_domestic
	if _tab_mar_btn != null:
		_tab_dom_btn.add_theme_stylebox_override("normal", ClayUI.make_panel_style(ClayUI.COL_ACCENT_DARK if show_domestic else ClayUI.COL_SURFACE, 12, ClayUI.COL_BORDER_STRONG, 1, 4, 12, 6))
		_tab_dom_btn.add_theme_color_override("font_color", ClayUI.COL_SURFACE if show_domestic else ClayUI.COL_TEXT_DARK)
		_tab_mar_btn.add_theme_stylebox_override("normal", ClayUI.make_panel_style(ClayUI.COL_ACCENT_DARK if not show_domestic else ClayUI.COL_SURFACE, 12, ClayUI.COL_BORDER_STRONG, 1, 4, 12, 6))
		_tab_mar_btn.add_theme_color_override("font_color", ClayUI.COL_SURFACE if not show_domestic else ClayUI.COL_TEXT_DARK)


func _build_domestic_pane() -> void:
	_domestic_pane.add_child(ClayUI.make_label("I WANT TO GIVE (Your Hand)", 11, "bold", ClayUI.COL_TEXT_MUTED))
	_domestic_pane.add_child(_make_stepper_row(true))

	_domestic_pane.add_child(ClayUI.make_label("I WANT TO RECEIVE", 11, "bold", ClayUI.COL_TEXT_MUTED))
	_domestic_pane.add_child(_make_stepper_row(false))

	_domestic_pane.add_child(ClayUI.make_label("TRADE PARTNER", 11, "bold", ClayUI.COL_TEXT_MUTED))
	_target_box = HBoxContainer.new()
	_target_box.add_theme_constant_override("separation", 10)
	_domestic_pane.add_child(_target_box)

	_dom_error_lbl = ClayUI.make_label("", 12, "medium", ClayUI.COL_DANGER)
	_domestic_pane.add_child(_dom_error_lbl)

	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_END
	footer.add_theme_constant_override("separation", 10)
	var cancel_btn := ClayUI.make_button("Reject" if _is_counter_mode else "Cancel", false, ClayUI.COL_ACCENT_DARK, Vector2(105, 42), 12)
	cancel_btn.pressed.connect(_close)
	footer.add_child(cancel_btn)

	_submit_dom_btn = ClayUI.make_button("Send Counter-Offer" if _is_counter_mode else "Propose Trade", true, ClayUI.COL_ACCENT_DARK, Vector2(160, 42), 13)
	_submit_dom_btn.pressed.connect(_on_submit_domestic)
	footer.add_child(_submit_dom_btn)
	_domestic_pane.add_child(footer)


func _make_stepper_row(is_offer: bool) -> HBoxContainer:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	for res in BananaEnums.ALL_RESOURCES:
		var card := PanelContainer.new()
		card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 12, ClayUI.COL_BORDER, 1, 0, 8, 8))
		var vb := VBoxContainer.new()
		vb.alignment = BoxContainer.ALIGNMENT_CENTER
		vb.add_theme_constant_override("separation", 4)
		card.add_child(vb)

		var top := HBoxContainer.new()
		top.alignment = BoxContainer.ALIGNMENT_CENTER
		top.add_theme_constant_override("separation", 4)
		top.add_child(ClayUI.make_color_dot(BananaEnums.resource_accent_color(res), 8))
		top.add_child(ClayUI.make_label(BananaEnums.resource_display_name(res), 11, "semibold", ClayUI.COL_TEXT_DARK))
		vb.add_child(top)

		if is_offer:
			var have_lbl := ClayUI.make_label("Have: %d" % _offering_player.get_resource_count(res), 10, "regular", ClayUI.COL_TEXT_MUTED)
			have_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			vb.add_child(have_lbl)

		var ctrl := HBoxContainer.new()
		ctrl.alignment = BoxContainer.ALIGNMENT_CENTER
		ctrl.add_theme_constant_override("separation", 6)

		var minus := ClayUI.make_button("-", false, ClayUI.COL_ACCENT_DARK, Vector2(28, 28), 13)
		var val_lbl := ClayUI.make_label("0", 15, "bold", ClayUI.COL_TEXT_DARK)
		val_lbl.custom_minimum_size = Vector2(22, 0)
		val_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		var plus := ClayUI.make_button("+", false, ClayUI.COL_ACCENT_DARK, Vector2(28, 28), 13)

		minus.pressed.connect(func() -> void: _adjust_count(is_offer, res, -1))
		plus.pressed.connect(func() -> void: _adjust_count(is_offer, res, 1))

		ctrl.add_child(minus)
		ctrl.add_child(val_lbl)
		ctrl.add_child(plus)
		vb.add_child(ctrl)

		if is_offer:
			_offer_labels[res] = val_lbl
		else:
			_request_labels[res] = val_lbl

		row.add_child(card)
	return row


func _adjust_count(is_offer: bool, res: int, delta: int) -> void:
	if is_offer:
		var cur := int(_offer_counts.get(res, 0))
		var cap := _offering_player.get_resource_count(res)
		_offer_counts[res] = clampi(cur + delta, 0, cap)
	else:
		var cur := int(_request_counts.get(res, 0))
		_request_counts[res] = clampi(cur + delta, 0, 19)
	_refresh_domestic()


func _refresh_domestic() -> void:
	for res in BananaEnums.ALL_RESOURCES:
		_offer_labels[res].text = str(int(_offer_counts.get(res, 0)))
		_request_labels[res].text = str(int(_request_counts.get(res, 0)))

	# Rebuild target buttons
	for child in _target_box.get_children():
		child.queue_free()

	var candidates: Array[PlayerData] = []
	if _is_counter_mode:
		if _locked_target != null:
			candidates.append(_locked_target)
	else:
		for p in _session.players:
			if p.player_name != _offering_player.player_name:
				candidates.append(p)

	if _selected_target != null and not _session.trade_manager.can_accept_trade(_selected_target, _request_counts):
		if not _is_counter_mode:
			_selected_target = null

	for cand in candidates:
		var eligible := _session.trade_manager.can_accept_trade(cand, _request_counts)
		var is_sel := (_selected_target != null and _selected_target.player_name == cand.player_name)
		var pigment := BananaEnums.player_pigment_color(cand.color)
		var btn := ClayUI.make_button(
			"%s%s" % [cand.player_name, " [Bot]" if cand.is_bot else ""],
			is_sel,
			pigment if is_sel else ClayUI.COL_ACCENT_DARK,
			Vector2(140, 40),
			12
		)
		btn.disabled = not eligible
		btn.tooltip_text = "Can fulfill request" if eligible else "Does not hold requested resources"
		btn.pressed.connect(func() -> void:
			_selected_target = cand
			_refresh_domestic()
		)
		_target_box.add_child(btn)

	var val := _session.trade_manager.validate_trade_offer(_offer_counts, _request_counts)
	if not val["ok"]:
		_dom_error_lbl.text = String(val["error"])
		_submit_dom_btn.disabled = true
	elif _selected_target == null:
		_dom_error_lbl.text = "Select an eligible trade partner."
		_submit_dom_btn.disabled = true
	elif not _session.trade_manager.can_accept_trade(_selected_target, _request_counts):
		_dom_error_lbl.text = "%s does not have the requested resources." % _selected_target.player_name
		_submit_dom_btn.disabled = true
	else:
		_dom_error_lbl.text = ""
		_submit_dom_btn.disabled = false


func _on_submit_domestic() -> void:
	if _selected_target == null:
		return
	var target := _selected_target
	var offer_copy := _offer_counts.duplicate()
	var req_copy := _request_counts.duplicate()
	var mgr := _modal_manager
	var offering := _offering_player
	var session := _session
	queue_free()

	if mgr != null and mgr.has_method("run_domestic_trade_flow"):
		mgr.run_domestic_trade_flow(session, offering, target, offer_copy, req_copy)


# ==============================================================================
# MARITIME TRADE TAB (Bank 4:1, General Harbor 3:1, Specific Harbors 2:1)
# ==============================================================================

func _build_maritime_pane() -> void:
	# Show unlocked harbors summary
	var ports_info: Array[String] = ["Bank 4:1"]
	if _session.trade_manager.has_general_port(_session.board, _offering_player):
		ports_info.append("General Harbor 3:1")
	for res in BananaEnums.ALL_RESOURCES:
		if _session.trade_manager.has_specific_port(_session.board, _offering_player, res):
			ports_info.append("%s Harbor 2:1" % BananaEnums.resource_display_name(res))

	var port_card := PanelContainer.new()
	port_card.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 12, ClayUI.COL_BORDER, 1, 0, 14, 10))
	port_card.add_child(ClayUI.make_label("Unlocked Maritime Rates:  " + "  •  ".join(ports_info), 12, "semibold", ClayUI.COL_TEXT_DARK))
	_maritime_pane.add_child(port_card)

	var grid := HBoxContainer.new()
	grid.add_theme_constant_override("separation", 18)
	grid.alignment = BoxContainer.ALIGNMENT_CENTER
	_maritime_pane.add_child(grid)

	# Give selector
	var give_vb := VBoxContainer.new()
	give_vb.add_theme_constant_override("separation", 6)
	give_vb.add_child(ClayUI.make_label("GIVE TO BANK", 11, "bold", ClayUI.COL_TEXT_MUTED))
	_mar_give_opt = OptionButton.new()
	_mar_give_opt.custom_minimum_size = Vector2(220, 40)
	for res in BananaEnums.ALL_RESOURCES:
		var ratio := _session.trade_manager.get_best_port_ratio(_session.board, _offering_player, res)
		_mar_give_opt.add_item("%s (%d:1 • Have %d)" % [BananaEnums.resource_display_name(res), ratio, _offering_player.get_resource_count(res)], res)
	_mar_give_opt.item_selected.connect(func(idx: int) -> void:
		_mar_give_res = _mar_give_opt.get_item_id(idx)
		_refresh_maritime()
	)
	give_vb.add_child(_mar_give_opt)
	grid.add_child(give_vb)

	grid.add_child(ClayUI.make_label("→", 24, "bold", ClayUI.COL_TEXT_MUTED))

	# Receive selector
	var recv_vb := VBoxContainer.new()
	recv_vb.add_theme_constant_override("separation", 6)
	recv_vb.add_child(ClayUI.make_label("RECEIVE FROM BANK (1x)", 11, "bold", ClayUI.COL_TEXT_MUTED))
	_mar_recv_opt = OptionButton.new()
	_mar_recv_opt.custom_minimum_size = Vector2(220, 40)
	for res in BananaEnums.ALL_RESOURCES:
		_mar_recv_opt.add_item("%s (Bank %d)" % [BananaEnums.resource_display_name(res), _session.economy.get_stock(res)], res)
	_mar_recv_opt.select(1)
	_mar_recv_opt.item_selected.connect(func(idx: int) -> void:
		_mar_recv_res = _mar_recv_opt.get_item_id(idx)
		_refresh_maritime()
	)
	recv_vb.add_child(_mar_recv_opt)
	grid.add_child(recv_vb)

	_mar_ratio_lbl = ClayUI.make_label("", 14, "semibold", ClayUI.COL_TEXT_DARK)
	_mar_ratio_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_maritime_pane.add_child(_mar_ratio_lbl)

	_mar_status_lbl = ClayUI.make_label("", 12, "medium", ClayUI.COL_DANGER)
	_mar_status_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_maritime_pane.add_child(_mar_status_lbl)

	var spacer := Control.new()
	spacer.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_maritime_pane.add_child(spacer)

	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_END
	footer.add_theme_constant_override("separation", 10)
	var close_btn := ClayUI.make_button("Close", false, ClayUI.COL_ACCENT_DARK, Vector2(105, 42), 12)
	close_btn.pressed.connect(_close)
	footer.add_child(close_btn)

	_submit_mar_btn = ClayUI.make_button("Confirm Bank Trade", true, ClayUI.COL_ACCENT_DARK, Vector2(170, 42), 13)
	_submit_mar_btn.pressed.connect(_on_submit_maritime)
	footer.add_child(_submit_mar_btn)
	_maritime_pane.add_child(footer)


func _refresh_maritime() -> void:
	if _mar_ratio_lbl == null:
		return
	var ratio := _session.trade_manager.get_best_port_ratio(_session.board, _offering_player, _mar_give_res)
	_mar_ratio_lbl.text = "Exchange %d %s  →  1 %s  (Best Rate %d:1)" % [
		ratio,
		BananaEnums.resource_display_name(_mar_give_res),
		BananaEnums.resource_display_name(_mar_recv_res),
		ratio,
	]

	var can := _session.trade_manager.can_do_maritime_trade(_session.board, _session.economy, _offering_player, _mar_give_res, _mar_recv_res)
	_submit_mar_btn.disabled = not can
	if _mar_give_res == _mar_recv_res:
		_mar_status_lbl.text = "Choose two different resource types."
	elif _offering_player.get_resource_count(_mar_give_res) < ratio:
		_mar_status_lbl.text = "Need %d %s (you have %d)." % [ratio, BananaEnums.resource_display_name(_mar_give_res), _offering_player.get_resource_count(_mar_give_res)]
	elif not _session.economy.has_resource(_mar_recv_res, 1):
		_mar_status_lbl.text = "Bank has no %s left." % BananaEnums.resource_display_name(_mar_recv_res)
	else:
		_mar_status_lbl.text = ""


func _on_submit_maritime() -> void:
	var ratio := _session.trade_manager.get_best_port_ratio(_session.board, _offering_player, _mar_give_res)
	var res := _session.maritime_trade(_offering_player, _mar_give_res, ratio, _mar_recv_res, 1, ratio)
	if res["ok"]:
		if _modal_manager != null and _modal_manager.has_method("show_toast"):
			_modal_manager.show_toast("Bank Trade Complete", "Traded %d %s for 1 %s." % [ratio, BananaEnums.resource_display_name(_mar_give_res), BananaEnums.resource_display_name(_mar_recv_res)], ClayUI.COL_SUCCESS)
		_close()
	else:
		_mar_status_lbl.text = String(res.get("error", "Maritime trade failed."))


func _close() -> void:
	finished.emit()
	queue_free()

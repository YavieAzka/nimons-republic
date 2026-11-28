class_name CardDialogUI
extends Control
## Experiment Cards modal: view hand, buy card from Bank, play playable non-VP card
## (with inline Monopoly resource picker), and view Longest Road / Largest Army special cards.

signal closed()

var _session: GameSession
var _player: PlayerData
var _selected_card: CardData = null
var _card_tiles: Dictionary = {} # uid -> PanelContainer
var _play_btn: Button
var _monopoly_row: HBoxContainer
var _monopoly_res: int = BananaEnums.ResourceType.WOOD
var _on_bought_cb: Callable = Callable()


func setup(session: GameSession, player: PlayerData, on_bought: Callable = Callable()) -> void:
	_session = session
	_player = player
	_on_bought_cb = on_bought


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	_build_ui()


func _build_ui() -> void:
	var bg := ColorRect.new()
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.color = ClayUI.COL_BACKDROP
	add_child(bg)

	var center := CenterContainer.new()
	center.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(center)

	var panel := PanelContainer.new()
	panel.custom_minimum_size = Vector2(780, 440)
	panel.add_theme_stylebox_override("panel", ClayUI.make_panel_style(ClayUI.COL_SURFACE, 22, ClayUI.COL_BORDER, 1, 24, 24, 22))
	center.add_child(panel)

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 16)
	panel.add_child(vb)

	# Header
	var hdr := HBoxContainer.new()
	hdr.add_child(ClayUI.make_label("Experiment Cards — %s" % _player.player_name, 20, "bold", ClayUI.COL_TEXT_DARK))
	var sp := Control.new()
	sp.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	hdr.add_child(sp)
	hdr.add_child(ClayUI.make_label("Deck remaining: %d" % _session.deck.size(), 12, "semibold", ClayUI.COL_TEXT_MUTED))
	vb.add_child(hdr)
	vb.add_child(ClayUI.make_divider())

	# Cards horizontal scroll
	var scroll := ScrollContainer.new()
	scroll.custom_minimum_size = Vector2(0, 230)
	scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	vb.add_child(scroll)

	var card_row := HBoxContainer.new()
	card_row.add_theme_constant_override("separation", 12)
	scroll.add_child(card_row)

	if _player.hand_cards.is_empty() and not _player.has_longest_road and not _player.has_largest_army:
		var empty_lbl := ClayUI.make_label("You have no Experiment Cards in hand yet.", 14, "medium", ClayUI.COL_TEXT_MUTED)
		empty_lbl.custom_minimum_size = Vector2(720, 180)
		empty_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		empty_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		card_row.add_child(empty_lbl)
	else:
		for card in _player.hand_cards:
			card_row.add_child(_make_card_tile(card))
		if _player.has_longest_road:
			card_row.add_child(_make_special_tile(
				"Longest Road (+2 VP)",
				BananaEnums.special_longest_road_description(), # Fixed Java copy-paste bug!
				Color("#DFA832")
			))
		if _player.has_largest_army:
			card_row.add_child(_make_special_tile(
				"Largest Army (+2 VP)",
				BananaEnums.special_largest_army_description(),
				BananaEnums.robber_pigment_color()
			))

	# Inline Monopoly Resource Selector (visible only when a Monopoly card is selected)
	_monopoly_row = HBoxContainer.new()
	_monopoly_row.add_theme_constant_override("separation", 8)
	_monopoly_row.alignment = BoxContainer.ALIGNMENT_CENTER
	_monopoly_row.visible = false
	_monopoly_row.add_child(ClayUI.make_label("Monopoly target resource:", 12, "semibold", ClayUI.COL_TEXT_DARK))
	var opt := OptionButton.new()
	for res in BananaEnums.ALL_RESOURCES:
		opt.add_item(BananaEnums.resource_display_name(res), res)
	opt.item_selected.connect(func(idx: int) -> void:
		_monopoly_res = opt.get_item_id(idx)
	)
	_monopoly_row.add_child(opt)
	vb.add_child(_monopoly_row)

	vb.add_child(ClayUI.make_divider())

	# Footer Buttons
	var footer := HBoxContainer.new()
	footer.add_theme_constant_override("separation", 10)
	vb.add_child(footer)

	var buy_btn := ClayUI.make_button("Buy Card (1 Ore, 1 Wheat, 1 Banana)", false, ClayUI.COL_ACCENT_DARK, Vector2(0, 42), 12)
	buy_btn.disabled = not _session.build_manager.can_buy_dev_card(_player, _session.deck, _session.debug_free_build)
	buy_btn.pressed.connect(_on_buy_pressed)
	footer.add_child(buy_btn)

	var sp2 := Control.new()
	sp2.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	footer.add_child(sp2)

	var close_btn := ClayUI.make_button("Close", false, ClayUI.COL_ACCENT_DARK, Vector2(96, 42), 12)
	close_btn.pressed.connect(_close)
	footer.add_child(close_btn)

	_play_btn = ClayUI.make_button("Play Card", true, ClayUI.COL_ACCENT_DARK, Vector2(128, 42), 13)
	_play_btn.disabled = true
	_play_btn.pressed.connect(_on_play_pressed)
	footer.add_child(_play_btn)

	ClayUI.animate_pop_in(panel)


func _make_card_tile(card: CardData) -> PanelContainer:
	var check := _session.card_manager.can_play_card(_session.current_phase, _player, card)
	var playable: bool = bool(check["ok"])

	var tile := PanelContainer.new()
	tile.custom_minimum_size = Vector2(174, 212)
	tile.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	tile.add_theme_stylebox_override("panel", _tile_style(false))

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 8)
	tile.add_child(vb)

	var accent_bar := ColorRect.new()
	accent_bar.custom_minimum_size = Vector2(0, 6)
	accent_bar.color = _card_accent_color(card.card_type)
	vb.add_child(accent_bar)

	var title := ClayUI.make_label(card.card_name, 14, "bold", ClayUI.COL_TEXT_DARK)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	vb.add_child(title)

	var desc := ClayUI.make_label(card.description, 11, "regular", ClayUI.COL_TEXT_MUTED)
	desc.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	desc.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	desc.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vb.add_child(desc)

	var status_txt := "PASSIVE (+1 VP)" if card.is_victory_point() else ("PLAYABLE" if playable else ("NEW THIS TURN" if _player.is_card_bought_this_turn(card) else "UNAVAILABLE"))
	var status_col := ClayUI.COL_SUCCESS if playable else ClayUI.COL_TEXT_MUTED
	var badge := ClayUI.make_label(status_txt, 10, "bold", status_col)
	badge.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(badge)

	tile.gui_input.connect(func(ev: InputEvent) -> void:
		if ev is InputEventMouseButton and ev.pressed and ev.button_index == MOUSE_BUTTON_LEFT:
			_select_card(card)
	)
	_card_tiles[card.uid] = tile
	return tile


func _make_special_tile(title_text: String, desc_text: String, accent: Color) -> PanelContainer:
	var tile := PanelContainer.new()
	tile.custom_minimum_size = Vector2(180, 212)
	tile.add_theme_stylebox_override("panel", ClayUI.make_panel_style(Color("#F6F2E8"), 14, accent, 2, 6, 12, 12))

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 8)
	tile.add_child(vb)

	var bar := ColorRect.new()
	bar.custom_minimum_size = Vector2(0, 6)
	bar.color = accent
	vb.add_child(bar)

	var t := ClayUI.make_label(title_text, 13, "bold", ClayUI.COL_TEXT_DARK)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	t.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	vb.add_child(t)

	var d := ClayUI.make_label(desc_text, 11, "regular", ClayUI.COL_TEXT_MUTED)
	d.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	d.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	d.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vb.add_child(d)

	var b := ClayUI.make_label("ACHIEVEMENT", 10, "bold", accent.darkened(0.15))
	b.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(b)
	return tile


func _select_card(card: CardData) -> void:
	# Cleanly deselect ALL previous cards (fixes Java ScrollPane parent-lookup bug!)
	for uid in _card_tiles.keys():
		var t: PanelContainer = _card_tiles[uid]
		t.add_theme_stylebox_override("panel", _tile_style(false))

	if _selected_card != null and _selected_card.uid == card.uid:
		_selected_card = null
	else:
		_selected_card = card
		if _card_tiles.has(card.uid):
			_card_tiles[card.uid].add_theme_stylebox_override("panel", _tile_style(true))

	var playable: bool = _selected_card != null and bool(_session.card_manager.can_play_card(_session.current_phase, _player, _selected_card)["ok"])
	_play_btn.disabled = not playable
	_monopoly_row.visible = playable and _selected_card.card_type == BananaEnums.CardType.MONOPOLY


func _tile_style(selected: bool) -> StyleBoxFlat:
	if selected:
		return ClayUI.make_panel_style(Color("#FFFDF8"), 14, ClayUI.COL_ACCENT_DARK, 2, 10, 12, 12)
	return ClayUI.make_panel_style(ClayUI.COL_SURFACE_ALT, 14, ClayUI.COL_BORDER, 1, 4, 12, 12)


func _card_accent_color(ct: int) -> Color:
	match ct:
		BananaEnums.CardType.KNIGHT:
			return BananaEnums.robber_pigment_color()
		BananaEnums.CardType.ROAD_BUILDING:
			return Color("#C96B4B")
		BananaEnums.CardType.MONOPOLY:
			return Color("#427EC4")
		BananaEnums.CardType.VICTORY_POINT:
			return Color("#DFA832")
		_:
			return Color("#509B5A")


func _on_buy_pressed() -> void:
	var res := _session.buy_dev_card(_player)
	if res["ok"] and _on_bought_cb.is_valid():
		_on_bought_cb.call(res["card"])
	_close()


func _on_play_pressed() -> void:
	if _selected_card == null:
		return
	var params := {}
	if _selected_card.card_type == BananaEnums.CardType.MONOPOLY:
		params["resource_type"] = _monopoly_res
	_session.play_dev_card(_player, _selected_card, params)
	_close()


func _close() -> void:
	closed.emit()
	queue_free()

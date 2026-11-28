extends Node3D
## Root gameplay scene controller connecting 3D Studio Clay Board, CameraRig, DiceRoller3D,
## BotController, HUD, and ModalManager through EventBus.

@onready var camera_rig: ClayCameraRig = $CameraRig
@onready var board_3d: Board3D = $Board3D
@onready var dice_roller: DiceRoller3D = $DiceRoller3D
@onready var bot_controller: BotController = $BotController
@onready var ui_layer: CanvasLayer = $UILayer

var hud: Control = null
var modal_manager: Control = null
var _last_active_player_name: String = ""
var _lens_toggled_on: bool = false
var _victory_shown: bool = false


func _ready() -> void:
	# If launched directly via F6 for quick preview, bootstrap a demo 3-player game!
	if not GameManager.has_active_session():
		var demo_players: Array[PlayerData] = [
			PlayerData.new("El Presidente", BananaEnums.PlayerColor.RED, false),
			PlayerData.new("Bot Gru", BananaEnums.PlayerColor.BLUE, true, "greedy"),
			PlayerData.new("Bot Kevin", BananaEnums.PlayerColor.GREEN, true, "builder"),
		]
		GameManager.start_new_game(demo_players)

	_connect_events()
	_setup_ui_if_present()
	_build_board_from_session()
	_sync_click_mode_from_session()


func _exit_tree() -> void:
	_disconnect_events()


func _setup_ui_if_present() -> void:
	# Dynamically attach GameHUD and ModalManager once created in Step 7
	if ResourceLoader.exists("res://scenes/ui/game_hud.gd"):
		var hud_script := ResourceLoader.load("res://scenes/ui/game_hud.gd") as Script
		if hud_script != null:
			hud = hud_script.new()
			ui_layer.add_child(hud)
			if hud.has_method("bind_world"):
				hud.bind_world(self)
	if ResourceLoader.exists("res://scenes/ui/dialogs/modal_manager.gd"):
		var modal_script := ResourceLoader.load("res://scenes/ui/dialogs/modal_manager.gd") as Script
		if modal_script != null:
			modal_manager = modal_script.new()
			ui_layer.add_child(modal_manager)
			if modal_manager.has_method("bind_world"):
				modal_manager.bind_world(self)


func _build_board_from_session() -> void:
	var session := GameManager.session
	if session == null:
		return
	board_3d.build_from_model(session.board, true)
	var cur := session.get_current_player()
	if cur != null:
		_last_active_player_name = cur.player_name
	if hud != null and hud.has_method("refresh_all"):
		hud.refresh_all()


func _unhandled_input(event: InputEvent) -> void:
	# Tab hold/release toggles Ownership Color Lens smoothly!
	if event.is_action_pressed("inspect_ownership"):
		GameManager.set_ownership_lens(true, "")
	elif event.is_action_released("inspect_ownership"):
		if not _lens_toggled_on:
			GameManager.set_ownership_lens(false, "")
	elif event.is_action_pressed("cancel_action"):
		var session := GameManager.session
		if session != null and session.current_phase == BananaEnums.TurnPhase.TRADE_BUILD:
			if session.free_roads_remaining == 0:
				board_3d.set_click_mode(Board3D.ClickMode.NONE)
				if hud != null and hud.has_method("set_status_hint"):
					hud.set_status_hint("")


func toggle_ownership_lens_button() -> void:
	_lens_toggled_on = not _lens_toggled_on
	GameManager.set_ownership_lens(_lens_toggled_on, "")


func request_build_mode(mode: int) -> void:
	board_3d.set_click_mode(mode)


func _connect_events() -> void:
	EventBus.turn_started.connect(_on_turn_started)
	EventBus.phase_changed.connect(_on_phase_changed)
	EventBus.dice_rolled.connect(_on_dice_rolled)
	EventBus.dice_seven_rolled.connect(_on_dice_seven)
	EventBus.production_resolved.connect(_on_production_resolved)
	EventBus.road_built.connect(_on_road_built)
	EventBus.watchtower_built.connect(_on_watchtower_built)
	EventBus.laboratory_built.connect(_on_laboratory_built)
	EventBus.robber_moved.connect(_on_robber_moved)
	EventBus.knight_activated.connect(_on_knight_activated)
	EventBus.road_building_activated.connect(_on_road_building_activated)
	EventBus.victory_declared.connect(_on_victory_declared)
	EventBus.ownership_lens_changed.connect(_on_ownership_lens_changed)
	EventBus.game_loaded.connect(_on_game_loaded)


func _disconnect_events() -> void:
	if EventBus.turn_started.is_connected(_on_turn_started):
		EventBus.turn_started.disconnect(_on_turn_started)
	if EventBus.phase_changed.is_connected(_on_phase_changed):
		EventBus.phase_changed.disconnect(_on_phase_changed)
	if EventBus.dice_rolled.is_connected(_on_dice_rolled):
		EventBus.dice_rolled.disconnect(_on_dice_rolled)
	if EventBus.dice_seven_rolled.is_connected(_on_dice_seven):
		EventBus.dice_seven_rolled.disconnect(_on_dice_seven)
	if EventBus.production_resolved.is_connected(_on_production_resolved):
		EventBus.production_resolved.disconnect(_on_production_resolved)
	if EventBus.road_built.is_connected(_on_road_built):
		EventBus.road_built.disconnect(_on_road_built)
	if EventBus.watchtower_built.is_connected(_on_watchtower_built):
		EventBus.watchtower_built.disconnect(_on_watchtower_built)
	if EventBus.laboratory_built.is_connected(_on_laboratory_built):
		EventBus.laboratory_built.disconnect(_on_laboratory_built)
	if EventBus.robber_moved.is_connected(_on_robber_moved):
		EventBus.robber_moved.disconnect(_on_robber_moved)
	if EventBus.knight_activated.is_connected(_on_knight_activated):
		EventBus.knight_activated.disconnect(_on_knight_activated)
	if EventBus.road_building_activated.is_connected(_on_road_building_activated):
		EventBus.road_building_activated.disconnect(_on_road_building_activated)
	if EventBus.victory_declared.is_connected(_on_victory_declared):
		EventBus.victory_declared.disconnect(_on_victory_declared)
	if EventBus.ownership_lens_changed.is_connected(_on_ownership_lens_changed):
		EventBus.ownership_lens_changed.disconnect(_on_ownership_lens_changed)
	if EventBus.game_loaded.is_connected(_on_game_loaded):
		EventBus.game_loaded.disconnect(_on_game_loaded)


func _on_turn_started(player_name: String, _instruction: String) -> void:
	var session := GameManager.session
	if session == null:
		return
	var current := session.get_player_by_name(player_name)
	var is_player_change := (not _last_active_player_name.is_empty() and _last_active_player_name != player_name)
	_last_active_player_name = player_name

	# Show hot-seat privacy handover only when switching to a Human player (and >1 human in match)
	if is_player_change and current != null and not current.is_bot and _count_humans(session) > 1:
		if modal_manager != null and modal_manager.has_method("show_turn_handover"):
			modal_manager.show_turn_handover(current, func() -> void:
				_sync_click_mode_from_session()
			)
			board_3d.set_click_mode(Board3D.ClickMode.NONE)
			return

	_sync_click_mode_from_session()


func _on_phase_changed(_phase_name: String) -> void:
	_sync_click_mode_from_session()


func _sync_click_mode_from_session() -> void:
	var session := GameManager.session
	if session == null or session.is_game_over():
		board_3d.set_click_mode(Board3D.ClickMode.NONE)
		return
	var active := session.get_current_player()
	if active == null or active.is_bot:
		board_3d.set_click_mode(Board3D.ClickMode.NONE)
		return

	match session.current_phase:
		BananaEnums.TurnPhase.SETUP:
			if session.setup_step == BananaEnums.SetupStep.ROUND1_SETTLEMENT or session.setup_step == BananaEnums.SetupStep.ROUND2_SETTLEMENT:
				board_3d.set_click_mode(Board3D.ClickMode.PLACE_WATCHTOWER)
			elif session.setup_step == BananaEnums.SetupStep.ROUND1_ROAD or session.setup_step == BananaEnums.SetupStep.ROUND2_ROAD:
				board_3d.set_click_mode(Board3D.ClickMode.PLACE_ROAD)
			else:
				board_3d.set_click_mode(Board3D.ClickMode.NONE)
		BananaEnums.TurnPhase.ROBBER_MOVE:
			board_3d.set_click_mode(Board3D.ClickMode.MOVE_ROBBER)
		BananaEnums.TurnPhase.TRADE_BUILD:
			if session.free_roads_remaining > 0:
				board_3d.set_click_mode(Board3D.ClickMode.PLACE_ROAD)
			else:
				board_3d.set_click_mode(Board3D.ClickMode.NONE)
		_:
			board_3d.set_click_mode(Board3D.ClickMode.NONE)


func _on_dice_rolled(player_name: String, d1: int, d2: int, _total: int, _is_setup: bool) -> void:
	var session := GameManager.session
	var pigment := Color("#DFA832")
	if session != null:
		var p := session.get_player_by_name(player_name)
		if p != null:
			pigment = BananaEnums.player_pigment_color(p.color)
	dice_roller.roll_to(d1, d2, pigment)


func _on_dice_seven(_player_name: String) -> void:
	var session := GameManager.session
	if session == null:
		return
	if session.current_phase == BananaEnums.TurnPhase.ROBBER_DISCARD:
		if modal_manager != null and modal_manager.has_method("process_human_discards"):
			modal_manager.process_human_discards()


func _on_production_resolved(payload: Dictionary) -> void:
	var tile_ids: Array = payload.get("producing_tile_ids", [])
	if not tile_ids.is_empty():
		board_3d.pulse_producing_tiles(tile_ids)


func _on_road_built(player_name: String, path_id: int) -> void:
	board_3d.spawn_road_visual(path_id, player_name, true)
	_sync_click_mode_from_session()


func _on_watchtower_built(player_name: String, intersection_id: int) -> void:
	board_3d.spawn_building_visual(intersection_id, player_name, BananaEnums.BuildingType.WATCHTOWER, true)
	_sync_click_mode_from_session()


func _on_laboratory_built(player_name: String, intersection_id: int) -> void:
	board_3d.spawn_building_visual(intersection_id, player_name, BananaEnums.BuildingType.LABORATORY, true)
	_sync_click_mode_from_session()


func _on_robber_moved(_player_name: String, target_hex_id: int, steal_candidates: Array) -> void:
	board_3d.move_robber_visual(target_hex_id, true)
	var session := GameManager.session
	if session == null:
		return
	var active := session.get_current_player()
	if active != null and not active.is_bot and not steal_candidates.is_empty():
		if modal_manager != null and modal_manager.has_method("show_steal_dialog"):
			modal_manager.show_steal_dialog(active, steal_candidates)


func _on_knight_activated(_player_name: String) -> void:
	_sync_click_mode_from_session()


func _on_road_building_activated(_player_name: String) -> void:
	_sync_click_mode_from_session()


func _on_victory_declared(winner_name: String) -> void:
	if _victory_shown:
		return
	_victory_shown = true
	board_3d.set_click_mode(Board3D.ClickMode.NONE)
	var session := GameManager.session
	if session == null:
		return
	var winner := session.get_player_by_name(winner_name)
	if winner != null and not winner.is_bot and modal_manager != null and modal_manager.has_method("show_victory_dialog"):
		modal_manager.show_victory_dialog(winner)
	else:
		await get_tree().create_timer(1.8).timeout
		SceneFlow.go_to_ending()


func _on_ownership_lens_changed(enabled: bool, focus_player_name: String) -> void:
	board_3d.set_ownership_lens(enabled, focus_player_name)


func _on_game_loaded(_path: String) -> void:
	_victory_shown = false
	_build_board_from_session()
	_sync_click_mode_from_session()


func _count_humans(session: GameSession) -> int:
	var c := 0
	for p in session.players:
		if not p.is_bot:
			c += 1
	return c

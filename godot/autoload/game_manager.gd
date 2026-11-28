extends Node
## Global GameManager Autoload — single clean Facade over per-match GameSession,
## wiring GameSession callbacks into EventBus signals and driving the 90s turn Timer safely on main thread.

var session: GameSession = null
var last_players_snapshot: Array[PlayerData] = []
var loaded_custom_map_script: Script = null
var loaded_custom_map_path: String = ""
var loaded_custom_bot_scripts: Dictionary = {} # { strategy_id: Script }
var loaded_custom_card_scripts: Array[Script] = []

var _turn_timer: Timer
var _timer_paused_count: int = 0
var _ownership_lens_enabled: bool = false
var _ownership_focus_player: String = ""


func _ready() -> void:
	_turn_timer = Timer.new()
	_turn_timer.name = "TurnCountdownTimer"
	_turn_timer.wait_time = 1.0
	_turn_timer.one_shot = false
	_turn_timer.timeout.connect(_on_turn_timer_tick)
	add_child(_turn_timer)


func has_active_session() -> bool:
	return session != null


func clear_session() -> void:
	_turn_timer.stop()
	_timer_paused_count = 0
	session = null
	set_ownership_lens(false, "")


func start_new_game(players: Array[PlayerData], custom_board: BoardModel = null) -> void:
	clear_session()
	var board := custom_board
	if board == null:
		if loaded_custom_map_script != null:
			var gen = loaded_custom_map_script.new()
			if gen != null and gen.has_method("generate_board"):
				board = gen.generate_board()
		if board == null:
			board = StandardMapGenerator.new().generate_board()

	session = GameSession.create_new(players, board)
	session.custom_map_script_path = loaded_custom_map_path
	session.event_callback = _forward_session_event

	# Inject any pre-loaded custom experiment card mods into deck
	for card_script in loaded_custom_card_scripts:
		var inst = card_script.new()
		if inst != null and inst.has_method("create_card_data"):
			var cdata: CardData = inst.create_card_data()
			session.deck.add_plugin_card(cdata, session.dice_service.rng)

	last_players_snapshot = session.players.duplicate()
	session.start_game()


func adopt_loaded_session(loaded_session: GameSession, file_path: String = "") -> void:
	clear_session()
	session = loaded_session
	session.event_callback = _forward_session_event
	last_players_snapshot = session.players.duplicate()

	if session.current_phase == BananaEnums.TurnPhase.TRADE_BUILD:
		_turn_timer.start()

	EventBus.game_loaded.emit(file_path)
	EventBus.phase_changed.emit(session.get_phase_label())
	EventBus.state_refreshed.emit()


func pause_turn_timer() -> void:
	_timer_paused_count += 1
	_turn_timer.paused = true


func resume_turn_timer() -> void:
	_timer_paused_count = maxi(_timer_paused_count - 1, 0)
	if _timer_paused_count == 0:
		_turn_timer.paused = false


func set_ownership_lens(enabled: bool, focus_player_name: String = "") -> void:
	_ownership_lens_enabled = enabled
	_ownership_focus_player = focus_player_name
	EventBus.ownership_lens_changed.emit(_ownership_lens_enabled, _ownership_focus_player)


func is_ownership_lens_enabled() -> bool:
	return _ownership_lens_enabled


func get_ownership_focus_player() -> String:
	return _ownership_focus_player


func _on_turn_timer_tick() -> void:
	if session == null or session.is_game_over():
		_turn_timer.stop()
		return
	if session.current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		_turn_timer.stop()
		return
	session.timer_seconds_left = maxi(session.timer_seconds_left - 1, 0)
	EventBus.timer_tick.emit(session.timer_seconds_left)
	if session.timer_seconds_left <= 0:
		_turn_timer.stop()
		session.force_end_turn_on_timeout()


func _forward_session_event(event_name: String, payload: Dictionary) -> void:
	match event_name:
		"turn_started":
			EventBus.turn_started.emit(String(payload["player_name"]), String(payload["instruction"]))
		"turn_ended":
			_turn_timer.stop()
			EventBus.turn_ended.emit(String(payload["player_name"]))
		"phase_changed":
			if session != null and session.current_phase == BananaEnums.TurnPhase.TRADE_BUILD:
				EventBus.timer_tick.emit(session.timer_seconds_left)
				_turn_timer.paused = (_timer_paused_count > 0)
				_turn_timer.start()
			else:
				_turn_timer.stop()
			EventBus.phase_changed.emit(String(payload["phase"]))
		"timer_expired":
			EventBus.timer_expired.emit(String(payload["player_name"]))
		"dice_rolled":
			EventBus.dice_rolled.emit(
				String(payload["player_name"]),
				int(payload["die1"]),
				int(payload["die2"]),
				int(payload["total"]),
				bool(payload["is_setup"])
			)
		"dice_seven_rolled":
			EventBus.dice_seven_rolled.emit(String(payload["player_name"]))
		"production_resolved":
			EventBus.production_resolved.emit(payload)
		"bank_shortage":
			EventBus.bank_shortage.emit(int(payload["resource_type"]))
		"road_built":
			EventBus.road_built.emit(String(payload["player_name"]), int(payload["path_id"]))
		"watchtower_built":
			EventBus.watchtower_built.emit(String(payload["player_name"]), int(payload["intersection_id"]))
		"laboratory_built":
			EventBus.laboratory_built.emit(String(payload["player_name"]), int(payload["intersection_id"]))
		"robber_moved":
			EventBus.robber_moved.emit(
				String(payload["player_name"]),
				int(payload["target_hex_id"]),
				payload.get("steal_candidates", [])
			)
		"resource_stolen":
			EventBus.resource_stolen.emit(
				String(payload["thief_name"]),
				String(payload["victim_name"]),
				int(payload["resource_type"])
			)
		"resources_discarded":
			EventBus.resources_discarded.emit(String(payload["player_name"]), int(payload["total_discarded"]))
		"dev_card_bought":
			EventBus.dev_card_bought.emit(String(payload["player_name"]), int(payload["card_type"]), String(payload["card_name"]))
		"dev_card_played":
			EventBus.dev_card_played.emit(String(payload["player_name"]), int(payload["card_type"]), String(payload["card_name"]))
		"knight_activated":
			EventBus.knight_activated.emit(String(payload["player_name"]))
		"road_building_activated":
			EventBus.road_building_activated.emit(String(payload["player_name"]))
		"monopoly_played":
			EventBus.monopoly_played.emit(String(payload["player_name"]), int(payload["resource_type"]), int(payload["total_taken"]))
		"longest_road_changed":
			EventBus.longest_road_changed.emit(String(payload["new_holder"]), int(payload["length"]))
		"largest_army_changed":
			EventBus.largest_army_changed.emit(String(payload["new_holder"]), int(payload["knights"]))
		"trade_completed":
			EventBus.trade_completed.emit(String(payload["summary"]))
		"maritime_trade_done":
			EventBus.maritime_trade_done.emit(
				String(payload["player_name"]),
				int(payload["give_type"]),
				int(payload["give_amt"]),
				int(payload["receive_type"]),
				int(payload["receive_amt"])
			)
		"victory_declared":
			_turn_timer.stop()
			if session != null:
				last_players_snapshot = session.players.duplicate()
			EventBus.victory_declared.emit(String(payload["winner_name"]))
		"activity_logged":
			EventBus.activity_logged.emit(String(payload["message"]), String(payload.get("category", "info")))
		"state_refreshed":
			EventBus.state_refreshed.emit()

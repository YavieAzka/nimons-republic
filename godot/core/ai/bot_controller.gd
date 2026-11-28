class_name BotController
extends Node
## Real-time Node wrapper that listens to EventBus and paces BotSimulator steps with smooth delays.

@export var step_delay_seconds: float = 0.65

var _is_acting: bool = false
var _connected: bool = false


func _ready() -> void:
	_connect_signals()
	call_deferred("_check_and_act")


func _exit_tree() -> void:
	_disconnect_signals()


func _get_bus() -> Node:
	return get_node_or_null("/root/EventBus")


func _get_gm() -> Node:
	return get_node_or_null("/root/GameManager")


func _connect_signals() -> void:
	if _connected:
		return
	var bus := _get_bus()
	if bus == null:
		return
	bus.turn_started.connect(_on_state_trigger)
	bus.phase_changed.connect(_on_phase_trigger)
	bus.state_refreshed.connect(_on_refresh_trigger)
	_connected = true


func _disconnect_signals() -> void:
	if not _connected:
		return
	var bus := _get_bus()
	if bus != null:
		if bus.turn_started.is_connected(_on_state_trigger):
			bus.turn_started.disconnect(_on_state_trigger)
		if bus.phase_changed.is_connected(_on_phase_trigger):
			bus.phase_changed.disconnect(_on_phase_trigger)
		if bus.state_refreshed.is_connected(_on_refresh_trigger):
			bus.state_refreshed.disconnect(_on_refresh_trigger)
	_connected = false


func _on_state_trigger(_player_name: String, _instruction: String) -> void:
	call_deferred("_check_and_act")


func _on_phase_trigger(_phase_name: String) -> void:
	call_deferred("_check_and_act")


func _on_refresh_trigger() -> void:
	call_deferred("_check_and_act")


func _check_and_act() -> void:
	if _is_acting or not is_inside_tree():
		return
	var gm := _get_gm()
	if gm == null:
		return
	var session: GameSession = gm.session
	if session == null or session.is_game_over():
		return

	# Any bot needing to discard on dice 7 acts automatically even during a human turn
	if session.current_phase == BananaEnums.TurnPhase.ROBBER_DISCARD:
		var bot_to_discard := BotSimulator.find_pending_bot_discard(session)
		if bot_to_discard != null:
			_is_acting = true
			await get_tree().create_timer(0.35).timeout
			if is_inside_tree() and gm.session == session and session.current_phase == BananaEnums.TurnPhase.ROBBER_DISCARD:
				BotSimulator.execute_bot_discard(session, bot_to_discard)
			_is_acting = false
			call_deferred("_check_and_act")
			return

	var current := session.get_current_player()
	if current == null or not current.is_bot:
		return

	_is_acting = true
	await get_tree().create_timer(step_delay_seconds).timeout

	if not is_inside_tree() or gm.session != session or session.is_game_over():
		_is_acting = false
		return
	if session.get_current_player() != current:
		_is_acting = false
		return

	BotSimulator.execute_single_bot_step(session, current, gm.loaded_custom_bot_scripts)
	_is_acting = false
	call_deferred("_check_and_act")

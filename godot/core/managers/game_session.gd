class_name GameSession
extends RefCounted
## Pure GDScript game state & turn orchestrator for one complete Banana Republic match.
## Zero Node3D/Control dependencies — fully runnable and testable headless.
## Fixes all Java core bugs: Secret VP counting, clean new-game state, single end_turn() cleanup,
## Lab win check, single robber_tile_id truth, and full Save/Load fidelity.

const TURN_DURATION_SECONDS: int = 90

var board: BoardModel
var players: Array[PlayerData] = []
var players_by_name: Dictionary = {}
var economy: EconomyData = EconomyData.new()
var deck: DeckData = DeckData.new()
var dice_service: DiceService = DiceService.new()

var score_manager: ScoreManager = ScoreManager.new()
var build_manager: BuildManager = BuildManager.new()
var production_manager: ProductionManager = ProductionManager.new()
var robber_manager: RobberManager = RobberManager.new()
var trade_manager: TradeManager = TradeManager.new()
var card_manager: CardManager = CardManager.new()

# Turn & Setup state
var current_phase: int = BananaEnums.TurnPhase.SETUP
var setup_step: int = BananaEnums.SetupStep.DETERMINE_ORDER
var turn_order_names: Array[String] = []
var current_player_index: int = 0

var setup_players_to_roll: Array[String] = []
var setup_roll_index: int = 0
var setup_rolls: Dictionary = {} # player_name -> int
var setup_clockwise_order: Array[String] = []
var setup_player_index: int = 0
var pending_setup_intersection_id: int = -1

# Normal play & Robber state
var has_rolled_this_turn: bool = false
var last_die1: int = 0
var last_die2: int = 0
var last_dice_total: int = 0
var free_roads_remaining: int = 0
var debug_free_build: bool = false
var pending_discards: Dictionary = {} # player_name -> required_count
var robber_steal_candidates: Array[String] = []
var turn_number: int = 1
var timer_seconds_left: int = TURN_DURATION_SECONDS
var winner_name: String = ""
var custom_map_script_path: String = ""

# Optional callback: func(event_name: String, payload: Dictionary) -> void
var event_callback: Callable = Callable()


static func create_new(p_players: Array[PlayerData], p_board: BoardModel = null, seed_val: int = -1) -> GameSession:
	var s := GameSession.new()
	s.dice_service = DiceService.new(seed_val)
	s.board = p_board if p_board != null else StandardMapGenerator.new().generate_board()
	s.economy.reset()
	s.deck.init_standard(s.dice_service.rng)

	for p in p_players:
		s.players.append(p)
		s.players_by_name[p.player_name] = p
		s.turn_order_names.append(p.player_name)

	return s


func start_game() -> void:
	current_phase = BananaEnums.TurnPhase.SETUP
	setup_step = BananaEnums.SetupStep.DETERMINE_ORDER
	setup_players_to_roll = turn_order_names.duplicate()
	setup_roll_index = 0
	setup_rolls.clear()
	setup_clockwise_order.clear()
	setup_player_index = 0
	pending_setup_intersection_id = -1
	has_rolled_this_turn = false
	free_roads_remaining = 0
	winner_name = ""
	turn_number = 1

	_select_current_player_by_name(setup_players_to_roll[0])
	_emit("phase_changed", {"phase": get_phase_label()})
	_emit("turn_started", {
		"player_name": get_current_player().player_name,
		"instruction": "Roll the dice to determine turn order.",
	})


func start_normal_play_direct() -> void:
	## Helper for testing / skipping setup phase directly into normal Roll phase.
	current_phase = BananaEnums.TurnPhase.ROLL
	setup_step = BananaEnums.SetupStep.DONE
	current_player_index = 0
	has_rolled_this_turn = false
	free_roads_remaining = 0
	timer_seconds_left = TURN_DURATION_SECONDS
	_emit("phase_changed", {"phase": get_phase_label()})
	_emit("turn_started", {
		"player_name": get_current_player().player_name,
		"instruction": "Roll the dice to begin your turn.",
	})


func get_current_player() -> PlayerData:
	if turn_order_names.is_empty():
		return null
	var idx := clampi(current_player_index, 0, turn_order_names.size() - 1)
	return players_by_name.get(turn_order_names[idx], null)


func get_player_by_name(p_name: String) -> PlayerData:
	return players_by_name.get(p_name, null)


func is_setup_phase() -> bool:
	return current_phase == BananaEnums.TurnPhase.SETUP


func is_game_over() -> bool:
	return current_phase == BananaEnums.TurnPhase.GAME_OVER


func get_phase_label() -> String:
	match current_phase:
		BananaEnums.TurnPhase.SETUP:
			match setup_step:
				BananaEnums.SetupStep.DETERMINE_ORDER:
					return "SETUP: ORDER"
				BananaEnums.SetupStep.ROUND1_SETTLEMENT, BananaEnums.SetupStep.ROUND2_SETTLEMENT:
					return "SETUP: WATCHTOWER"
				BananaEnums.SetupStep.ROUND1_ROAD, BananaEnums.SetupStep.ROUND2_ROAD:
					return "SETUP: PIPE"
				_:
					return "SETUP"
		BananaEnums.TurnPhase.ROLL:
			return "ROLL DICE"
		BananaEnums.TurnPhase.ROBBER_DISCARD:
			return "ROBBER: DISCARD"
		BananaEnums.TurnPhase.ROBBER_MOVE:
			return "ROBBER: MOVE"
		BananaEnums.TurnPhase.ROBBER_STEAL:
			return "ROBBER: STEAL"
		BananaEnums.TurnPhase.TRADE_BUILD:
			return "BUILD / TRADE"
		BananaEnums.TurnPhase.END:
			return "END TURN"
		BananaEnums.TurnPhase.GAME_OVER:
			return "VICTORY"
		_:
			return "UNKNOWN"


# ==============================================================================
# DICE ROLLING (Setup Order + Normal Play)
# ==============================================================================

func roll_dice(manual_d1: int = 0, manual_d2: int = 0) -> Dictionary:
	if is_game_over():
		return {"ok": false, "error": "Game is already over."}

	if manual_d1 >= 1 and manual_d1 <= 6 and manual_d2 >= 1 and manual_d2 <= 6:
		dice_service.set_manual_roll(manual_d1, manual_d2)

	# Branch 1: Setup order determination
	if current_phase == BananaEnums.TurnPhase.SETUP:
		if setup_step != BananaEnums.SetupStep.DETERMINE_ORDER:
			return {"ok": false, "error": "Dice cannot be rolled during placement step."}
		return _handle_setup_order_roll()

	# Branch 2: Normal Roll Phase
	if current_phase != BananaEnums.TurnPhase.ROLL or has_rolled_this_turn:
		return {"ok": false, "error": "Cannot roll dice right now."}

	var rolled := dice_service.roll()
	last_die1 = int(rolled["die1"])
	last_die2 = int(rolled["die2"])
	last_dice_total = int(rolled["total"])
	has_rolled_this_turn = true

	var active := get_current_player()
	_emit("dice_rolled", {
		"player_name": active.player_name,
		"die1": last_die1,
		"die2": last_die2,
		"total": last_dice_total,
		"is_setup": false,
	})
	_emit("activity_logged", {
		"message": "%s rolled %d (%d + %d)." % [active.player_name, last_dice_total, last_die1, last_die2],
		"category": "dice",
	})

	if last_dice_total == 7:
		_activate_robber_on_seven(active)
		return {"ok": true, "die1": last_die1, "die2": last_die2, "total": 7, "robber": true}

	var prod := production_manager.produce(board, economy, players_by_name, last_dice_total)
	for res_short in prod["shortages"]:
		_emit("bank_shortage", {"resource_type": res_short})
		_emit("activity_logged", {
			"message": "Bank shortage on %s — no players received it." % BananaEnums.resource_display_name(res_short),
			"category": "warning",
		})
	if not prod["distribution"].is_empty():
		_emit("production_resolved", {
			"distribution": prod["distribution"],
			"producing_tile_ids": prod["producing_tile_ids"],
		})

	_enter_trade_build_phase()
	return {"ok": true, "die1": last_die1, "die2": last_die2, "total": last_dice_total, "production": prod}


func _handle_setup_order_roll() -> Dictionary:
	var roller_name: String = setup_players_to_roll[setup_roll_index]
	var rolled := dice_service.roll()
	last_die1 = int(rolled["die1"])
	last_die2 = int(rolled["die2"])
	last_dice_total = int(rolled["total"])
	setup_rolls[roller_name] = last_dice_total

	_emit("dice_rolled", {
		"player_name": roller_name,
		"die1": last_die1,
		"die2": last_die2,
		"total": last_dice_total,
		"is_setup": true,
	})
	_emit("activity_logged", {
		"message": "[Setup] %s rolled %d for turn order." % [roller_name, last_dice_total],
		"category": "dice",
	})

	setup_roll_index += 1
	if setup_roll_index < setup_players_to_roll.size():
		var next_name: String = setup_players_to_roll[setup_roll_index]
		_select_current_player_by_name(next_name)
		_emit("turn_started", {
			"player_name": next_name,
			"instruction": "Roll the dice to determine turn order.",
		})
	else:
		_evaluate_setup_order_rolls()

	return {"ok": true, "die1": last_die1, "die2": last_die2, "total": last_dice_total, "is_setup": true}


func _evaluate_setup_order_rolls() -> void:
	var max_roll: int = -1
	for pname in setup_players_to_roll:
		max_roll = maxi(max_roll, int(setup_rolls.get(pname, 0)))

	var tied: Array[String] = []
	for pname in setup_players_to_roll:
		if int(setup_rolls.get(pname, 0)) == max_roll:
			tied.append(pname)

	if tied.size() > 1:
		_emit("activity_logged", {
			"message": "[Setup] Tie at %d between %s — rolling again!" % [max_roll, ", ".join(tied)],
			"category": "system",
		})
		setup_players_to_roll = tied
		setup_roll_index = 0
		setup_rolls.clear()
		_select_current_player_by_name(tied[0])
		_emit("turn_started", {
			"player_name": tied[0],
			"instruction": "Tie-breaker! Roll the dice again.",
		})
		return

	var first_name: String = tied[0]
	var start_idx: int = turn_order_names.find(first_name)
	setup_clockwise_order.clear()
	for i in range(turn_order_names.size()):
		setup_clockwise_order.append(turn_order_names[(start_idx + i) % turn_order_names.size()])

	# Reorder turn_order_names clockwise from winner so normal play matches setup order!
	turn_order_names = setup_clockwise_order.duplicate()
	setup_player_index = 0
	setup_step = BananaEnums.SetupStep.ROUND1_SETTLEMENT
	_select_current_player_by_name(first_name)

	_emit("activity_logged", {
		"message": "[Setup] %s won the order roll (%d) and goes first!" % [first_name, max_roll],
		"category": "system",
	})
	_emit("phase_changed", {"phase": get_phase_label()})
	_emit("turn_started", {
		"player_name": first_name,
		"instruction": "Place your first Watchtower on any valid intersection.",
	})


# ==============================================================================
# BUILDING ACTIONS (Setup & Normal Play)
# ==============================================================================

func build_watchtower(player: PlayerData, inter_id: int) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}

	var is_setup := (current_phase == BananaEnums.TurnPhase.SETUP)
	if is_setup:
		if setup_step != BananaEnums.SetupStep.ROUND1_SETTLEMENT and setup_step != BananaEnums.SetupStep.ROUND2_SETTLEMENT:
			return {"ok": false, "error": "Not in Watchtower setup step."}
	elif current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "error": "Watchtowers can only be built during Build/Trade phase."}

	var res := build_manager.build_watchtower(board, economy, score_manager, players, player, inter_id, is_setup, debug_free_build)
	if not res["ok"]:
		return res

	_emit("watchtower_built", {"player_name": player.player_name, "intersection_id": inter_id})
	_emit("activity_logged", {
		"message": "%s built a Watchtower at intersection #%d." % [player.player_name, inter_id],
		"category": "build",
	})
	_emit_road_achievement_if_changed(res.get("road_update", {}))

	if is_setup:
		pending_setup_intersection_id = inter_id
		setup_step = BananaEnums.SetupStep.ROUND1_ROAD if setup_step == BananaEnums.SetupStep.ROUND1_SETTLEMENT else BananaEnums.SetupStep.ROUND2_ROAD
		_emit("phase_changed", {"phase": get_phase_label()})
		_emit("turn_started", {
			"player_name": player.player_name,
			"instruction": "Place 1 Transport Pipe adjacent to your new Watchtower.",
		})
	else:
		_check_and_declare_victory(player)

	_emit("state_refreshed", {})
	return res


func build_road(player: PlayerData, path_id: int) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}

	var is_setup := (current_phase == BananaEnums.TurnPhase.SETUP)
	if is_setup:
		if setup_step != BananaEnums.SetupStep.ROUND1_ROAD and setup_step != BananaEnums.SetupStep.ROUND2_ROAD:
			return {"ok": false, "error": "Not in Transport Pipe setup step."}
		var res := build_manager.build_road_setup(board, score_manager, players, player, path_id, pending_setup_intersection_id)
		if not res["ok"]:
			return res
		_emit("road_built", {"player_name": player.player_name, "path_id": path_id})
		_emit("activity_logged", {
			"message": "%s placed a setup Transport Pipe at path #%d." % [player.player_name, path_id],
			"category": "build",
		})
		if setup_step == BananaEnums.SetupStep.ROUND2_ROAD and pending_setup_intersection_id >= 0:
			var init_dist := production_manager.give_initial_resources(board, economy, player, pending_setup_intersection_id)
			if not init_dist.is_empty():
				_emit("production_resolved", {"distribution": init_dist, "producing_tile_ids": []})
		pending_setup_intersection_id = -1
		_advance_setup_turn()
		_emit("state_refreshed", {})
		return res

	if current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "error": "Transport Pipes can only be built during Build/Trade phase."}

	var use_free: bool = free_roads_remaining > 0
	var res := build_manager.build_road(board, economy, score_manager, players, player, path_id, use_free, debug_free_build)
	if not res["ok"]:
		return res

	if use_free:
		free_roads_remaining = maxi(free_roads_remaining - 1, 0)

	_emit("road_built", {"player_name": player.player_name, "path_id": path_id})
	_emit("activity_logged", {
		"message": "%s built a Transport Pipe at path #%d%s." % [player.player_name, path_id, " (free)" if use_free else ""],
		"category": "build",
	})
	_emit_road_achievement_if_changed(res.get("road_update", {}))
	_check_and_declare_victory(player)
	_emit("state_refreshed", {})
	return res


func upgrade_to_laboratory(player: PlayerData, inter_id: int) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}
	if current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "error": "Laboratories can only be upgraded during Build/Trade phase."}

	var res := build_manager.upgrade_to_laboratory(board, economy, player, inter_id, debug_free_build)
	if not res["ok"]:
		return res

	_emit("laboratory_built", {"player_name": player.player_name, "intersection_id": inter_id})
	_emit("activity_logged", {
		"message": "%s upgraded a Watchtower to a Laboratory at #%d." % [player.player_name, inter_id],
		"category": "build",
	})
	# Fixed Java bug: always check victory immediately on Laboratory upgrade!
	_check_and_declare_victory(player)
	_emit("state_refreshed", {})
	return res


func _advance_setup_turn() -> void:
	var n: int = setup_clockwise_order.size()
	if setup_step == BananaEnums.SetupStep.ROUND1_ROAD:
		setup_player_index += 1
		if setup_player_index >= n:
			setup_player_index = n - 1
			setup_step = BananaEnums.SetupStep.ROUND2_SETTLEMENT
			var p_name: String = setup_clockwise_order[setup_player_index]
			_select_current_player_by_name(p_name)
			_emit("phase_changed", {"phase": get_phase_label()})
			_emit("turn_started", {
				"player_name": p_name,
				"instruction": "Round 2 (Snake Draft): Place your second Watchtower to gain starting resources.",
			})
			return
		else:
			setup_step = BananaEnums.SetupStep.ROUND1_SETTLEMENT
	elif setup_step == BananaEnums.SetupStep.ROUND2_ROAD:
		setup_player_index -= 1
		if setup_player_index < 0:
			setup_step = BananaEnums.SetupStep.DONE
			current_phase = BananaEnums.TurnPhase.ROLL
			current_player_index = 0
			has_rolled_this_turn = false
			free_roads_remaining = 0
			timer_seconds_left = TURN_DURATION_SECONDS
			var first_p := get_current_player()
			_emit("activity_logged", {
				"message": "Setup complete! %s begins the first normal turn." % first_p.player_name,
				"category": "system",
			})
			_emit("phase_changed", {"phase": get_phase_label()})
			_emit("turn_started", {
				"player_name": first_p.player_name,
				"instruction": "Setup complete! Roll the dice to start your turn.",
			})
			return
		else:
			setup_step = BananaEnums.SetupStep.ROUND2_SETTLEMENT

	var next_name: String = setup_clockwise_order[setup_player_index]
	_select_current_player_by_name(next_name)
	_emit("phase_changed", {"phase": get_phase_label()})
	_emit("turn_started", {
		"player_name": next_name,
		"instruction": "Place your Watchtower on any valid intersection.",
	})


# ==============================================================================
# EXPERIMENT CARDS
# ==============================================================================

func buy_dev_card(player: PlayerData) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}
	if current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "error": "Experiment Cards can only be purchased during Build/Trade phase."}

	var res := build_manager.buy_dev_card(economy, deck, player, debug_free_build)
	if not res["ok"]:
		return res

	var card: CardData = res["card"]
	_emit("dev_card_bought", {
		"player_name": player.player_name,
		"card_type": card.card_type,
		"card_name": card.card_name,
	})
	_emit("activity_logged", {
		"message": "%s purchased an Experiment Card." % player.player_name,
		"category": "card",
	})
	# Fixed Java bug: buying a VictoryPointCard immediately counts toward Secret VP & checks victory!
	if card.is_victory_point():
		_check_and_declare_victory(player)
	_emit("state_refreshed", {})
	return res


func play_dev_card(player: PlayerData, card: CardData, params: Dictionary = {}) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}

	var res := card_manager.play_card(self, player, card, params)
	if not res["ok"]:
		return res

	_emit("dev_card_played", {
		"player_name": player.player_name,
		"card_type": card.card_type,
		"card_name": card.card_name,
	})

	match card.card_type:
		BananaEnums.CardType.KNIGHT:
			_emit("activity_logged", {
				"message": "%s played Knight! Choose a new tile for the Purple Nimon." % player.player_name,
				"category": "card",
			})
			var army_update: Dictionary = res.get("army_update", {})
			if army_update.get("changed", false):
				_emit("largest_army_changed", {
					"new_holder": army_update["new_holder"],
					"knights": army_update["knights"],
				})
				_emit("activity_logged", {
					"message": "%s claimed Largest Army (%d Knights)! +2 VP" % [army_update["new_holder"], army_update["knights"]],
					"category": "achievement",
				})
			current_phase = BananaEnums.TurnPhase.ROBBER_MOVE
			_emit("phase_changed", {"phase": get_phase_label()})
			_emit("knight_activated", {"player_name": player.player_name})
			_check_and_declare_victory(player)

		BananaEnums.CardType.ROAD_BUILDING:
			_emit("activity_logged", {
				"message": "%s played Road Building — 2 free Transport Pipes!" % player.player_name,
				"category": "card",
			})
			_emit("road_building_activated", {"player_name": player.player_name})

		BananaEnums.CardType.MONOPOLY:
			var rtype: int = int(res.get("resource_type", 0))
			var taken: int = int(res.get("total_taken", 0))
			_emit("monopoly_played", {
				"player_name": player.player_name,
				"resource_type": rtype,
				"total_taken": taken,
			})
			_emit("activity_logged", {
				"message": "%s played Monopoly on %s (collected %d)." % [player.player_name, BananaEnums.resource_display_name(rtype), taken],
				"category": "card",
			})

	_emit("state_refreshed", {})
	return res


# ==============================================================================
# ROBBER (PURPLE NIMON)
# ==============================================================================

func _activate_robber_on_seven(active: PlayerData) -> void:
	pending_discards = robber_manager.get_discard_requirements(players)
	robber_steal_candidates.clear()
	_emit("dice_seven_rolled", {
		"player_name": active.player_name,
		"discard_requirements": pending_discards.duplicate(),
	})

	if not pending_discards.is_empty():
		current_phase = BananaEnums.TurnPhase.ROBBER_DISCARD
	else:
		current_phase = BananaEnums.TurnPhase.ROBBER_MOVE
	_emit("phase_changed", {"phase": get_phase_label()})


func submit_discard(player: PlayerData, discard_map: Dictionary) -> Dictionary:
	if current_phase != BananaEnums.TurnPhase.ROBBER_DISCARD:
		return {"ok": false, "error": "Not in discard phase."}
	if not pending_discards.has(player.player_name):
		return {"ok": false, "error": "%s does not need to discard." % player.player_name}

	var required: int = int(pending_discards[player.player_name])
	var res := robber_manager.execute_discard(economy, player, discard_map, required)
	if not res["ok"]:
		return res

	pending_discards.erase(player.player_name)
	_emit("resources_discarded", {"player_name": player.player_name, "total_discarded": required})
	_emit("activity_logged", {
		"message": "%s discarded %d resource cards." % [player.player_name, required],
		"category": "robber",
	})

	if pending_discards.is_empty():
		current_phase = BananaEnums.TurnPhase.ROBBER_MOVE
		_emit("phase_changed", {"phase": get_phase_label()})

	_emit("state_refreshed", {})
	return res


func move_robber(player: PlayerData, target_hex_id: int) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}
	if current_phase != BananaEnums.TurnPhase.ROBBER_MOVE:
		return {"ok": false, "error": "Not in robber movement phase."}

	var res := robber_manager.move_robber(board, target_hex_id)
	if not res["ok"]:
		return res

	var candidates := robber_manager.get_steal_candidates(board, players_by_name, target_hex_id, player.player_name)
	robber_steal_candidates.clear()
	for c in candidates:
		robber_steal_candidates.append(c.player_name)

	_emit("robber_moved", {
		"player_name": player.player_name,
		"target_hex_id": target_hex_id,
		"steal_candidates": robber_steal_candidates.duplicate(),
	})
	_emit("activity_logged", {
		"message": "%s moved the Purple Nimon to tile #%d." % [player.player_name, target_hex_id],
		"category": "robber",
	})

	if not robber_steal_candidates.is_empty():
		current_phase = BananaEnums.TurnPhase.ROBBER_STEAL
		_emit("phase_changed", {"phase": get_phase_label()})
	else:
		_enter_trade_build_phase()

	_emit("state_refreshed", {})
	return {"ok": true, "target_hex_id": target_hex_id, "steal_candidates": robber_steal_candidates.duplicate()}


func steal_from(thief: PlayerData, victim: PlayerData) -> Dictionary:
	if is_game_over() or thief != get_current_player():
		return {"ok": false, "error": "Not your turn."}
	if current_phase != BananaEnums.TurnPhase.ROBBER_STEAL:
		return {"ok": false, "error": "Not in robber steal phase."}
	if victim == null or not robber_steal_candidates.has(victim.player_name):
		return {"ok": false, "error": "Invalid steal target."}

	var res := robber_manager.steal_random(thief, victim, dice_service.rng)
	if not res["ok"]:
		return res

	robber_steal_candidates.clear()
	_emit("resource_stolen", {
		"thief_name": thief.player_name,
		"victim_name": victim.player_name,
		"resource_type": res["stolen_resource"],
	})
	_emit("activity_logged", {
		"message": "%s stole 1 resource card from %s." % [thief.player_name, victim.player_name],
		"category": "robber",
	})

	_enter_trade_build_phase()
	_emit("state_refreshed", {})
	return res


# ==============================================================================
# TRADE
# ==============================================================================

func accept_player_trade(offering: PlayerData, target: PlayerData, offer_map: Dictionary, request_map: Dictionary) -> Dictionary:
	if is_game_over():
		return {"ok": false, "error": "Game is over."}
	if current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "error": "Trading is only allowed during Build/Trade phase."}
	var active := get_current_player()
	if offering != active and target != active:
		return {"ok": false, "error": "Trade must involve the active player."}

	var res := trade_manager.execute_player_trade(offering, target, offer_map, request_map)
	if not res["ok"]:
		return res

	var summary := "%s traded with %s." % [offering.player_name, target.player_name]
	_emit("trade_completed", {"summary": summary})
	_emit("activity_logged", {"message": summary, "category": "trade"})
	_emit("state_refreshed", {})
	return res


func maritime_trade(player: PlayerData, give_res: int, give_amt: int, receive_res: int, receive_amt: int, ratio_override: int = -1) -> Dictionary:
	if is_game_over() or player != get_current_player():
		return {"ok": false, "error": "Not your turn."}
	if current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "error": "Maritime trading is only allowed during Build/Trade phase."}

	var res := trade_manager.execute_maritime_trade(board, economy, player, give_res, give_amt, receive_res, receive_amt, ratio_override)
	if not res["ok"]:
		return res

	_emit("maritime_trade_done", {
		"player_name": player.player_name,
		"give_type": give_res,
		"give_amt": give_amt,
		"receive_type": receive_res,
		"receive_amt": receive_amt,
	})
	_emit("activity_logged", {
		"message": "%s traded %d %s for %d %s with the Bank." % [
			player.player_name,
			give_amt, BananaEnums.resource_display_name(give_res),
			receive_amt, BananaEnums.resource_display_name(receive_res),
		],
		"category": "trade",
	})
	_emit("state_refreshed", {})
	return res


# ==============================================================================
# END TURN & VICTORY (Single unified cleanup path — fixes Java timer bypass!)
# ==============================================================================

func end_turn(requesting_player: PlayerData = null) -> Dictionary:
	if is_game_over():
		return {"ok": false, "error": "Game is over."}
	if current_phase == BananaEnums.TurnPhase.SETUP:
		return {"ok": false, "error": "Cannot end turn during Setup."}
	if current_phase == BananaEnums.TurnPhase.ROBBER_DISCARD or current_phase == BananaEnums.TurnPhase.ROBBER_MOVE or current_phase == BananaEnums.TurnPhase.ROBBER_STEAL:
		return {"ok": false, "error": "Resolve the Purple Nimon action before ending your turn."}

	var active := get_current_player()
	if requesting_player != null and requesting_player != active:
		return {"ok": false, "error": "Only the active player can end the turn."}

	# Unified cleanup (runs for human End Turn, Bot End Turn, AND Timer expiration!)
	card_manager.on_turn_end(players)
	free_roads_remaining = 0

	if _check_and_declare_victory(active):
		return {"ok": true, "victory": true, "winner": winner_name}

	var ended_name := active.player_name
	_emit("turn_ended", {"player_name": ended_name})

	current_player_index = (current_player_index + 1) % turn_order_names.size()
	turn_number += 1
	has_rolled_this_turn = false
	timer_seconds_left = TURN_DURATION_SECONDS
	current_phase = BananaEnums.TurnPhase.ROLL

	var next_player := get_current_player()
	_emit("phase_changed", {"phase": get_phase_label()})
	_emit("turn_started", {
		"player_name": next_player.player_name,
		"instruction": "Roll the dice to begin your turn.",
	})
	_emit("state_refreshed", {})
	return {"ok": true, "next_player": next_player.player_name}


func force_end_turn_on_timeout() -> Dictionary:
	## Called when 90s timer expires during Trade/Build phase.
	var active := get_current_player()
	if active == null or is_game_over():
		return {"ok": false}
	if current_phase == BananaEnums.TurnPhase.TRADE_BUILD:
		_emit("timer_expired", {"player_name": active.player_name})
		_emit("activity_logged", {
			"message": "Time expired — %s's turn ended automatically." % active.player_name,
			"category": "warning",
		})
		return end_turn(active)
	return {"ok": false}


func _enter_trade_build_phase() -> void:
	if is_game_over():
		return
	current_phase = BananaEnums.TurnPhase.TRADE_BUILD
	timer_seconds_left = TURN_DURATION_SECONDS
	_emit("phase_changed", {"phase": get_phase_label()})


func _check_and_declare_victory(priority_player: PlayerData = null) -> bool:
	if is_game_over():
		return true
	var winner := score_manager.check_victory(players, priority_player)
	if winner == null:
		return false
	winner_name = winner.player_name
	current_phase = BananaEnums.TurnPhase.GAME_OVER
	_emit("phase_changed", {"phase": get_phase_label()})
	_emit("victory_declared", {"winner_name": winner_name})
	_emit("activity_logged", {
		"message": "%s reached %d VP and founded Banana Republic!" % [winner_name, winner.get_total_vp()],
		"category": "victory",
	})
	return true


func _emit_road_achievement_if_changed(road_update: Dictionary) -> void:
	if not road_update.get("changed", false):
		return
	var holder: String = String(road_update.get("new_holder", ""))
	var length: int = int(road_update.get("length", 0))
	_emit("longest_road_changed", {"new_holder": holder, "length": length})
	if not holder.is_empty():
		_emit("activity_logged", {
			"message": "%s claimed Longest Road (%d pipes)! +2 VP" % [holder, length],
			"category": "achievement",
		})
		_check_and_declare_victory(get_player_by_name(holder))
	else:
		_emit("activity_logged", {
			"message": "Longest Road returned to the bank (%s)." % String(road_update.get("reason", "")),
			"category": "achievement",
		})


func _select_current_player_by_name(p_name: String) -> void:
	var idx := turn_order_names.find(p_name)
	if idx >= 0:
		current_player_index = idx


func _emit(event_name: String, payload: Dictionary) -> void:
	if event_callback.is_valid():
		event_callback.call(event_name, payload)


# ==============================================================================
# SERIALIZATION (Lossless JSON Save / Load — no reflection!)
# ==============================================================================

func to_dict() -> Dictionary:
	var p_arr: Array = []
	for p in players:
		p_arr.append(p.to_dict())

	return {
		"version": "2.0-godot",
		"timestamp": Time.get_unix_time_from_system(),
		"current_phase": current_phase,
		"setup_step": setup_step,
		"turn_order_names": turn_order_names.duplicate(),
		"current_player_index": current_player_index,
		"setup_players_to_roll": setup_players_to_roll.duplicate(),
		"setup_roll_index": setup_roll_index,
		"setup_rolls": setup_rolls.duplicate(),
		"setup_clockwise_order": setup_clockwise_order.duplicate(),
		"setup_player_index": setup_player_index,
		"pending_setup_intersection_id": pending_setup_intersection_id,
		"has_rolled_this_turn": has_rolled_this_turn,
		"last_die1": last_die1,
		"last_die2": last_die2,
		"last_dice_total": last_dice_total,
		"free_roads_remaining": free_roads_remaining,
		"debug_free_build": debug_free_build,
		"pending_discards": pending_discards.duplicate(),
		"robber_steal_candidates": robber_steal_candidates.duplicate(),
		"card_played_this_turn": card_manager.card_played_this_turn,
		"turn_number": turn_number,
		"timer_seconds_left": timer_seconds_left,
		"winner_name": winner_name,
		"longest_road_holder_name": score_manager.longest_road_holder_name,
		"largest_army_holder_name": score_manager.largest_army_holder_name,
		"custom_map_script_path": custom_map_script_path,
		"board": board.to_dict(),
		"players": p_arr,
		"economy": economy.to_dict(),
		"deck": deck.to_dict(),
	}


static func from_dict(d: Dictionary) -> GameSession:
	var s := GameSession.new()
	s.board = BoardModel.from_dict(d.get("board", {}))
	s.economy = EconomyData.from_dict(d.get("economy", {}))
	s.deck = DeckData.from_dict(d.get("deck", {}))

	for pd in d.get("players", []):
		var p := PlayerData.from_dict(pd)
		s.players.append(p)
		s.players_by_name[p.player_name] = p

	s.current_phase = int(d.get("current_phase", BananaEnums.TurnPhase.ROLL))
	s.setup_step = int(d.get("setup_step", BananaEnums.SetupStep.DONE))
	for nm in d.get("turn_order_names", []):
		s.turn_order_names.append(String(nm))
	s.current_player_index = int(d.get("current_player_index", 0))

	for nm in d.get("setup_players_to_roll", []):
		s.setup_players_to_roll.append(String(nm))
	s.setup_roll_index = int(d.get("setup_roll_index", 0))
	s.setup_rolls = d.get("setup_rolls", {}).duplicate()
	for nm in d.get("setup_clockwise_order", []):
		s.setup_clockwise_order.append(String(nm))
	s.setup_player_index = int(d.get("setup_player_index", 0))
	s.pending_setup_intersection_id = int(d.get("pending_setup_intersection_id", -1))

	s.has_rolled_this_turn = bool(d.get("has_rolled_this_turn", false))
	s.last_die1 = int(d.get("last_die1", 0))
	s.last_die2 = int(d.get("last_die2", 0))
	s.last_dice_total = int(d.get("last_dice_total", 0))
	s.free_roads_remaining = int(d.get("free_roads_remaining", 0))
	s.debug_free_build = bool(d.get("debug_free_build", false))
	s.pending_discards = d.get("pending_discards", {}).duplicate()
	for nm in d.get("robber_steal_candidates", []):
		s.robber_steal_candidates.append(String(nm))
	s.card_manager.card_played_this_turn = bool(d.get("card_played_this_turn", false))
	s.turn_number = int(d.get("turn_number", 1))
	s.timer_seconds_left = int(d.get("timer_seconds_left", TURN_DURATION_SECONDS))
	s.winner_name = String(d.get("winner_name", ""))
	s.score_manager.longest_road_holder_name = String(d.get("longest_road_holder_name", ""))
	s.score_manager.largest_army_holder_name = String(d.get("largest_army_holder_name", ""))
	s.custom_map_script_path = String(d.get("custom_map_script_path", ""))

	# Sync special card flags on players cleanly from single source of truth
	for p in s.players:
		p.has_longest_road = (p.player_name == s.score_manager.longest_road_holder_name and not s.score_manager.longest_road_holder_name.is_empty())
		p.has_largest_army = (p.player_name == s.score_manager.largest_army_holder_name and not s.score_manager.largest_army_holder_name.is_empty())

	return s

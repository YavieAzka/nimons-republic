class_name BuildManager
extends RefCounted
## Executes building actions (Road, Watchtower, Laboratory, Buy Experiment Card)
## with atomic resource charging, building limits, and Longest Road / Victory updates.

const MAX_ROADS: int = 15
const MAX_WATCHTOWERS: int = 5
const MAX_LABORATORIES: int = 4

const ROAD_COST := {
	BananaEnums.ResourceType.WOOD: 1,
	BananaEnums.ResourceType.BRICK: 1,
}

const WATCHTOWER_COST := {
	BananaEnums.ResourceType.WOOD: 1,
	BananaEnums.ResourceType.BRICK: 1,
	BananaEnums.ResourceType.BANANA: 1,
	BananaEnums.ResourceType.WHEAT: 1,
}

const LABORATORY_COST := {
	BananaEnums.ResourceType.ORE: 3,
	BananaEnums.ResourceType.WHEAT: 2,
}

const DEV_CARD_COST := {
	BananaEnums.ResourceType.ORE: 1,
	BananaEnums.ResourceType.BANANA: 1,
	BananaEnums.ResourceType.WHEAT: 1,
}


func can_build_road(player: PlayerData, free_road: bool = false, debug_free: bool = false) -> bool:
	if player.road_count >= MAX_ROADS:
		return false
	if free_road or debug_free:
		return true
	return _has_resources(player, ROAD_COST)


func can_build_watchtower(player: PlayerData, is_setup: bool = false, debug_free: bool = false) -> bool:
	if player.watchtower_count >= MAX_WATCHTOWERS:
		return false
	if is_setup or debug_free:
		return true
	return _has_resources(player, WATCHTOWER_COST)


func can_upgrade_laboratory(player: PlayerData, debug_free: bool = false) -> bool:
	if player.laboratory_count >= MAX_LABORATORIES or player.watchtower_count <= 0:
		return false
	if debug_free:
		return true
	return _has_resources(player, LABORATORY_COST)


func can_buy_dev_card(player: PlayerData, deck: DeckData, debug_free: bool = false) -> bool:
	if deck.is_empty():
		return false
	if debug_free:
		return true
	return _has_resources(player, DEV_CARD_COST)


func build_road(
	board: BoardModel,
	economy: EconomyData,
	score_manager: ScoreManager,
	all_players: Array[PlayerData],
	player: PlayerData,
	path_id: int,
	free_road: bool = false,
	debug_free: bool = false
) -> Dictionary:
	if player.road_count >= MAX_ROADS:
		return {"ok": false, "reason": "MAX_BUILDINGS_REACHED", "error": "Maximum %d Transport Pipes reached." % MAX_ROADS}

	var check := BuildValidator.validate_road(board, player, path_id)
	if not check["ok"]:
		return check

	if not free_road and not debug_free:
		var pay := _charge_player(player, economy, ROAD_COST)
		if not pay["ok"]:
			return pay

	board.get_path(path_id).place_road(player.player_name)
	player.road_count += 1
	var road_update := score_manager.recalculate_longest_road(board, all_players)
	return {"ok": true, "path_id": path_id, "road_update": road_update}


func build_road_setup(
	board: BoardModel,
	score_manager: ScoreManager,
	all_players: Array[PlayerData],
	player: PlayerData,
	path_id: int,
	pending_inter_id: int
) -> Dictionary:
	var check := BuildValidator.validate_road_setup(board, path_id, pending_inter_id)
	if not check["ok"]:
		return check

	board.get_path(path_id).place_road(player.player_name)
	player.road_count += 1
	var road_update := score_manager.recalculate_longest_road(board, all_players)
	return {"ok": true, "path_id": path_id, "road_update": road_update}


func build_watchtower(
	board: BoardModel,
	economy: EconomyData,
	score_manager: ScoreManager,
	all_players: Array[PlayerData],
	player: PlayerData,
	inter_id: int,
	is_setup: bool = false,
	debug_free: bool = false
) -> Dictionary:
	if player.watchtower_count >= MAX_WATCHTOWERS:
		return {"ok": false, "reason": "MAX_BUILDINGS_REACHED", "error": "Maximum %d Watchtowers reached." % MAX_WATCHTOWERS}

	var check := BuildValidator.validate_watchtower(board, player, inter_id, is_setup)
	if not check["ok"]:
		return check

	if not is_setup and not debug_free:
		var pay := _charge_player(player, economy, WATCHTOWER_COST)
		if not pay["ok"]:
			return pay

	board.get_intersection(inter_id).place_watchtower(player.player_name)
	player.watchtower_count += 1
	# New settlement may split an opponent's Longest Road
	var road_update := score_manager.recalculate_longest_road(board, all_players)
	return {"ok": true, "intersection_id": inter_id, "road_update": road_update}


func upgrade_to_laboratory(
	board: BoardModel,
	economy: EconomyData,
	player: PlayerData,
	inter_id: int,
	debug_free: bool = false
) -> Dictionary:
	if player.laboratory_count >= MAX_LABORATORIES:
		return {"ok": false, "reason": "MAX_BUILDINGS_REACHED", "error": "Maximum %d Laboratories reached." % MAX_LABORATORIES}

	var check := BuildValidator.validate_laboratory(board, player, inter_id)
	if not check["ok"]:
		return check

	if not debug_free:
		var pay := _charge_player(player, economy, LABORATORY_COST)
		if not pay["ok"]:
			return pay

	board.get_intersection(inter_id).upgrade_to_laboratory()
	player.watchtower_count -= 1 # Watchtower returns to supply
	player.laboratory_count += 1
	return {"ok": true, "intersection_id": inter_id}


func buy_dev_card(
	economy: EconomyData,
	deck: DeckData,
	player: PlayerData,
	debug_free: bool = false
) -> Dictionary:
	if deck.is_empty():
		return {"ok": false, "reason": "DECK_EMPTY", "error": "Experiment Card deck is empty."}

	if not debug_free:
		var pay := _charge_player(player, economy, DEV_CARD_COST)
		if not pay["ok"]:
			return pay

	var card := deck.draw()
	if card == null:
		return {"ok": false, "reason": "DECK_EMPTY", "error": "Failed to draw card from deck."}

	player.add_card_bought_this_turn(card)
	return {"ok": true, "card": card}


func _has_resources(player: PlayerData, cost: Dictionary) -> bool:
	for res in cost.keys():
		if player.get_resource_count(int(res)) < int(cost[res]):
			return false
	return true


func _charge_player(player: PlayerData, economy: EconomyData, cost: Dictionary) -> Dictionary:
	for res in cost.keys():
		var need: int = int(cost[res])
		var have: int = player.get_resource_count(int(res))
		if have < need:
			return {
				"ok": false,
				"reason": "INSUFFICIENT_RESOURCES",
				"error": "Need %d %s (have %d)." % [need, BananaEnums.resource_display_name(int(res)), have],
			}

	for res in cost.keys():
		var need: int = int(cost[res])
		player.remove_resource(int(res), need)
		economy.return_resource(int(res), need)

	return {"ok": true}

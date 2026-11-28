class_name TradeManager
extends RefCounted
## Manages Domestic Trade (Player <-> Player) and Maritime Trade (Player <-> Bank / Harbors).
## Enforces anti-gift (both sides > 0) and anti-same-resource rules.


func validate_trade_offer(offer_map: Dictionary, request_map: Dictionary) -> Dictionary:
	var total_offer: int = 0
	var total_request: int = 0
	for res in BananaEnums.ALL_RESOURCES:
		var o: int = maxi(int(offer_map.get(res, 0)), 0)
		var r: int = maxi(int(request_map.get(res, 0)), 0)
		total_offer += o
		total_request += r
		if o > 0 and r > 0:
			return {
				"ok": false,
				"error": "Cannot trade %s on both sides of the offer." % BananaEnums.resource_display_name(res),
			}
	if total_offer <= 0:
		return {"ok": false, "error": "Offer side cannot be empty (no free gifts)."}
	if total_request <= 0:
		return {"ok": false, "error": "Request side cannot be empty (no free gifts)."}
	return {"ok": true}


func can_accept_trade(player: PlayerData, request_map: Dictionary) -> bool:
	for res in request_map.keys():
		var need: int = int(request_map[res])
		if need > 0 and player.get_resource_count(int(res)) < need:
			return false
	return true


func get_eligible_trade_targets(offering: PlayerData, all_players: Array[PlayerData], request_map: Dictionary) -> Array[PlayerData]:
	var result: Array[PlayerData] = []
	for p in all_players:
		if p.player_name == offering.player_name:
			continue
		if can_accept_trade(p, request_map):
			result.append(p)
	return result


func execute_player_trade(offering: PlayerData, target: PlayerData, offer_map: Dictionary, request_map: Dictionary) -> Dictionary:
	if offering == null or target == null:
		return {"ok": false, "error": "Invalid trade participants."}
	if offering.player_name == target.player_name:
		return {"ok": false, "error": "Cannot trade with yourself."}

	var check := validate_trade_offer(offer_map, request_map)
	if not check["ok"]:
		return check

	if not can_accept_trade(offering, offer_map):
		return {"ok": false, "error": "%s does not have enough offered resources." % offering.player_name}
	if not can_accept_trade(target, request_map):
		return {"ok": false, "error": "%s does not have enough requested resources." % target.player_name}

	for res in offer_map.keys():
		var amt: int = int(offer_map[res])
		if amt > 0:
			offering.remove_resource(int(res), amt)
			target.add_resource(int(res), amt)

	for res in request_map.keys():
		var amt: int = int(request_map[res])
		if amt > 0:
			target.remove_resource(int(res), amt)
			offering.add_resource(int(res), amt)

	return {"ok": true}


func get_best_port_ratio(board: BoardModel, player: PlayerData, offer_res: int) -> int:
	var best: int = 4
	for inter in board.intersections:
		if inter.is_empty() or inter.owner_name != player.player_name:
			continue
		for harbor in board.get_harbors_at_intersection(inter.id):
			if harbor.trade_ratio == 2 and harbor.resource_type == offer_res:
				return 2
			elif harbor.trade_ratio == 3:
				best = mini(best, 3)
	return best


func has_general_port(board: BoardModel, player: PlayerData) -> bool:
	for inter in board.intersections:
		if inter.is_empty() or inter.owner_name != player.player_name:
			continue
		for harbor in board.get_harbors_at_intersection(inter.id):
			if harbor.is_general():
				return true
	return false


func has_specific_port(board: BoardModel, player: PlayerData, res: int) -> bool:
	for inter in board.intersections:
		if inter.is_empty() or inter.owner_name != player.player_name:
			continue
		for harbor in board.get_harbors_at_intersection(inter.id):
			if harbor.trade_ratio == 2 and harbor.resource_type == res:
				return true
	return false


func can_do_maritime_trade(board: BoardModel, economy: EconomyData, player: PlayerData, offer_res: int, receive_res: int, ratio_override: int = -1) -> bool:
	if offer_res == receive_res or offer_res < 0 or receive_res < 0:
		return false
	var best_ratio: int = get_best_port_ratio(board, player, offer_res)
	var ratio: int = best_ratio if ratio_override < 0 else maxi(ratio_override, best_ratio)
	return player.get_resource_count(offer_res) >= ratio and economy.has_resource(receive_res, 1)


func execute_maritime_trade(
	board: BoardModel,
	economy: EconomyData,
	player: PlayerData,
	offer_res: int,
	offer_amount: int,
	receive_res: int,
	receive_amount: int,
	ratio_override: int = -1
) -> Dictionary:
	if offer_res == receive_res:
		return {"ok": false, "error": "Cannot trade the same resource with the Bank."}
	if offer_amount <= 0 or receive_amount <= 0:
		return {"ok": false, "error": "Trade quantities must be positive."}

	var best_ratio: int = get_best_port_ratio(board, player, offer_res)
	var ratio: int = best_ratio
	if ratio_override in [2, 3, 4]:
		if ratio_override < best_ratio:
			return {"ok": false, "error": "Player does not own a %d:1 harbor for %s." % [ratio_override, BananaEnums.resource_display_name(offer_res)]}
		ratio = ratio_override

	if offer_amount != ratio * receive_amount:
		return {"ok": false, "error": "Ratio mismatch: %d:1 requires giving %d to receive %d." % [ratio, ratio * receive_amount, receive_amount]}

	if player.get_resource_count(offer_res) < offer_amount:
		return {"ok": false, "error": "Not enough %s (need %d)." % [BananaEnums.resource_display_name(offer_res), offer_amount]}

	if not economy.has_resource(receive_res, receive_amount):
		return {"ok": false, "error": "Bank does not have %d %s." % [receive_amount, BananaEnums.resource_display_name(receive_res)]}

	player.remove_resource(offer_res, offer_amount)
	economy.return_resource(offer_res, offer_amount)
	economy.take_resource(receive_res, receive_amount)
	player.add_resource(receive_res, receive_amount)
	return {"ok": true, "ratio": ratio}

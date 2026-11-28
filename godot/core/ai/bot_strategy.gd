class_name BotStrategy
extends RefCounted
## Base strategy interface for Bot players (both built-in and .gd mod plugins).


func get_strategy_name() -> String:
	return "Base Bot"


func take_turn(_session: GameSession, _player: PlayerData) -> void:
	pass


func decide_trade(player: PlayerData, offer_map: Dictionary, request_map: Dictionary) -> Dictionary:
	## Ported directly from Java BotPlayer.decideTrade() scarcity-utility heuristic.
	## Returns { "decision": BananaEnums.TradeDecision, "counter_offer": Dictionary, "counter_request": Dictionary }
	for res in BananaEnums.ALL_RESOURCES:
		var needed: int = int(request_map.get(res, 0))
		if needed > 0 and player.get_resource_count(res) < needed:
			return {"decision": BananaEnums.TradeDecision.REJECT, "counter_offer": {}, "counter_request": {}}

	var utility_gain: int = 0
	for res in BananaEnums.ALL_RESOURCES:
		var offered: int = int(offer_map.get(res, 0))
		var requested: int = int(request_map.get(res, 0))
		var val: int = maxi(1, 5 - player.get_resource_count(res))
		utility_gain += (offered * val) - (requested * val)

	if utility_gain >= 2:
		return {"decision": BananaEnums.TradeDecision.ACCEPT, "counter_offer": {}, "counter_request": {}}
	elif utility_gain < -1:
		return {"decision": BananaEnums.TradeDecision.REJECT, "counter_offer": {}, "counter_request": {}}

	# Counter-offer: swap perspectives (bot offers request_map, requests offer_map) and sweeten for bot
	var counter_offer: Dictionary = {}
	var counter_request: Dictionary = {}
	for res in BananaEnums.ALL_RESOURCES:
		var co: int = int(request_map.get(res, 0))
		var cr: int = int(offer_map.get(res, 0))
		if co > 0:
			counter_offer[res] = co
		if cr > 0:
			counter_request[res] = cr

	var best_to_receive: int = -1
	var max_val: int = -1
	for res in BananaEnums.ALL_RESOURCES:
		if int(counter_request.get(res, 0)) > 0:
			var val: int = maxi(1, 5 - player.get_resource_count(res))
			if val > max_val:
				max_val = val
				best_to_receive = res

	if best_to_receive >= 0:
		counter_request[best_to_receive] = int(counter_request[best_to_receive]) + 1
	else:
		var best_to_reduce: int = -1
		var min_val: int = 999
		for res in BananaEnums.ALL_RESOURCES:
			if int(counter_offer.get(res, 0)) > 1:
				var val: int = maxi(1, 5 - player.get_resource_count(res))
				if val < min_val:
					min_val = val
					best_to_reduce = res
		if best_to_reduce >= 0:
			counter_offer[best_to_reduce] = int(counter_offer[best_to_reduce]) - 1

	return {
		"decision": BananaEnums.TradeDecision.COUNTER,
		"counter_offer": counter_offer,
		"counter_request": counter_request,
	}


static func score_intersection(board: BoardModel, inter_id: int) -> float:
	var score: float = 0.0
	var seen_resources: Dictionary = {}
	for tile in board.get_tiles_of_intersection(inter_id):
		if tile.is_desert():
			continue
		score += float(BananaEnums.dice_probability_dots(tile.num_token))
		var res: int = tile.produce_resource()
		if res >= 0 and not seen_resources.has(res):
			seen_resources[res] = true
			score += 0.35 # Small tie-breaker favoring diverse resource access
	return score

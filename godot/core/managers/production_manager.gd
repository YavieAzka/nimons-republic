class_name ProductionManager
extends RefCounted
## Handles dice-roll resource production with finite bank rules and Round-2 initial setup resources.


func produce(board: BoardModel, economy: EconomyData, players_by_name: Dictionary, dice_total: int) -> Dictionary:
	if dice_total < 2 or dice_total > 12 or dice_total == 7:
		return {"distribution": {}, "shortages": [], "producing_tile_ids": []}

	var active_tiles := board.get_tiles_with_token(dice_total)
	var demands: Dictionary = {} # ResourceType -> { player_name: amount }
	var producing_tile_ids: Array[int] = []

	for tile in active_tiles:
		var res: int = tile.produce_resource()
		if res < 0:
			continue
		var tile_had_recipient: bool = false
		for inter in board.get_intersections_of_tile(tile.id):
			if inter.is_empty():
				continue
			var amount: int = inter.get_production_yield()
			if amount <= 0:
				continue
			tile_had_recipient = true
			if not demands.has(res):
				demands[res] = {}
			var rec_map: Dictionary = demands[res]
			rec_map[inter.owner_name] = int(rec_map.get(inter.owner_name, 0)) + amount
		if tile_had_recipient:
			producing_tile_ids.append(tile.id)

	var distribution: Dictionary = {} # player_name -> { ResourceType: amount }
	var shortages: Array[int] = []

	for res in demands.keys():
		var recipients: Dictionary = demands[res]
		var total_needed: int = 0
		for pname in recipients.keys():
			total_needed += int(recipients[pname])

		var available: int = economy.get_stock(int(res))
		if available < total_needed:
			if recipients.size() > 1:
				# Finite bank rule: >1 player competing for insufficient stock -> nobody gets it
				shortages.append(int(res))
				continue
			else:
				# Sole player gets whatever remains in bank
				if available > 0:
					var sole_name: String = String(recipients.keys()[0])
					var sole_player: PlayerData = players_by_name.get(sole_name, null)
					if sole_player != null:
						_give_resource(economy, sole_player, int(res), available, distribution)
				continue

		if available <= 0:
			continue

		for pname in recipients.keys():
			var p: PlayerData = players_by_name.get(pname, null)
			var amt: int = int(recipients[pname])
			if p != null and amt > 0:
				_give_resource(economy, p, int(res), amt, distribution)

	return {
		"distribution": distribution,
		"shortages": shortages,
		"producing_tile_ids": producing_tile_ids,
	}


func give_initial_resources(board: BoardModel, economy: EconomyData, player: PlayerData, inter_id: int) -> Dictionary:
	var distribution: Dictionary = {}
	for tile in board.get_tiles_of_intersection(inter_id):
		var res: int = tile.produce_resource()
		if res < 0:
			continue
		if economy.get_stock(res) > 0:
			_give_resource(economy, player, res, 1, distribution)
	return distribution


func _give_resource(economy: EconomyData, player: PlayerData, res: int, amount: int, distribution: Dictionary) -> void:
	if economy.take_resource(res, amount):
		player.add_resource(res, amount)
		if not distribution.has(player.player_name):
			distribution[player.player_name] = {}
		var pmap: Dictionary = distribution[player.player_name]
		pmap[res] = int(pmap.get(res, 0)) + amount

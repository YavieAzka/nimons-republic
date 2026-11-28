class_name RobberManager
extends RefCounted
## Manages Purple Nimon (Robber) mechanics: >7-card discard, tile relocation, and random resource theft.


func get_discard_requirements(players: Array[PlayerData]) -> Dictionary:
	var reqs: Dictionary = {} # player_name -> required_discard_count
	for p in players:
		var total: int = p.get_total_resources()
		if total > 7:
			reqs[p.player_name] = int(total / 2)
	return reqs


func validate_discard(player: PlayerData, discard_map: Dictionary, required_amount: int) -> Dictionary:
	if player == null:
		return {"ok": false, "error": "Player is null."}
	var total: int = 0
	for res in discard_map.keys():
		var amt: int = int(discard_map[res])
		if amt < 0:
			return {"ok": false, "error": "Discard amount cannot be negative."}
		if amt > player.get_resource_count(int(res)):
			return {"ok": false, "error": "Not enough %s to discard." % BananaEnums.resource_display_name(int(res))}
		total += amt
	if total != required_amount:
		return {"ok": false, "error": "Must discard exactly %d cards (selected %d)." % [required_amount, total]}
	return {"ok": true, "total": total}


func execute_discard(economy: EconomyData, player: PlayerData, discard_map: Dictionary, required_amount: int) -> Dictionary:
	var check := validate_discard(player, discard_map, required_amount)
	if not check["ok"]:
		return check
	for res in discard_map.keys():
		var amt: int = int(discard_map[res])
		if amt > 0:
			player.remove_resource(int(res), amt)
			economy.return_resource(int(res), amt)
	return {"ok": true, "total_discarded": required_amount}


func move_robber(board: BoardModel, target_hex_id: int) -> Dictionary:
	var target := board.get_tile(target_hex_id)
	if target == null:
		return {"ok": false, "error": "Target tile %d does not exist." % target_hex_id}
	if target_hex_id == board.robber_tile_id:
		return {"ok": false, "error": "Purple Nimon must move to a different tile."}
	board.set_robber_tile(target_hex_id)
	return {"ok": true, "target_hex_id": target_hex_id}


func get_steal_candidates(board: BoardModel, players_by_name: Dictionary, target_hex_id: int, thief_name: String) -> Array[PlayerData]:
	var candidates: Array[PlayerData] = []
	var seen: Dictionary = {}
	for inter in board.get_intersections_of_tile(target_hex_id):
		if inter.is_empty():
			continue
		var owner_name: String = inter.owner_name
		if owner_name == thief_name or seen.has(owner_name):
			continue
		var victim: PlayerData = players_by_name.get(owner_name, null)
		if victim != null and victim.get_total_resources() > 0:
			seen[owner_name] = true
			candidates.append(victim)
	return candidates


func steal_random(thief: PlayerData, victim: PlayerData, rng: RandomNumberGenerator = null) -> Dictionary:
	if thief == null or victim == null:
		return {"ok": false, "error": "Thief or victim is null."}
	if thief.player_name == victim.player_name:
		return {"ok": false, "error": "Cannot steal from yourself."}

	var pool: Array[int] = []
	for res in BananaEnums.ALL_RESOURCES:
		for _i in range(victim.get_resource_count(res)):
			pool.append(res)
	if pool.is_empty():
		return {"ok": false, "error": "%s has no resources to steal." % victim.player_name}

	var idx: int = rng.randi_range(0, pool.size() - 1) if rng != null else randi_range(0, pool.size() - 1)
	var chosen: int = pool[idx]
	victim.remove_resource(chosen, 1)
	thief.add_resource(chosen, 1)
	return {"ok": true, "stolen_resource": chosen}

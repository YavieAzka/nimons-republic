class_name BuildValidator
extends RefCounted
## Stateless validation of Banana Republic / Catan building rules (no side effects).


static func validate_road(board: BoardModel, player: PlayerData, path_id: int) -> Dictionary:
	var path := board.get_path(path_id)
	if path == null:
		return {"ok": false, "reason": "INVALID_PATH", "error": "Path %d does not exist." % path_id}
	if not path.is_empty():
		return {"ok": false, "reason": "PATH_OCCUPIED", "error": "Path %d is already occupied." % path_id}
	if not is_path_connected_to_player(board, player.player_name, path_id):
		return {"ok": false, "reason": "NOT_CONNECTED", "error": "Transport Pipe must connect to your existing building or pipe network."}
	return {"ok": true, "reason": "", "error": ""}


static func validate_road_setup(board: BoardModel, path_id: int, pending_inter_id: int) -> Dictionary:
	var path := board.get_path(path_id)
	if path == null:
		return {"ok": false, "reason": "INVALID_PATH", "error": "Path %d does not exist." % path_id}
	if not path.is_empty():
		return {"ok": false, "reason": "PATH_OCCUPIED", "error": "Path %d is already occupied." % path_id}
	if pending_inter_id < 0:
		return {"ok": false, "reason": "NOT_CONNECTED", "error": "No pending setup Watchtower to connect to."}
	if path.intersection_a != pending_inter_id and path.intersection_b != pending_inter_id:
		return {"ok": false, "reason": "NOT_CONNECTED", "error": "Setup Transport Pipe must touch your newly placed Watchtower."}
	return {"ok": true, "reason": "", "error": ""}


static func validate_watchtower(board: BoardModel, player: PlayerData, inter_id: int, is_setup: bool) -> Dictionary:
	var inter := board.get_intersection(inter_id)
	if inter == null:
		return {"ok": false, "reason": "INVALID_INTERSECTION", "error": "Intersection %d does not exist." % inter_id}
	if not inter.is_empty():
		return {"ok": false, "reason": "INTERSECTION_OCCUPIED", "error": "Intersection %d is already occupied." % inter_id}

	# Distance Rule: all directly adjacent intersections must be empty
	for neighbor in board.get_adjacent_intersections(inter_id):
		if not neighbor.is_empty():
			return {"ok": false, "reason": "DISTANCE_RULE_VIOLATED", "error": "Too close to another building (Distance Rule)."}

	# Normal play requires connection to at least 1 road owned by player
	if not is_setup and not is_intersection_connected_to_player_road(board, player.player_name, inter_id):
		return {"ok": false, "reason": "NOT_CONNECTED", "error": "Watchtower must connect to at least 1 of your Transport Pipes."}

	return {"ok": true, "reason": "", "error": ""}


static func validate_laboratory(board: BoardModel, player: PlayerData, inter_id: int) -> Dictionary:
	var inter := board.get_intersection(inter_id)
	if inter == null or inter.is_empty():
		return {"ok": false, "reason": "NOT_A_SETTLEMENT", "error": "No Watchtower found at intersection %d." % inter_id}
	if not inter.is_watchtower():
		return {"ok": false, "reason": "UPGRADE_REQUIRED", "error": "Only a Watchtower can be upgraded into a Laboratory."}
	if inter.owner_name != player.player_name:
		return {"ok": false, "reason": "WRONG_OWNER", "error": "Building at intersection %d belongs to another player." % inter_id}
	return {"ok": true, "reason": "", "error": ""}


static func is_path_connected_to_player(board: BoardModel, player_name: String, path_id: int) -> bool:
	for ep in board.get_intersections_of_path(path_id):
		if not ep.is_empty() and ep.owner_name == player_name:
			return true
		# Can continue through an intersection ONLY if empty or owned by self (enemy building blocks!)
		if ep.is_empty() or ep.owner_name == player_name:
			for adj_path in board.get_paths_from_intersection(ep.id):
				if adj_path.id == path_id:
					continue
				if not adj_path.is_empty() and adj_path.owner_name == player_name:
					return true
	return false


static func is_intersection_connected_to_player_road(board: BoardModel, player_name: String, inter_id: int) -> bool:
	for p in board.get_paths_from_intersection(inter_id):
		if not p.is_empty() and p.owner_name == player_name:
			return true
	return false


static func get_valid_watchtower_ids(board: BoardModel, player: PlayerData, is_setup: bool) -> Array[int]:
	var ids: Array[int] = []
	for inter in board.intersections:
		if validate_watchtower(board, player, inter.id, is_setup)["ok"]:
			ids.append(inter.id)
	return ids


static func get_valid_road_ids(board: BoardModel, player: PlayerData, is_setup: bool, pending_inter_id: int = -1) -> Array[int]:
	var ids: Array[int] = []
	for path in board.paths:
		var check := validate_road_setup(board, path.id, pending_inter_id) if is_setup else validate_road(board, player, path.id)
		if check["ok"]:
			ids.append(path.id)
	return ids


static func get_valid_laboratory_ids(board: BoardModel, player: PlayerData) -> Array[int]:
	var ids: Array[int] = []
	for inter in board.intersections:
		if validate_laboratory(board, player, inter.id)["ok"]:
			ids.append(inter.id)
	return ids

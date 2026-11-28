class_name LongestRoadCalculator
extends RefCounted
## Recursive DFS calculator for a player's longest continuous road (max 15 roads/player).
## An opponent's Watchtower/Laboratory on an intermediate intersection breaks road continuity.


static func calculate(board: BoardModel, player_name: String) -> int:
	var max_len: int = 0
	for start in board.intersections:
		if _has_player_road_adjacent(board, player_name, start.id):
			var visited: Dictionary = {}
			var length: int = _dfs(board, player_name, start.id, visited)
			if length > max_len:
				max_len = length
	return max_len


static func _dfs(board: BoardModel, player_name: String, current_inter_id: int, visited_paths: Dictionary) -> int:
	var best: int = 0
	for path in board.get_paths_from_intersection(current_inter_id):
		if path.is_empty() or path.owner_name != player_name:
			continue
		if visited_paths.has(path.id):
			continue

		var next_id: int = path.get_other_intersection(current_inter_id)
		var next_inter := board.get_intersection(next_id)
		if next_inter == null:
			continue

		visited_paths[path.id] = true
		var length: int = 1
		# Opponent building on next_inter counts this edge, then terminates continuation
		if next_inter.is_empty() or next_inter.owner_name == player_name:
			length = 1 + _dfs(board, player_name, next_id, visited_paths)
		visited_paths.erase(path.id)

		if length > best:
			best = length
	return best


static func _has_player_road_adjacent(board: BoardModel, player_name: String, inter_id: int) -> bool:
	for p in board.get_paths_from_intersection(inter_id):
		if not p.is_empty() and p.owner_name == player_name:
			return true
	return false

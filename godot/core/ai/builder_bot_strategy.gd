class_name BuilderBotStrategy
extends BotStrategy
## Prioritizes Laboratory upgrades, then highest-yield Watchtowers, then Transport Pipes.


func get_strategy_name() -> String:
	return "Builder Bot"


func take_turn(session: GameSession, player: PlayerData) -> void:
	var board := session.board

	# 1. Upgrade Watchtower -> Laboratory
	if session.build_manager.can_upgrade_laboratory(player, session.debug_free_build):
		var valid_labs := BuildValidator.get_valid_laboratory_ids(board, player)
		if not valid_labs.is_empty():
			valid_labs.sort_custom(func(a: int, b: int) -> bool:
				return score_intersection(board, a) > score_intersection(board, b)
			)
			session.upgrade_to_laboratory(player, valid_labs[0])
			if session.is_game_over():
				return

	# 2. Build Watchtower at highest-production valid intersection
	if session.build_manager.can_build_watchtower(player, false, session.debug_free_build):
		var valid_wt := BuildValidator.get_valid_watchtower_ids(board, player, false)
		if not valid_wt.is_empty():
			valid_wt.sort_custom(func(a: int, b: int) -> bool:
				return score_intersection(board, a) > score_intersection(board, b)
			)
			session.build_watchtower(player, valid_wt[0])
			if session.is_game_over():
				return

	# 3. Expand Transport Pipe toward promising intersections
	if session.build_manager.can_build_road(player, session.free_roads_remaining > 0, session.debug_free_build):
		var valid_roads := BuildValidator.get_valid_road_ids(board, player, false)
		if not valid_roads.is_empty():
			valid_roads.sort_custom(func(a: int, b: int) -> bool:
				return _score_path(board, a) > _score_path(board, b)
			)
			session.build_road(player, valid_roads[0])


func _score_path(board: BoardModel, path_id: int) -> float:
	var best: float = 0.0
	for ep in board.get_intersections_of_path(path_id):
		if ep.is_empty():
			best = maxf(best, score_intersection(board, ep.id))
	return best

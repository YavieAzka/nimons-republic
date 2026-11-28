class_name GreedyBotStrategy
extends BotStrategy
## Active greedy AI: uses maritime trade to unlock builds, performs multi-step builds,
## upgrades labs, expands roads toward best spots, and buys Experiment Cards.


func get_strategy_name() -> String:
	return "Greedy Bot"


func take_turn(session: GameSession, player: PlayerData) -> void:
	var board := session.board

	# Up to 4 greedy decision cycles per turn
	for _step in range(4):
		if session.is_game_over() or session.current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
			return

		# Priority 1: Upgrade to Laboratory
		if session.build_manager.can_upgrade_laboratory(player, session.debug_free_build):
			var labs := BuildValidator.get_valid_laboratory_ids(board, player)
			if not labs.is_empty():
				labs.sort_custom(func(a: int, b: int) -> bool:
					return score_intersection(board, a) > score_intersection(board, b)
				)
				if session.upgrade_to_laboratory(player, labs[0])["ok"]:
					continue

		# Priority 2: Build Watchtower
		if session.build_manager.can_build_watchtower(player, false, session.debug_free_build):
			var wts := BuildValidator.get_valid_watchtower_ids(board, player, false)
			if not wts.is_empty():
				wts.sort_custom(func(a: int, b: int) -> bool:
					return score_intersection(board, a) > score_intersection(board, b)
				)
				if session.build_watchtower(player, wts[0])["ok"]:
					continue

		# Priority 3: Build Road toward best open settlement site
		if session.build_manager.can_build_road(player, session.free_roads_remaining > 0, session.debug_free_build):
			var roads := BuildValidator.get_valid_road_ids(board, player, false)
			if not roads.is_empty():
				var wt_sites := BuildValidator.get_valid_watchtower_ids(board, player, false)
				# Build road if we lack valid watchtower sites or chasing Longest Road
				if wt_sites.is_empty() or player.road_count < 7:
					roads.sort_custom(func(a: int, b: int) -> bool:
						return _score_path_expansion(board, a) > _score_path_expansion(board, b)
					)
					if session.build_road(player, roads[0])["ok"]:
						continue

		# Priority 4: Buy Experiment Card
		if session.build_manager.can_buy_dev_card(player, session.deck, session.debug_free_build):
			if session.buy_dev_card(player)["ok"]:
				continue

		# Priority 5: Maritime trade surplus resources for needed resource
		if _try_maritime_trade(session, player):
			continue

		break


func _try_maritime_trade(session: GameSession, player: PlayerData) -> bool:
	var target_cost: Dictionary = BuildManager.WATCHTOWER_COST
	if player.watchtower_count > 0 and player.laboratory_count < BuildManager.MAX_LABORATORIES:
		if player.get_resource_count(BananaEnums.ResourceType.ORE) >= 2:
			target_cost = BuildManager.LABORATORY_COST

	var missing_res: int = -1
	for res in target_cost.keys():
		if player.get_resource_count(int(res)) < int(target_cost[res]):
			missing_res = int(res)
			break
	if missing_res < 0 or not session.economy.has_resource(missing_res, 1):
		return false

	for offer_res in BananaEnums.ALL_RESOURCES:
		if offer_res == missing_res:
			continue
		var ratio: int = session.trade_manager.get_best_port_ratio(session.board, player, offer_res)
		var keep: int = int(target_cost.get(offer_res, 0))
		if player.get_resource_count(offer_res) >= ratio + keep:
			var res := session.maritime_trade(player, offer_res, ratio, missing_res, 1)
			if res["ok"]:
				return true
	return false


func _score_path_expansion(board: BoardModel, path_id: int) -> float:
	var best: float = 0.0
	for ep in board.get_intersections_of_path(path_id):
		if ep.is_empty():
			var can_settle: bool = true
			for nb in board.get_adjacent_intersections(ep.id):
				if not nb.is_empty():
					can_settle = false
					break
			var bonus: float = 4.0 if can_settle else 0.0
			best = maxf(best, score_intersection(board, ep.id) + bonus)
	return best

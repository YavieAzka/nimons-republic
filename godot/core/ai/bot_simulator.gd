class_name BotSimulator
extends RefCounted
## Pure static Bot execution logic (zero SceneTree / Autoload dependencies).
## Used by both real-time BotController and headless automated tests.


static func find_pending_bot_discard(session: GameSession) -> PlayerData:
	for pname in session.pending_discards.keys():
		var p := session.get_player_by_name(String(pname))
		if p != null and p.is_bot:
			return p
	return null


static func execute_single_bot_step(session: GameSession, bot: PlayerData, custom_bot_scripts: Dictionary = {}) -> void:
	if session.is_game_over() or session.get_current_player() != bot:
		return

	match session.current_phase:
		BananaEnums.TurnPhase.SETUP:
			_execute_bot_setup_step(session, bot)
		BananaEnums.TurnPhase.ROLL:
			session.roll_dice()
		BananaEnums.TurnPhase.ROBBER_DISCARD:
			var pending_bot := find_pending_bot_discard(session)
			if pending_bot != null:
				execute_bot_discard(session, pending_bot)
		BananaEnums.TurnPhase.ROBBER_MOVE:
			execute_bot_move_robber(session, bot)
		BananaEnums.TurnPhase.ROBBER_STEAL:
			execute_bot_steal(session, bot)
		BananaEnums.TurnPhase.TRADE_BUILD:
			if _try_bot_play_card(session, bot):
				if session.current_phase != BananaEnums.TurnPhase.TRADE_BUILD or session.is_game_over():
					return
			while session.free_roads_remaining > 0 and not session.is_game_over():
				var valid_roads := BuildValidator.get_valid_road_ids(session.board, bot, false)
				if valid_roads.is_empty():
					break
				var pick: int = valid_roads[session.dice_service.rng.randi_range(0, valid_roads.size() - 1)]
				if not session.build_road(bot, pick)["ok"]:
					break
			if session.is_game_over() or session.current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
				return
			var strategy := BotFactory.create(bot.bot_strategy_id, custom_bot_scripts)
			strategy.take_turn(session, bot)
			if session.is_game_over() or session.current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
				return
			session.end_turn(bot)


static func _execute_bot_setup_step(session: GameSession, bot: PlayerData) -> void:
	match session.setup_step:
		BananaEnums.SetupStep.DETERMINE_ORDER:
			session.roll_dice()
		BananaEnums.SetupStep.ROUND1_SETTLEMENT, BananaEnums.SetupStep.ROUND2_SETTLEMENT:
			var valid := BuildValidator.get_valid_watchtower_ids(session.board, bot, true)
			if valid.is_empty():
				return
			valid.sort_custom(func(a: int, b: int) -> bool:
				return BotStrategy.score_intersection(session.board, a) > BotStrategy.score_intersection(session.board, b)
			)
			session.build_watchtower(bot, valid[0])
		BananaEnums.SetupStep.ROUND1_ROAD, BananaEnums.SetupStep.ROUND2_ROAD:
			var valid := BuildValidator.get_valid_road_ids(session.board, bot, true, session.pending_setup_intersection_id)
			if valid.is_empty():
				return
			var pick: int = valid[session.dice_service.rng.randi_range(0, valid.size() - 1)]
			session.build_road(bot, pick)


static func execute_bot_discard(session: GameSession, bot: PlayerData) -> void:
	if not session.pending_discards.has(bot.player_name):
		return
	var required: int = int(session.pending_discards[bot.player_name])
	var pool: Array[int] = []
	for res in BananaEnums.ALL_RESOURCES:
		for _i in range(bot.get_resource_count(res)):
			pool.append(res)
	for i in range(pool.size() - 1, 0, -1):
		var j := session.dice_service.rng.randi_range(0, i)
		var tmp := pool[i]
		pool[i] = pool[j]
		pool[j] = tmp

	var discard_map: Dictionary = {}
	for i in range(mini(required, pool.size())):
		var r: int = pool[i]
		discard_map[r] = int(discard_map.get(r, 0)) + 1

	session.submit_discard(bot, discard_map)


static func execute_bot_move_robber(session: GameSession, bot: PlayerData) -> void:
	var best_tile_id: int = -1
	var best_score: float = -1.0

	for tile in session.board.tiles:
		if tile.id == session.board.robber_tile_id:
			continue
		var has_opponent: bool = false
		var has_self: bool = false
		for inter in session.board.get_intersections_of_tile(tile.id):
			if inter.is_empty():
				continue
			if inter.owner_name == bot.player_name:
				has_self = true
			else:
				has_opponent = true
		var score: float = float(BananaEnums.dice_probability_dots(tile.num_token))
		if has_opponent:
			score += 20.0
		if has_self:
			score -= 10.0
		if tile.is_desert():
			score -= 5.0
		if score > best_score:
			best_score = score
			best_tile_id = tile.id

	if best_tile_id >= 0:
		session.move_robber(bot, best_tile_id)


static func execute_bot_steal(session: GameSession, bot: PlayerData) -> void:
	if session.robber_steal_candidates.is_empty():
		return
	var best_victim: PlayerData = null
	var best_vp: int = -1
	for cname in session.robber_steal_candidates:
		var cand := session.get_player_by_name(cname)
		if cand != null and cand.get_public_vp() > best_vp:
			best_vp = cand.get_public_vp()
			best_victim = cand
	if best_victim != null:
		session.steal_from(bot, best_victim)


static func _try_bot_play_card(session: GameSession, bot: PlayerData) -> bool:
	var playable: Array[CardData] = []
	for card in bot.hand_cards:
		if session.card_manager.can_play_card(session.current_phase, bot, card)["ok"]:
			playable.append(card)
	if playable.is_empty():
		return false

	for card in playable:
		if card.card_type == BananaEnums.CardType.KNIGHT:
			return session.play_dev_card(bot, card)["ok"]

	for card in playable:
		if card.card_type == BananaEnums.CardType.MONOPOLY:
			var best_res := _pick_best_monopoly_resource(session, bot)
			if best_res >= 0:
				return session.play_dev_card(bot, card, {"resource_type": best_res})["ok"]

	for card in playable:
		if card.card_type == BananaEnums.CardType.ROAD_BUILDING:
			if bot.road_count < BuildManager.MAX_ROADS and not BuildValidator.get_valid_road_ids(session.board, bot, false).is_empty():
				return session.play_dev_card(bot, card)["ok"]

	return false


static func _pick_best_monopoly_resource(session: GameSession, bot: PlayerData) -> int:
	var best_res: int = -1
	var best_total: int = 0
	for res in BananaEnums.ALL_RESOURCES:
		var total: int = 0
		for other in session.players:
			if other.player_name == bot.player_name:
				continue
			total += other.get_resource_count(res)
		if total > best_total:
			best_total = total
			best_res = res
	return best_res

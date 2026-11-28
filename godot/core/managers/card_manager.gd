class_name CardManager
extends RefCounted
## Manages Experiment Card eligibility and execution (max 1 non-VP card/turn,
## cannot play a card bought on the same turn, VP cards are passive +1 Secret VP).

var card_played_this_turn: bool = false


func can_play_card(current_phase: int, player: PlayerData, card: CardData) -> Dictionary:
	if player == null or card == null:
		return {"ok": false, "reason": "Invalid player or card."}
	if current_phase != BananaEnums.TurnPhase.TRADE_BUILD:
		return {"ok": false, "reason": "Experiment Cards can only be played during Build/Trade phase."}
	if not player.has_card(card):
		return {"ok": false, "reason": "Card is not in player's hand."}
	if card.is_victory_point():
		return {"ok": false, "reason": "Secret VP cards are passive and already count toward your Victory Points."}
	if player.is_card_bought_this_turn(card):
		return {"ok": false, "reason": "Cannot play a card on the same turn it was purchased."}
	if card_played_this_turn:
		return {"ok": false, "reason": "Only 1 Experiment Card can be played per turn."}
	return {"ok": true, "reason": ""}


func play_card(session, player: PlayerData, card: CardData, params: Dictionary = {}) -> Dictionary:
	var check := can_play_card(session.current_phase, player, card)
	if not check["ok"]:
		return check

	# Monopoly requires a valid resource_type before consuming the card
	if card.card_type == BananaEnums.CardType.MONOPOLY:
		var chosen_res: int = int(params.get("resource_type", -1))
		if not BananaEnums.ALL_RESOURCES.has(chosen_res):
			return {"ok": false, "reason": "Monopoly requires choosing a valid resource type."}

	player.remove_card(card)
	card_played_this_turn = true
	session.deck.discard(card)

	var effect_result: Dictionary = {"ok": true, "card_type": card.card_type, "card_name": card.card_name}

	match card.card_type:
		BananaEnums.CardType.KNIGHT:
			player.knights_played += 1
			var army_update: Dictionary = session.score_manager.recalculate_largest_army(session.players)
			effect_result["army_update"] = army_update
			effect_result["requires_robber_move"] = true

		BananaEnums.CardType.ROAD_BUILDING:
			session.free_roads_remaining = 2
			effect_result["free_roads"] = 2

		BananaEnums.CardType.MONOPOLY:
			var chosen_res: int = int(params["resource_type"])
			var total_taken: int = 0
			for other in session.players:
				if other.player_name == player.player_name:
					continue
				var amt: int = other.get_resource_count(chosen_res)
				if amt > 0:
					other.remove_resource(chosen_res, amt)
					player.add_resource(chosen_res, amt)
					total_taken += amt
			effect_result["resource_type"] = chosen_res
			effect_result["total_taken"] = total_taken

		BananaEnums.CardType.CUSTOM:
			if not card.custom_script_path.is_empty() and ResourceLoader.exists(card.custom_script_path):
				var script_res := ResourceLoader.load(card.custom_script_path) as Script
				if script_res != null:
					var inst = script_res.new()
					if inst != null and inst.has_method("apply_custom_effect"):
						inst.apply_custom_effect(session, player)

	return effect_result


func on_turn_end(players: Array[PlayerData]) -> void:
	card_played_this_turn = false
	for p in players:
		p.clear_bought_this_turn()

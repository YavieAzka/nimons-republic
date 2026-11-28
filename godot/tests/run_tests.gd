extends SceneTree
## Headless Automated Core Test Suite for Banana Republic (Godot 4.7.2).
## Run: Godot_v4.7.2-stable_win64.exe --headless --path <godot_dir> --script res://tests/run_tests.gd

var _passed: int = 0
var _failed: int = 0
var _failures: Array[String] = []


func _init() -> void:
	print("=== BANANA REPUBLIC GODOT CORE TEST SUITE ===")
	_run_all()
	print("---------------------------------------------")
	print("PASSED: %d | FAILED: %d" % [_passed, _failed])
	for msg in _failures:
		printerr("  [FAIL] " + msg)
	quit(0 if _failed == 0 else 1)


func _assert(cond: bool, label: String) -> void:
	if cond:
		_passed += 1
	else:
		_failed += 1
		_failures.append(label)
		printerr("[FAIL] " + label)


func _assert_eq(actual, expected, label: String) -> void:
	if actual == expected:
		_passed += 1
	else:
		_failed += 1
		var detail := "%s (expected=%s, actual=%s)" % [label, str(expected), str(actual)]
		_failures.append(detail)
		printerr("[FAIL] " + detail)


func _run_all() -> void:
	_test_board_topology_and_math()
	_test_production_and_finite_bank()
	_test_build_rules_and_longest_road()
	_test_cards_secret_vp_and_lab_victory()
	_test_robber_discard_move_steal()
	_test_domestic_and_maritime_trade_and_bot_negotiation()
	_test_setup_snake_draft_and_timer_end_turn()
	_test_save_load_roundtrip_and_custom_map()
	_test_mod_loader_and_bot_simulation()


func _make_players(count: int = 3, all_bots: bool = false) -> Array[PlayerData]:
	var names := ["Alice", "Bob", "Charlie", "Diana"]
	var strats := ["greedy", "builder", "greedy", "passive"]
	var list: Array[PlayerData] = []
	for i in range(count):
		list.append(PlayerData.new(names[i], BananaEnums.ALL_PLAYER_COLORS[i], all_bots, strats[i]))
	return list


func _test_board_topology_and_math() -> void:
	var board := StandardMapGenerator.new().generate_board()
	_assert_eq(board.tiles.size(), 19, "Standard board has 19 hex tiles")
	_assert_eq(board.intersections.size(), 54, "Standard board has 54 intersections")
	_assert_eq(board.paths.size(), 72, "Standard board has 72 paths")
	_assert_eq(board.harbors.size(), 9, "Standard board has 9 harbors")
	_assert_eq(board.robber_tile_id, 0, "Robber starts at desert tile 0")
	_assert(board.get_robber_tile().is_desert(), "Tile 0 is desert")
	_assert(not board.is_tile_producing(board.get_tile(0)), "Desert tile does not produce")

	# Verify exact geometry: every path endpoint pair is ~1.0m apart
	var max_err: float = 0.0
	for p in board.paths:
		var a := HexMath.geo_to_world(board.get_intersection(p.intersection_a).geo_coord)
		var b := HexMath.geo_to_world(board.get_intersection(p.intersection_b).geo_coord)
		max_err = maxf(max_err, absf(a.distance_to(b) - HexMath.HEX_RADIUS))
	_assert(max_err < 0.001, "All 72 path edges have exact length HEX_RADIUS (err=%.5f)" % max_err)

	# Verify every tile has exactly 6 intersections and each intersection is 1.0m from tile center
	for t in board.tiles:
		var inters := board.get_intersections_of_tile(t.id)
		_assert_eq(inters.size(), 6, "Tile %d has 6 intersections" % t.id)
		var center := HexMath.cube_to_world(t.cube)
		for inter in inters:
			var pos := HexMath.geo_to_world(inter.geo_coord)
			_assert(absf(center.distance_to(pos) - HexMath.HEX_RADIUS) < 0.001, "Vertex distance == HEX_RADIUS")


func _test_production_and_finite_bank() -> void:
	var players := _make_players(3)
	var session := GameSession.create_new(players, null, 42)
	session.start_normal_play_direct()

	# Tile 1 is FIELD (WHEAT) with token 9
	var tile1 := session.board.get_tile(1)
	_assert_eq(tile1.num_token, 9, "Tile 1 token is 9")
	var t1_inters := session.board.get_intersections_of_tile(1)
	t1_inters[0].place_watchtower("Alice")
	players[0].watchtower_count = 1
	t1_inters[2].place_watchtower("Bob")
	t1_inters[2].upgrade_to_laboratory()
	players[1].laboratory_count = 1

	# Normal roll 9: Alice +1 WHEAT, Bob +2 WHEAT
	var prod := session.production_manager.produce(session.board, session.economy, session.players_by_name, 9)
	_assert_eq(players[0].get_resource_count(BananaEnums.ResourceType.WHEAT), 1, "Watchtower produces 1 WHEAT")
	_assert_eq(players[1].get_resource_count(BananaEnums.ResourceType.WHEAT), 2, "Laboratory produces 2 WHEAT")
	_assert_eq(session.economy.get_stock(BananaEnums.ResourceType.WHEAT), 16, "Bank WHEAT reduced from 19 to 16")
	_assert(prod["producing_tile_ids"].has(1), "Tile 1 reported as producing")

	# Robber on tile 1 blocks production
	session.board.set_robber_tile(1)
	session.production_manager.produce(session.board, session.economy, session.players_by_name, 9)
	_assert_eq(players[0].get_resource_count(BananaEnums.ResourceType.WHEAT), 1, "Robber blocks tile 1 production")
	session.board.set_robber_tile(0)

	# Finite bank shortage with 2 competing players -> nobody gets WHEAT
	session.economy.stock[BananaEnums.ResourceType.WHEAT] = 2 # need 3 (1+2)
	var prod_short := session.production_manager.produce(session.board, session.economy, session.players_by_name, 9)
	_assert_eq(players[0].get_resource_count(BananaEnums.ResourceType.WHEAT), 1, "Shortage with >1 player gives Alice 0")
	_assert_eq(players[1].get_resource_count(BananaEnums.ResourceType.WHEAT), 2, "Shortage with >1 player gives Bob 0")
	_assert(prod_short["shortages"].has(BananaEnums.ResourceType.WHEAT), "BANK_SHORTAGE recorded for WHEAT")

	# Finite bank shortage with sole player -> gets remaining 1
	t1_inters[0].clear()
	session.economy.stock[BananaEnums.ResourceType.WHEAT] = 1 # Bob needs 2, bank has 1
	session.production_manager.produce(session.board, session.economy, session.players_by_name, 9)
	_assert_eq(players[1].get_resource_count(BananaEnums.ResourceType.WHEAT), 3, "Sole recipient gets remaining 1 WHEAT")
	_assert_eq(session.economy.get_stock(BananaEnums.ResourceType.WHEAT), 0, "Bank WHEAT emptied to 0")


func _test_build_rules_and_longest_road() -> void:
	var players := _make_players(3)
	var session := GameSession.create_new(players, null, 7)
	session.start_normal_play_direct()
	session.roll_dice(2, 3) # Roll 5 -> enters TRADE_BUILD
	session.debug_free_build = true

	var alice := players[0]
	var bob := players[1]
	# Place Alice's starting watchtower at intersection 0
	var inter0 := session.board.get_intersection(0)
	inter0.place_watchtower("Alice")
	alice.watchtower_count = 1

	# Distance rule: adjacent intersection to 0 must fail
	var adj0 := session.board.get_adjacent_intersections(0)[0]
	var dist_fail := session.build_watchtower(alice, adj0.id)
	_assert(not dist_fail["ok"], "Distance rule blocks adjacent Watchtower")

	# Build a 5-segment chain of roads for Alice starting from intersection 0
	var cur_inter := 0
	var visited_inter := {0: true}
	var chain_inters: Array[int] = [0]
	for _step in range(5):
		var chosen_path: PathData = null
		var next_inter: int = -1
		for p in session.board.get_paths_from_intersection(cur_inter):
			if not p.is_empty():
				continue
			var other := p.get_other_intersection(cur_inter)
			if not visited_inter.has(other):
				chosen_path = p
				next_inter = other
				break
		_assert(chosen_path != null, "Found path for chain step")
		var rres := session.build_road(alice, chosen_path.id)
		_assert(rres["ok"], "Built road #%d in chain" % chosen_path.id)
		visited_inter[next_inter] = true
		chain_inters.append(next_inter)
		cur_inter = next_inter

	_assert_eq(alice.longest_road_length, 5, "Alice longest road length == 5")
	_assert(alice.has_longest_road, "Alice claims Longest Road at length 5")
	_assert_eq(session.score_manager.longest_road_holder_name, "Alice", "ScoreManager tracks Alice as Longest Road holder")
	_assert_eq(alice.get_public_vp(), 3, "Alice has 1 Watchtower + 2 Longest Road = 3 VP")

	# Enemy settlement placed on middle intersection (chain_inters[2]) splits Alice's 5-road into 2 + 3 -> returns to bank!
	var mid_id := chain_inters[2]
	session.board.get_intersection(mid_id).place_watchtower("Bob")
	bob.watchtower_count = 1
	var split_upd := session.score_manager.recalculate_longest_road(session.board, session.players)
	_assert(split_upd["changed"], "Longest Road changes when enemy splits road")
	_assert(not alice.has_longest_road, "Alice loses Longest Road after split (<5)")
	_assert_eq(session.score_manager.longest_road_holder_name, "", "Longest Road returns to bank")
	_assert_eq(alice.longest_road_length, 3, "Alice road split into max length 3")


func _test_cards_secret_vp_and_lab_victory() -> void:
	var players := _make_players(3)
	var session := GameSession.create_new(players, null, 99)
	_assert_eq(session.deck.size(), 25, "Standard deck has 25 cards")

	session.start_normal_play_direct()
	session.roll_dice(3, 3) # Roll 6 -> TRADE_BUILD
	var alice := players[0]

	# Give Alice 8 VP via 4 Laboratories
	alice.laboratory_count = 4
	_assert_eq(alice.get_total_vp(), 8, "Alice starts at 8 VP")

	# Give Alice a Knight bought THIS turn -> must NOT be playable yet
	var knight := CardData.new(BananaEnums.CardType.KNIGHT)
	alice.add_card_bought_this_turn(knight)
	var cannot_play := session.play_dev_card(alice, knight)
	_assert(not cannot_play["ok"], "Cannot play card bought on the same turn")

	# End turn & cycle back to Alice -> now Knight IS playable!
	session.end_turn(alice)
	session.roll_dice(2, 2); session.end_turn(players[1])
	session.roll_dice(2, 2); session.end_turn(players[2])
	session.roll_dice(2, 2) # Alice's turn again

	# Play 3 Knights across turns -> verify Largest Army (+2 VP) & Victory!
	alice.knights_played = 2
	var play_k := session.play_dev_card(alice, knight)
	_assert(play_k["ok"], "Knight playable on subsequent turn")
	_assert_eq(alice.knights_played, 3, "Knight count incremented to 3")
	_assert(alice.has_largest_army, "Alice claimed Largest Army at 3 Knights")
	_assert(session.is_game_over(), "Reaching 10 VP via Largest Army declares victory")
	_assert_eq(session.winner_name, "Alice", "Winner is Alice")

	# Regression test for Java Bug #1: Buying a VictoryPointCard immediately grants +1 Secret VP and triggers victory!
	var session2 := GameSession.create_new(_make_players(3), null, 11)
	session2.start_normal_play_direct()
	session2.roll_dice(2, 3)
	var p0 := session2.players[0]
	p0.laboratory_count = 4 # 8 VP
	p0.watchtower_count = 1 # 9 VP
	p0.add_resource(BananaEnums.ResourceType.ORE, 1)
	p0.add_resource(BananaEnums.ResourceType.WHEAT, 1)
	p0.add_resource(BananaEnums.ResourceType.BANANA, 1)
	session2.deck.draw_pile.push_front(CardData.new(BananaEnums.CardType.VICTORY_POINT))
	var buy_res := session2.buy_dev_card(p0)
	_assert(buy_res["ok"], "Bought Secret VP card")
	_assert_eq(p0.get_secret_vp(), 1, "Secret VP immediately counts as 1 (Java bug fixed!)")
	_assert_eq(p0.get_total_vp(), 10, "Total VP reaches 10 with Secret VP")
	_assert(session2.is_game_over() and session2.winner_name == "Alice", "Secret VP triggers immediate victory")

	# Regression test for Java Bug: Upgrading Watchtower -> Lab immediately checks victory!
	var session3 := GameSession.create_new(_make_players(3), null, 12)
	session3.start_normal_play_direct()
	session3.roll_dice(2, 3)
	var a3 := session3.players[0]
	session3.board.get_intersection(0).place_watchtower("Alice")
	a3.watchtower_count = 3 # 3 VP
	a3.laboratory_count = 3 # 6 VP -> total 9 VP
	a3.add_resource(BananaEnums.ResourceType.ORE, 3)
	a3.add_resource(BananaEnums.ResourceType.WHEAT, 2)
	var upg := session3.upgrade_to_laboratory(a3, 0)
	_assert(upg["ok"], "Upgrade to Laboratory succeeds")
	_assert_eq(a3.get_total_vp(), 10, "Lab upgrade brings total VP to 10")
	_assert(session3.is_game_over(), "Lab upgrade immediately declares victory (Java bug fixed!)")


func _test_robber_discard_move_steal() -> void:
	var players := _make_players(3)
	var session := GameSession.create_new(players, null, 21)
	session.start_normal_play_direct()

	var alice := players[0]
	var bob := players[1]
	bob.add_resource(BananaEnums.ResourceType.WOOD, 5)
	bob.add_resource(BananaEnums.ResourceType.BRICK, 4) # 9 cards -> must discard 4
	session.board.get_intersections_of_tile(1)[0].place_watchtower("Bob")

	# Roll 7 -> enters ROBBER_DISCARD
	session.roll_dice(3, 4)
	_assert_eq(session.current_phase, BananaEnums.TurnPhase.ROBBER_DISCARD, "Roll 7 with >7 cards enters ROBBER_DISCARD")
	_assert_eq(int(session.pending_discards.get("Bob", 0)), 4, "Bob must discard 4 cards (floor(9/2))")

	# Invalid discard count rejected
	var bad_disc := session.submit_discard(bob, {BananaEnums.ResourceType.WOOD: 2})
	_assert(not bad_disc["ok"], "Rejects wrong discard count")

	# Valid discard -> advances to ROBBER_MOVE
	var ok_disc := session.submit_discard(bob, {BananaEnums.ResourceType.WOOD: 2, BananaEnums.ResourceType.BRICK: 2})
	_assert(ok_disc["ok"], "Valid discard accepted")
	_assert_eq(bob.get_total_resources(), 5, "Bob hand reduced from 9 to 5")
	_assert_eq(session.current_phase, BananaEnums.TurnPhase.ROBBER_MOVE, "Advances to ROBBER_MOVE after discards complete")

	# Cannot stay on tile 0
	_assert(not session.move_robber(alice, 0)["ok"], "Robber cannot stay on same tile")

	# Move to tile 1 where Bob has a Watchtower -> ROBBER_STEAL
	var mv := session.move_robber(alice, 1)
	_assert(mv["ok"], "Robber moved to tile 1")
	_assert_eq(session.board.robber_tile_id, 1, "Single source of truth robber_tile_id updated to 1")
	_assert_eq(session.current_phase, BananaEnums.TurnPhase.ROBBER_STEAL, "Enters ROBBER_STEAL when opponent adjacent")

	var steal_res := session.steal_from(alice, bob)
	_assert(steal_res["ok"], "Alice steals 1 card from Bob")
	_assert_eq(alice.get_total_resources(), 1, "Alice gained 1 stolen card")
	_assert_eq(bob.get_total_resources(), 4, "Bob lost 1 stolen card")
	_assert_eq(session.current_phase, BananaEnums.TurnPhase.TRADE_BUILD, "Returns to TRADE_BUILD after steal")


func _test_domestic_and_maritime_trade_and_bot_negotiation() -> void:
	var players := _make_players(3)
	var session := GameSession.create_new(players, null, 33)
	session.start_normal_play_direct()
	session.roll_dice(2, 4)

	var alice := players[0]
	var bob := players[1]
	alice.add_resource(BananaEnums.ResourceType.WOOD, 4)
	bob.add_resource(BananaEnums.ResourceType.ORE, 2)

	# Anti-gift & anti-same-resource checks
	_assert(not session.trade_manager.validate_trade_offer({BananaEnums.ResourceType.WOOD: 1}, {})["ok"], "Rejects empty request (anti-gift)")
	_assert(not session.trade_manager.validate_trade_offer({BananaEnums.ResourceType.WOOD: 1}, {BananaEnums.ResourceType.WOOD: 1})["ok"], "Rejects same-resource swap")

	# Valid Domestic Trade
	var dom := session.accept_player_trade(alice, bob, {BananaEnums.ResourceType.WOOD: 2}, {BananaEnums.ResourceType.ORE: 1})
	_assert(dom["ok"], "Domestic trade succeeds")
	_assert_eq(alice.get_resource_count(BananaEnums.ResourceType.ORE), 1, "Alice received 1 ORE")
	_assert_eq(bob.get_resource_count(BananaEnums.ResourceType.WOOD), 2, "Bob received 2 WOOD")

	# Maritime 4:1 default -> then 2:1 WOOD harbor
	_assert_eq(session.trade_manager.get_best_port_ratio(session.board, alice, BananaEnums.ResourceType.WOOD), 4, "Default port ratio is 4:1")
	var wood_harbor: HarborData = null
	for h in session.board.harbors:
		if h.resource_type == BananaEnums.ResourceType.WOOD:
			wood_harbor = h
			break
	_assert(wood_harbor != null, "Board has a 2:1 WOOD harbor")
	session.board.get_intersection(wood_harbor.intersection_a).place_watchtower("Alice")
	_assert_eq(session.trade_manager.get_best_port_ratio(session.board, alice, BananaEnums.ResourceType.WOOD), 2, "Specific WOOD harbor gives 2:1 ratio")
	var mar := session.maritime_trade(alice, BananaEnums.ResourceType.WOOD, 2, BananaEnums.ResourceType.WHEAT, 1)
	_assert(mar["ok"], "2:1 Maritime trade succeeds")
	_assert_eq(alice.get_resource_count(BananaEnums.ResourceType.WHEAT), 1, "Alice received 1 WHEAT from Bank")

	# Bot trade decision heuristic
	var bot := PlayerData.new("BotA", BananaEnums.PlayerColor.BLUE, true, "greedy")
	bot.add_resource(BananaEnums.ResourceType.BRICK, 5) # abundant (val=1)
	var strat := BotStrategy.new()
	var accept_resp := strat.decide_trade(bot, {BananaEnums.ResourceType.ORE: 1}, {BananaEnums.ResourceType.BRICK: 1})
	_assert_eq(accept_resp["decision"], BananaEnums.TradeDecision.ACCEPT, "Bot accepts scarce ORE (val 5) for abundant BRICK (val 1)")
	var reject_resp := strat.decide_trade(bot, {BananaEnums.ResourceType.BRICK: 1}, {BananaEnums.ResourceType.ORE: 1})
	_assert_eq(reject_resp["decision"], BananaEnums.TradeDecision.REJECT, "Bot rejects when lacking requested ORE")


func _test_setup_snake_draft_and_timer_end_turn() -> void:
	var players := _make_players(3)
	var session := GameSession.create_new(players, null, 55)
	session.start_game()
	_assert_eq(session.setup_step, BananaEnums.SetupStep.DETERMINE_ORDER, "Starts in DETERMINE_ORDER")

	# Tie between Alice (10) & Bob (10), Charlie gets 4 -> Alice & Bob reroll -> Bob wins (11 vs 5)
	session.roll_dice(5, 5) # Alice 10
	session.roll_dice(4, 6) # Bob 10
	session.roll_dice(2, 2) # Charlie 4
	_assert_eq(session.setup_step, BananaEnums.SetupStep.DETERMINE_ORDER, "Tie keeps DETERMINE_ORDER")
	_assert_eq(session.setup_players_to_roll.size(), 2, "Only 2 tied players reroll")

	session.roll_dice(2, 3) # Alice 5
	session.roll_dice(5, 6) # Bob 11 -> wins!
	_assert_eq(session.setup_step, BananaEnums.SetupStep.ROUND1_SETTLEMENT, "Moves to ROUND1_SETTLEMENT after winner decided")
	_assert_eq(session.get_current_player().player_name, "Bob", "Bob goes first")
	_assert_eq(session.turn_order_names, ["Bob", "Charlie", "Alice"], "Clockwise order starts from Bob")

	# Complete all 6 setup placements (Round 1: Bob->Charlie->Alice, Round 2: Alice->Charlie->Bob)
	var expected_order := ["Bob", "Charlie", "Alice", "Alice", "Charlie", "Bob"]
	for step_i in range(6):
		var p := session.get_current_player()
		_assert_eq(p.player_name, expected_order[step_i], "Snake draft player at step %d" % step_i)
		var valid_inters := BuildValidator.get_valid_watchtower_ids(session.board, p, true)
		_assert(session.build_watchtower(p, valid_inters[0])["ok"], "Setup watchtower placed")
		var valid_roads := BuildValidator.get_valid_road_ids(session.board, p, true, session.pending_setup_intersection_id)
		_assert(session.build_road(p, valid_roads[0])["ok"], "Setup road placed")

	_assert_eq(session.current_phase, BananaEnums.TurnPhase.ROLL, "Transitions to normal ROLL phase after Round 2")
	_assert_eq(session.get_current_player().player_name, "Bob", "Bob starts first normal turn")
	_assert(players[0].get_total_resources() > 0 or players[1].get_total_resources() > 0, "Round 2 granted starting resources")

	# Regression test for Java Bug: Timer expiry MUST reset card_played_this_turn & bought_this_turn!
	session.roll_dice(3, 3) # Bob enters TRADE_BUILD
	session.card_manager.card_played_this_turn = true
	var temp_card := CardData.new(BananaEnums.CardType.MONOPOLY)
	session.get_current_player().add_card_bought_this_turn(temp_card)
	session.force_end_turn_on_timeout()
	_assert(not session.card_manager.card_played_this_turn, "Timer expiration resets card_played_this_turn")
	_assert(not session.get_player_by_name("Bob").is_card_bought_this_turn(temp_card), "Timer expiration clears bought_this_turn")
	_assert_eq(session.get_current_player().player_name, "Charlie", "Timer expiration advances to next player")


func _test_save_load_roundtrip_and_custom_map() -> void:
	# Load custom Donut Island map mod, modify state, save JSON, reload, and verify 100% fidelity!
	var map_mod := ModLoader.load_map_mod("res://mods/donut_island_map.gd")
	_assert(map_mod["ok"], "Loaded sample Donut Island custom map mod")
	var custom_board: BoardModel = map_mod["board"]
	_assert_eq(custom_board.tiles.size(), 18, "Donut Island has 18 tiles (hole in center)")

	var players := _make_players(3)
	var session := GameSession.create_new(players, custom_board, 77)
	session.start_normal_play_direct()
	session.roll_dice(4, 4)
	session.board.set_robber_tile(3)
	session.score_manager.longest_road_holder_name = "Alice"
	session.score_manager.largest_army_holder_name = "Bob"
	players[0].has_longest_road = true
	players[1].has_largest_army = true
	players[0].add_resource(BananaEnums.ResourceType.BANANA, 3)
	players[0].add_card_bought_this_turn(CardData.new(BananaEnums.CardType.VICTORY_POINT))
	session.timer_seconds_left = 42

	var tmp_path := "user://test_banana_save_roundtrip.json"
	var save_res := SaveLoadService.save_session(session, tmp_path)
	_assert(save_res["ok"], "SaveLoadService.save_session succeeded")

	var load_res := SaveLoadService.load_session(tmp_path)
	_assert(load_res["ok"], "SaveLoadService.load_session succeeded")
	var loaded: GameSession = load_res["session"]
	_assert_eq(loaded.board.tiles.size(), 18, "Custom map tile count preserved after Load (Java bug fixed!)")
	_assert_eq(loaded.board.robber_tile_id, 3, "Robber tile ID preserved after Load")
	_assert_eq(loaded.score_manager.longest_road_holder_name, "Alice", "Longest Road holder preserved after Load (Java bug fixed!)")
	_assert_eq(loaded.score_manager.largest_army_holder_name, "Bob", "Largest Army holder preserved after Load (Java bug fixed!)")
	_assert_eq(loaded.timer_seconds_left, 42, "Remaining timer preserved after Load")
	_assert_eq(loaded.get_player_by_name("Alice").get_secret_vp(), 1, "Secret VP card preserved after Load")
	_assert_eq(loaded.get_player_by_name("Alice").get_resource_count(BananaEnums.ResourceType.BANANA), 3, "Player resources preserved after Load")

	DirAccess.remove_absolute(ProjectSettings.globalize_path(tmp_path))


func _test_mod_loader_and_bot_simulation() -> void:
	var players := _make_players(3, true) # 3 automated Bots
	var session := GameSession.create_new(players, null, 2026)

	# Test Card Mod Loader
	var deck_before := session.deck.size()
	var card_mod := ModLoader.load_card_mod("res://mods/golden_banana_card.gd", session)
	_assert(card_mod["ok"], "Loaded sample Golden Harvest custom card mod")
	_assert_eq(session.deck.size(), deck_before + 1, "Custom mod card added into deck")

	# Simulate 120 automated bot steps (complete Setup + several normal turns without crashing!)
	session.start_game()
	for _i in range(120):
		if session.is_game_over():
			break
		if session.current_phase == BananaEnums.TurnPhase.ROBBER_DISCARD:
			for pname in session.pending_discards.keys():
				BotSimulator.execute_bot_discard(session, session.get_player_by_name(String(pname)))
		else:
			BotSimulator.execute_single_bot_step(session, session.get_current_player())

	_assert(not session.is_setup_phase(), "3 Bots completed entire Setup phase automatically")
	_assert(session.turn_number >= 5, "3 Bots simulated multiple normal turns cleanly (turn=%d)" % session.turn_number)

extends Node
## Global typed Signal Bus replacing Java's GameEventBus.
## Pure core logic emits through this bus (or callbacks wired by GameManager);
## 3D board, HUD, modals, and bots subscribe cleanly without tight coupling.

# Turn & Phase
signal turn_started(player_name: String, instruction: String)
signal turn_ended(player_name: String)
signal phase_changed(phase_name: String)
signal timer_tick(seconds_left: int)
signal timer_expired(player_name: String)

# Dice & Production
signal dice_rolled(player_name: String, die1: int, die2: int, total: int, is_setup: bool)
signal dice_seven_rolled(player_name: String)
signal production_resolved(distribution: Dictionary) # { player_name: { ResourceType: int } }
signal bank_shortage(resource_type: int)

# Building & Board
signal road_built(player_name: String, path_id: int)
signal watchtower_built(player_name: String, intersection_id: int)
signal laboratory_built(player_name: String, intersection_id: int)
signal robber_moved(player_name: String, target_hex_id: int, steal_candidates: Array)
signal resource_stolen(thief_name: String, victim_name: String, resource_type: int)
signal resources_discarded(player_name: String, total_discarded: int)

# Cards & Achievements
signal dev_card_bought(player_name: String, card_type: int, card_name: String)
signal dev_card_played(player_name: String, card_type: int, card_name: String)
signal knight_activated(player_name: String)
signal road_building_activated(player_name: String)
signal monopoly_played(player_name: String, resource_type: int, total_taken: int)
signal longest_road_changed(new_holder_name: String, road_length: int)
signal largest_army_changed(new_holder_name: String, knight_count: int)

# Trade
signal trade_completed(summary: String)
signal maritime_trade_done(player_name: String, give_type: int, give_amt: int, receive_type: int, receive_amt: int)

# System & UI
signal victory_declared(winner_name: String)
signal activity_logged(message: String, category: String)
signal state_refreshed()
signal game_saved(file_path: String)
signal game_loaded(file_path: String)
signal mod_loaded(mod_name: String, mod_type: String)

# 3D Studio Clay Lens & Visual Signals
signal ownership_lens_changed(enabled: bool, focus_player_name: String)

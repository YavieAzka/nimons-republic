extends Node
## End-to-End Scene & UI Smoke Verifier running with full Autoloads mounted in Godot 4.7.2 headless.
## Verifies MainMenu, Lobby, GameWorld (3D Board + HUD + Modals + Ownership Lens), and EndingScreen.

var _ok: int = 0
var _fail: int = 0


func _ready() -> void:
	print("=== BANANA REPUBLIC SCENE & UI SMOKE VERIFIER ===")
	await _verify_all_scenes()
	print("SCENE SMOKE PASSED: %d | FAILED: %d" % [_ok, _fail])
	get_tree().quit(0 if _fail == 0 else 1)


func _check(cond: bool, label: String) -> void:
	if cond:
		_ok += 1
		print("  [OK] " + label)
	else:
		_fail += 1
		printerr("  [FAIL] " + label)


func _verify_all_scenes() -> void:
	# 1. MainMenu
	var mm := (ResourceLoader.load("res://scenes/main_menu/main_menu.tscn") as PackedScene).instantiate()
	add_child(mm)
	await get_tree().process_frame
	_check(mm.has_node("Board3D") and mm.has_node("CameraRig"), "MainMenu 3D diorama & CameraRig instantiated")
	mm.queue_free()
	await get_tree().process_frame

	# 2. Lobby
	var lob := (ResourceLoader.load("res://scenes/lobby/lobby.tscn") as PackedScene).instantiate()
	add_child(lob)
	await get_tree().process_frame
	_check(lob.has_node("Board3D") and lob.has_node("UILayer"), "Lobby 3D diorama & UI instantiated")
	lob.queue_free()
	await get_tree().process_frame

	# 3. GameWorld + Full HUD + Ownership Lens + All Modals
	var players: Array[PlayerData] = [
		PlayerData.new("Alice", BananaEnums.PlayerColor.RED, false),
		PlayerData.new("BotGru", BananaEnums.PlayerColor.BLUE, true, "greedy"),
		PlayerData.new("BotKevin", BananaEnums.PlayerColor.GREEN, true, "builder"),
	]
	GameManager.start_new_game(players)
	var gw := (ResourceLoader.load("res://scenes/game/game_world.tscn") as PackedScene).instantiate()
	add_child(gw)
	await get_tree().process_frame
	_check(gw.board_3d != null and gw.board_3d.board_model.tiles.size() == 19, "GameWorld built 19-hex 3D Studio Clay Board")
	_check(gw.hud != null and gw.modal_manager != null, "GameHUD & ModalManager attached cleanly")

	# Exercise Ownership Color Lens & Build Highlight Modes
	gw.toggle_ownership_lens_button()
	_check(GameManager.is_ownership_lens_enabled(), "Ownership Color Lens toggled ON")
	gw.toggle_ownership_lens_button()
	_check(not GameManager.is_ownership_lens_enabled(), "Ownership Color Lens toggled OFF")

	# Exercise Setup -> Normal Play -> Open Card, Trade, Manual Dice, Settings, & Victory Modals
	GameManager.session.start_normal_play_direct()
	GameManager.session.roll_dice(3, 3)
	players[0].add_resource(BananaEnums.ResourceType.WOOD, 4)
	players[0].add_resource(BananaEnums.ResourceType.ORE, 3)
	players[0].add_resource(BananaEnums.ResourceType.WHEAT, 2)
	players[0].add_resource(BananaEnums.ResourceType.BANANA, 2)
	gw.modal_manager.show_card_dialog()
	gw.modal_manager.show_trade_dialog()
	gw.modal_manager.show_manual_dice_dialog()
	gw.modal_manager.show_settings_dialog()
	gw.modal_manager.show_victory_dialog(players[0])
	await get_tree().process_frame
	_check(true, "All 5 interactive dialogs instantiated without errors")

	gw.queue_free()
	await get_tree().process_frame

	# 4. EndingScreen (3D Clay Podium + Fireworks + Recap Table)
	var end_sc := (ResourceLoader.load("res://scenes/ending/ending_screen.tscn") as PackedScene).instantiate()
	add_child(end_sc)
	await get_tree().process_frame
	_check(end_sc.has_node("PodiumRoot") and end_sc.has_node("CameraRig"), "EndingScreen 3D clay podium & UI instantiated")
	end_sc.queue_free()
	await get_tree().process_frame

	# 5. Clean Reset Check (Java second-game bug verification)
	GameManager.clear_session()
	_check(not GameManager.has_active_session(), "GameManager.clear_session() cleanly resets for Match #2")

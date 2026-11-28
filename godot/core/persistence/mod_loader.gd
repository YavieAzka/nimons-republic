class_name ModLoader
extends RefCounted
## Godot-native replacement for Java's URLClassLoader .jar PluginLoader.
## Supports loading external .gd scripts and .pck resource packs for Custom Maps, Bot Strategies, and Experiment Cards.


static func load_pck(pck_path: String) -> Dictionary:
	if pck_path.is_empty() or not FileAccess.file_exists(pck_path):
		return {"ok": false, "error": "PCK file not found: %s" % pck_path}
	var ok := ProjectSettings.load_resource_pack(pck_path, true)
	if not ok:
		return {"ok": false, "error": "Failed to mount resource pack: %s" % pck_path}
	return {"ok": true, "path": pck_path}


static func load_map_mod(script_path: String) -> Dictionary:
	var loaded := _load_script(script_path)
	if not loaded["ok"]:
		return loaded
	var scr: Script = loaded["script"]
	var inst = scr.new()
	if inst == null or not inst.has_method("generate_board"):
		return {"ok": false, "error": "Map mod script must implement generate_board() -> BoardModel."}
	var board = inst.generate_board()
	if not (board is BoardModel):
		return {"ok": false, "error": "generate_board() must return a BoardModel instance."}
	var mod_name: String = inst.get_map_name() if inst.has_method("get_map_name") else script_path.get_file()
	return {"ok": true, "script": scr, "board": board, "name": mod_name}


static func load_bot_mod(script_path: String) -> Dictionary:
	var loaded := _load_script(script_path)
	if not loaded["ok"]:
		return loaded
	var scr: Script = loaded["script"]
	var inst = scr.new()
	if not (inst is BotStrategy):
		return {"ok": false, "error": "Bot mod script must extend BotStrategy."}
	var strat_name: String = inst.get_strategy_name()
	return {"ok": true, "script": scr, "strategy": inst, "name": strat_name, "id": script_path}


static func load_card_mod(script_path: String, session: GameSession = null) -> Dictionary:
	var loaded := _load_script(script_path)
	if not loaded["ok"]:
		return loaded
	var scr: Script = loaded["script"]
	var inst = scr.new()
	if inst == null or not inst.has_method("apply_custom_effect"):
		return {"ok": false, "error": "Card mod script must implement apply_custom_effect(session, player)."}
	var c_name: String = inst.get_card_name() if inst.has_method("get_card_name") else script_path.get_file().get_basename()
	var c_desc: String = inst.get_description() if inst.has_method("get_description") else "Custom experiment card."
	var card := CardData.new(BananaEnums.CardType.CUSTOM, c_name, c_desc, -1, script_path)
	if session != null:
		session.deck.add_plugin_card(card, session.dice_service.rng)
	return {"ok": true, "script": scr, "card": card, "name": c_name}


static func _load_script(script_path: String) -> Dictionary:
	if script_path.is_empty():
		return {"ok": false, "error": "Script path cannot be empty."}
	if not FileAccess.file_exists(script_path) and not ResourceLoader.exists(script_path):
		return {"ok": false, "error": "Script file not found: %s" % script_path}
	var res := ResourceLoader.load(script_path)
	if not (res is Script):
		return {"ok": false, "error": "File is not a valid GDScript: %s" % script_path}
	return {"ok": true, "script": res}

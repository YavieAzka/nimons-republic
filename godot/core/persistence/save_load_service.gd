class_name SaveLoadService
extends RefCounted
## Clean JSON persistence for GameSession without reflection.
## Saves complete board topology (including custom maps), setup progress, robber_tile_id,
## deck draw/discard piles, players, cards, bought_this_turn, timer, and achievement holders.

const DEFAULT_SAVE_PATH := "user://banana_republic_save.json"


static func save_session(session: GameSession, file_path: String = DEFAULT_SAVE_PATH) -> Dictionary:
	if session == null:
		return {"ok": false, "error": "No active game session to save."}
	var data := session.to_dict()
	var json_text := JSON.stringify(data, "\t")
	var file := FileAccess.open(file_path, FileAccess.WRITE)
	if file == null:
		return {"ok": false, "error": "Could not open file for writing: %s (err=%d)" % [file_path, FileAccess.get_open_error()]}
	file.store_string(json_text)
	file.close()
	return {"ok": true, "path": file_path}


static func load_session(file_path: String = DEFAULT_SAVE_PATH) -> Dictionary:
	if not FileAccess.file_exists(file_path):
		return {"ok": false, "error": "Save file does not exist: %s" % file_path, "session": null}
	var file := FileAccess.open(file_path, FileAccess.READ)
	if file == null:
		return {"ok": false, "error": "Could not read file: %s" % file_path, "session": null}
	var text := file.get_as_text()
	file.close()

	var json := JSON.new()
	var parse_err := json.parse(text)
	if parse_err != OK:
		return {
			"ok": false,
			"error": "JSON parse error at line %d: %s" % [json.get_error_line(), json.get_error_message()],
			"session": null,
		}
	if not (json.data is Dictionary):
		return {"ok": false, "error": "Invalid save file format (root must be JSON object).", "session": null}

	var loaded := GameSession.from_dict(json.data)
	return {"ok": true, "session": loaded, "path": file_path}

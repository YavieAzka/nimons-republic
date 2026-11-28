extends Node
## Manages screen transitions between Main Menu, Lobby, Game World, and Ending Screen
## with a smooth porcelain-clay fade curtain.

const SCENE_MAIN_MENU := "res://scenes/main_menu/main_menu.tscn"
const SCENE_LOBBY := "res://scenes/lobby/lobby.tscn"
const SCENE_GAME := "res://scenes/game/game_world.tscn"
const SCENE_ENDING := "res://scenes/ending/ending_screen.tscn"

var _fade_layer: CanvasLayer
var _fade_rect: ColorRect
var _is_transitioning: bool = false


func _ready() -> void:
	_fade_layer = CanvasLayer.new()
	_fade_layer.layer = 100
	add_child(_fade_layer)

	_fade_rect = ColorRect.new()
	_fade_rect.color = Color(0.949, 0.937, 0.918, 0.0) # Studio clay ivory curtain
	_fade_rect.set_anchors_preset(Control.PRESET_FULL_RECT)
	_fade_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_fade_layer.add_child(_fade_rect)


func go_to_main_menu() -> void:
	AudioManager.play_bgm()
	_transition_to(SCENE_MAIN_MENU)


func go_to_lobby() -> void:
	AudioManager.play_bgm()
	_transition_to(SCENE_LOBBY)


func go_to_game() -> void:
	AudioManager.play_bgm()
	_transition_to(SCENE_GAME)


func go_to_ending() -> void:
	AudioManager.play_bgm()
	_transition_to(SCENE_ENDING)


func _transition_to(scene_path: String) -> void:
	if _is_transitioning:
		return
	if not ResourceLoader.exists(scene_path):
		push_error("[SceneFlow] Scene not found: " + scene_path)
		return
	_is_transitioning = true
	_fade_rect.mouse_filter = Control.MOUSE_FILTER_STOP

	var tween_out := create_tween()
	tween_out.tween_property(_fade_rect, "color:a", 1.0, 0.22).set_trans(Tween.TRANS_SINE)
	await tween_out.finished

	var err := get_tree().change_scene_to_file(scene_path)
	if err != OK:
		push_error("[SceneFlow] Failed to switch to %s (err=%d)" % [scene_path, err])

	await get_tree().process_frame

	var tween_in := create_tween()
	tween_in.tween_property(_fade_rect, "color:a", 0.0, 0.26).set_trans(Tween.TRANS_SINE)
	await tween_in.finished

	_fade_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_is_transitioning = false

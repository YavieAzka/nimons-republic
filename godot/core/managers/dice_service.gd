class_name DiceService
extends RefCounted
## Two-dice roller supporting normal RNG and one-shot manual roll (testing / demo mode).

var rng: RandomNumberGenerator = RandomNumberGenerator.new()
var manual_die1: int = 0
var manual_die2: int = 0
var last_die1: int = 0
var last_die2: int = 0


func _init(seed_val: int = -1) -> void:
	if seed_val >= 0:
		rng.seed = seed_val
	else:
		rng.randomize()


func set_manual_roll(d1: int, d2: int) -> bool:
	if d1 < 1 or d1 > 6 or d2 < 1 or d2 > 6:
		return false
	manual_die1 = d1
	manual_die2 = d2
	return true


func clear_manual_roll() -> void:
	manual_die1 = 0
	manual_die2 = 0


func is_manual_mode() -> bool:
	return manual_die1 >= 1 and manual_die2 >= 1


func roll() -> Dictionary:
	last_die1 = manual_die1 if manual_die1 >= 1 else rng.randi_range(1, 6)
	last_die2 = manual_die2 if manual_die2 >= 1 else rng.randi_range(1, 6)
	clear_manual_roll()
	return {
		"die1": last_die1,
		"die2": last_die2,
		"total": last_die1 + last_die2,
	}


func get_last_total() -> int:
	return last_die1 + last_die2

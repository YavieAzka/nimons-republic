class_name ScoreManager
extends RefCounted
## Manages Victory Points (Buildings + Secret VP + Longest Road + Largest Army)
## and single-source-of-truth special achievement ownership.

const LONGEST_ROAD_MIN: int = 5
const LARGEST_ARMY_MIN: int = 3
const SPECIAL_CARD_VP: int = 2
const WINNING_VP: int = 10

var longest_road_holder_name: String = ""
var largest_army_holder_name: String = ""


func get_total_vp(player: PlayerData) -> int:
	return player.get_total_vp()


func has_won(player: PlayerData) -> bool:
	return player.get_total_vp() >= WINNING_VP


func check_victory(players: Array[PlayerData], active_player: PlayerData = null) -> PlayerData:
	# Active player has priority if reaching >= 10 VP on their turn
	if active_player != null and has_won(active_player):
		return active_player
	for p in players:
		if has_won(p):
			return p
	return null


func update_player_longest_road(board: BoardModel, player: PlayerData) -> int:
	player.longest_road_length = LongestRoadCalculator.calculate(board, player.player_name)
	return player.longest_road_length


func recalculate_longest_road(board: BoardModel, players: Array[PlayerData]) -> Dictionary:
	var old_holder: PlayerData = _find_by_name(players, longest_road_holder_name)
	var old_holder_len: int = old_holder.longest_road_length if old_holder != null else 0

	var global_max: int = 0
	for p in players:
		var length: int = LongestRoadCalculator.calculate(board, p.player_name)
		p.longest_road_length = length
		if length > global_max:
			global_max = length

	var new_holder: PlayerData = old_holder
	if global_max < LONGEST_ROAD_MIN:
		new_holder = null
	elif old_holder == null:
		var top := _players_with_road_len(players, global_max)
		if top.size() == 1:
			new_holder = top[0]
	else:
		var current_len: int = old_holder.longest_road_length
		if current_len < old_holder_len:
			# Current holder's road was broken by an opponent's building!
			var top := _players_with_road_len(players, global_max)
			if top.size() == 1:
				new_holder = top[0]
			elif not top.has(old_holder):
				new_holder = null
			# If tied AND old_holder is still among top, old_holder retains the card
		else:
			var strictly_longer: Array[PlayerData] = []
			for p in players:
				if p.longest_road_length > current_len:
					strictly_longer.append(p)
			if strictly_longer.size() == 1 and strictly_longer[0].longest_road_length == global_max:
				new_holder = strictly_longer[0]
			elif strictly_longer.size() > 1:
				var top_new := _players_with_road_len(strictly_longer, global_max)
				new_holder = top_new[0] if top_new.size() == 1 else null

	var new_name: String = new_holder.player_name if new_holder != null else ""
	var changed: bool = new_name != longest_road_holder_name

	if changed:
		for p in players:
			p.has_longest_road = (p.player_name == new_name)
		longest_road_holder_name = new_name

	return {
		"changed": changed,
		"new_holder": longest_road_holder_name,
		"length": new_holder.longest_road_length if new_holder != null else 0,
		"reason": "less than 5 roads" if global_max < LONGEST_ROAD_MIN else "tied between players",
	}


func recalculate_largest_army(players: Array[PlayerData]) -> Dictionary:
	var old_holder: PlayerData = _find_by_name(players, largest_army_holder_name)
	var threshold: int = (LARGEST_ARMY_MIN - 1) if old_holder == null else old_holder.knights_played
	var new_holder: PlayerData = old_holder
	var best_knights: int = threshold

	for p in players:
		if p.knights_played > best_knights:
			best_knights = p.knights_played
			new_holder = p

	var new_name: String = new_holder.player_name if new_holder != null else ""
	var changed: bool = new_name != largest_army_holder_name

	if changed:
		for p in players:
			p.has_largest_army = (p.player_name == new_name)
		largest_army_holder_name = new_name

	return {
		"changed": changed,
		"new_holder": largest_army_holder_name,
		"knights": new_holder.knights_played if new_holder != null else 0,
	}


func get_ranked_players(players: Array[PlayerData]) -> Array[PlayerData]:
	var ranked: Array[PlayerData] = players.duplicate()
	ranked.sort_custom(func(a: PlayerData, b: PlayerData) -> bool:
		var vp_a := a.get_total_vp()
		var vp_b := b.get_total_vp()
		if vp_a != vp_b:
			return vp_a > vp_b
		return a.get_building_vp() > b.get_building_vp()
	)
	return ranked


func _find_by_name(players: Array[PlayerData], target_name: String) -> PlayerData:
	if target_name.is_empty():
		return null
	for p in players:
		if p.player_name == target_name:
			return p
	return null


func _players_with_road_len(players: Array[PlayerData], target_len: int) -> Array[PlayerData]:
	var out: Array[PlayerData] = []
	for p in players:
		if p.longest_road_length == target_len:
			out.append(p)
	return out

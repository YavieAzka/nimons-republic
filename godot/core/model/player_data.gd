class_name PlayerData
extends RefCounted
## Unified Player data model (supports both Human and Bot players).
## Fixes Java bug: Secret VP is derived directly from VICTORY_POINT cards in hand (+ bonus_secret_vp).

var player_name: String
var color: int # BananaEnums.PlayerColor
var is_bot: bool = false
var bot_strategy_id: String = "passive" # "passive", "builder", "greedy", or custom script path

var road_count: int = 0
var watchtower_count: int = 0
var laboratory_count: int = 0
var longest_road_length: int = 0
var knights_played: int = 0
var has_longest_road: bool = false
var has_largest_army: bool = false
var bonus_secret_vp: int = 0 # Optional extra VP from custom mod cards

var resources: Dictionary = {} # BananaEnums.ResourceType -> int
var hand_cards: Array[CardData] = []
var bought_this_turn_uids: Array[int] = []


func _init(p_name: String = "Player", p_color: int = BananaEnums.PlayerColor.RED, p_is_bot: bool = false, p_strategy_id: String = "builder") -> void:
	player_name = p_name
	color = p_color
	is_bot = p_is_bot
	bot_strategy_id = p_strategy_id if p_is_bot else ""
	for res in BananaEnums.ALL_RESOURCES:
		resources[res] = 0


func get_resource_count(res: int) -> int:
	return int(resources.get(res, 0))


func add_resource(res: int, amount: int) -> void:
	if amount <= 0 or res < 0:
		return
	resources[res] = get_resource_count(res) + amount


func remove_resource(res: int, amount: int) -> bool:
	if amount <= 0 or res < 0:
		return false
	if get_resource_count(res) < amount:
		return false
	resources[res] = get_resource_count(res) - amount
	return true


func get_total_resources() -> int:
	var total: int = 0
	for res in BananaEnums.ALL_RESOURCES:
		total += get_resource_count(res)
	return total


func get_watchtower_vp() -> int:
	return watchtower_count


func get_laboratory_vp() -> int:
	return laboratory_count * 2


func get_building_vp() -> int:
	return get_watchtower_vp() + get_laboratory_vp()


func get_secret_vp() -> int:
	var vp_cards: int = 0
	for card in hand_cards:
		if card.is_victory_point():
			vp_cards += 1
	return vp_cards + bonus_secret_vp


func get_special_vp() -> int:
	return (2 if has_longest_road else 0) + (2 if has_largest_army else 0)


func get_public_vp() -> int:
	return get_building_vp() + get_special_vp()


func get_total_vp() -> int:
	return get_public_vp() + get_secret_vp()


func add_card_bought_this_turn(card: CardData) -> void:
	if card == null:
		return
	hand_cards.append(card)
	if not bought_this_turn_uids.has(card.uid):
		bought_this_turn_uids.append(card.uid)


func remove_card(card: CardData) -> bool:
	if card == null:
		return false
	bought_this_turn_uids.erase(card.uid)
	var idx := hand_cards.find(card)
	if idx == -1:
		for i in range(hand_cards.size()):
			if hand_cards[i].uid == card.uid:
				idx = i
				break
	if idx == -1:
		return false
	hand_cards.remove_at(idx)
	return true


func has_card(card: CardData) -> bool:
	if card == null:
		return false
	for c in hand_cards:
		if c.uid == card.uid:
			return true
	return false


func is_card_bought_this_turn(card: CardData) -> bool:
	if card == null:
		return false
	return bought_this_turn_uids.has(card.uid)


func clear_bought_this_turn() -> void:
	bought_this_turn_uids.clear()


func get_victory_point_cards() -> Array[CardData]:
	var result: Array[CardData] = []
	for c in hand_cards:
		if c.is_victory_point():
			result.append(c)
	return result


func to_dict() -> Dictionary:
	var res_dict := {}
	for res in BananaEnums.ALL_RESOURCES:
		res_dict[BananaEnums.resource_name(res)] = get_resource_count(res)

	var cards_arr: Array = []
	for c in hand_cards:
		cards_arr.append(c.to_dict())

	return {
		"name": player_name,
		"color": BananaEnums.color_name(color),
		"is_bot": is_bot,
		"bot_strategy_id": bot_strategy_id,
		"road_count": road_count,
		"watchtower_count": watchtower_count,
		"laboratory_count": laboratory_count,
		"longest_road_length": longest_road_length,
		"knights_played": knights_played,
		"has_longest_road": has_longest_road,
		"has_largest_army": has_largest_army,
		"bonus_secret_vp": bonus_secret_vp,
		"resources": res_dict,
		"hand_cards": cards_arr,
		"bought_this_turn_uids": bought_this_turn_uids.duplicate(),
	}


static func from_dict(d: Dictionary) -> PlayerData:
	var p := PlayerData.new(
		String(d.get("name", "Player")),
		BananaEnums.color_from_name(String(d.get("color", "RED"))),
		bool(d.get("is_bot", false)),
		String(d.get("bot_strategy_id", "builder"))
	)
	p.road_count = int(d.get("road_count", 0))
	p.watchtower_count = int(d.get("watchtower_count", 0))
	p.laboratory_count = int(d.get("laboratory_count", 0))
	p.longest_road_length = int(d.get("longest_road_length", 0))
	p.knights_played = int(d.get("knights_played", 0))
	p.has_longest_road = bool(d.get("has_longest_road", false))
	p.has_largest_army = bool(d.get("has_largest_army", false))
	p.bonus_secret_vp = int(d.get("bonus_secret_vp", 0))

	var res_dict: Dictionary = d.get("resources", {})
	for k in res_dict.keys():
		var res := BananaEnums.resource_from_name(String(k))
		if res >= 0:
			p.resources[res] = int(res_dict[k])

	for cd in d.get("hand_cards", []):
		p.hand_cards.append(CardData.from_dict(cd))

	for uid in d.get("bought_this_turn_uids", []):
		p.bought_this_turn_uids.append(int(uid))

	return p

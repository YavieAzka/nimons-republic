class_name DeckData
extends RefCounted
## Experiment Card deck (standard 25 cards: 14 Knight, 3 Road Building, 3 Monopoly, 5 Secret VP).

var draw_pile: Array[CardData] = []
var discard_pile: Array[CardData] = []


func init_standard(rng: RandomNumberGenerator = null) -> void:
	draw_pile.clear()
	discard_pile.clear()

	for _i in range(14):
		draw_pile.append(CardData.new(BananaEnums.CardType.KNIGHT))
	for _i in range(3):
		draw_pile.append(CardData.new(BananaEnums.CardType.ROAD_BUILDING))
	for _i in range(3):
		draw_pile.append(CardData.new(BananaEnums.CardType.MONOPOLY))
	for _i in range(5):
		draw_pile.append(CardData.new(BananaEnums.CardType.VICTORY_POINT))

	_shuffle(draw_pile, rng)


func draw() -> CardData:
	if draw_pile.is_empty():
		return null
	return draw_pile.pop_front()


func discard(card: CardData) -> void:
	if card != null:
		discard_pile.push_front(card)


func add_plugin_card(card: CardData, rng: RandomNumberGenerator = null) -> void:
	if card == null:
		return
	if draw_pile.is_empty():
		draw_pile.append(card)
		return
	var idx: int = rng.randi_range(0, draw_pile.size()) if rng != null else randi_range(0, draw_pile.size())
	draw_pile.insert(idx, card)


func is_empty() -> bool:
	return draw_pile.is_empty()


func size() -> int:
	return draw_pile.size()


func discard_size() -> int:
	return discard_pile.size()


func _shuffle(arr: Array[CardData], rng: RandomNumberGenerator) -> void:
	for i in range(arr.size() - 1, 0, -1):
		var j: int = rng.randi_range(0, i) if rng != null else randi_range(0, i)
		var tmp: CardData = arr[i]
		arr[i] = arr[j]
		arr[j] = tmp


func to_dict() -> Dictionary:
	var dp: Array = []
	for c in draw_pile:
		dp.append(c.to_dict())
	var disc: Array = []
	for c in discard_pile:
		disc.append(c.to_dict())
	return {
		"draw_pile": dp,
		"discard_pile": disc,
	}


static func from_dict(d: Dictionary) -> DeckData:
	var deck := DeckData.new()
	for cd in d.get("draw_pile", []):
		deck.draw_pile.append(CardData.from_dict(cd))
	for cd in d.get("discard_pile", []):
		deck.discard_pile.append(CardData.from_dict(cd))
	return deck

class_name EconomyData
extends RefCounted
## Finite bank resource pool (initial 19 cards of each of the 5 resource types).

const INITIAL_BANK_STOCK: int = 19

var stock: Dictionary = {} # BananaEnums.ResourceType -> int


func _init() -> void:
	reset()


func reset() -> void:
	stock.clear()
	for res in BananaEnums.ALL_RESOURCES:
		stock[res] = INITIAL_BANK_STOCK


func get_stock(res: int) -> int:
	return int(stock.get(res, 0))


func has_resource(res: int, amount: int) -> bool:
	return get_stock(res) >= amount


func take_resource(res: int, amount: int) -> bool:
	if amount <= 0 or not has_resource(res, amount):
		return false
	stock[res] = get_stock(res) - amount
	return true


func return_resource(res: int, amount: int) -> void:
	if amount <= 0:
		return
	stock[res] = get_stock(res) + amount


func get_snapshot() -> Dictionary:
	return stock.duplicate()


func to_dict() -> Dictionary:
	var out := {}
	for res in BananaEnums.ALL_RESOURCES:
		out[BananaEnums.resource_name(res)] = get_stock(res)
	return out


static func from_dict(d: Dictionary) -> EconomyData:
	var eco := EconomyData.new()
	for k in d.keys():
		var res := BananaEnums.resource_from_name(String(k))
		if res >= 0:
			eco.stock[res] = int(d[k])
	return eco

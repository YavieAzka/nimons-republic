class_name HarborData
extends RefCounted
## Pure data model for a coastal maritime trade harbor connecting two adjacent coastal intersections.

var resource_type: int = -1 # -1 = General 3:1 port, else BananaEnums.ResourceType (2:1)
var trade_ratio: int = 3
var intersection_a: int = -1
var intersection_b: int = -1
var anchor_tile_id: int = -1


func _init(p_res: int = -1, p_ratio: int = 3, p_a: int = -1, p_b: int = -1, p_anchor_tile: int = -1) -> void:
	resource_type = p_res
	trade_ratio = p_ratio
	intersection_a = p_a
	intersection_b = p_b
	anchor_tile_id = p_anchor_tile


func is_general() -> bool:
	return trade_ratio == 3 or resource_type == -1


func to_dict() -> Dictionary:
	return {
		"resource_type": BananaEnums.resource_name(resource_type) if resource_type >= 0 else "GENERAL",
		"trade_ratio": trade_ratio,
		"a": intersection_a,
		"b": intersection_b,
		"anchor_tile_id": anchor_tile_id,
	}


static func from_dict(d: Dictionary) -> HarborData:
	var res_str := String(d.get("resource_type", "GENERAL"))
	var res: int = -1 if res_str == "GENERAL" else BananaEnums.resource_from_name(res_str)
	return HarborData.new(
		res,
		int(d.get("trade_ratio", 3)),
		int(d.get("a", -1)),
		int(d.get("b", -1)),
		int(d.get("anchor_tile_id", -1))
	)

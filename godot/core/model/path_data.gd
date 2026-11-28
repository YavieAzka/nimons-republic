class_name PathData
extends RefCounted
## Pure data model for an edge between two Intersections where a Transport Pipe (Road) can be built.

var id: int
var intersection_a: int
var intersection_b: int
var owner_name: String = ""


func _init(p_id: int = 0, p_a: int = 0, p_b: int = 0) -> void:
	id = p_id
	intersection_a = p_a
	intersection_b = p_b


func is_empty() -> bool:
	return owner_name.is_empty()


func place_road(p_owner: String) -> void:
	owner_name = p_owner


func clear() -> void:
	owner_name = ""


func get_other_intersection(inter_id: int) -> int:
	if inter_id == intersection_a:
		return intersection_b
	if inter_id == intersection_b:
		return intersection_a
	return -1


func to_dict() -> Dictionary:
	return {
		"id": id,
		"a": intersection_a,
		"b": intersection_b,
		"owner_name": owner_name,
	}


static func from_dict(d: Dictionary) -> PathData:
	var p := PathData.new(int(d.get("id", 0)), int(d.get("a", 0)), int(d.get("b", 0)))
	p.owner_name = String(d.get("owner_name", ""))
	return p

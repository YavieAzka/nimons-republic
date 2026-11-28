class_name IntersectionData
extends RefCounted
## Pure data model for a vertex shared by 1-3 hexagonal tiles.

var id: int
var geo_coord: Vector3i
var owner_name: String = ""
var building_type: int = -1 # -1 = empty, BananaEnums.BuildingType otherwise


func _init(p_id: int = 0, p_geo_coord: Vector3i = Vector3i.ZERO) -> void:
	id = p_id
	geo_coord = p_geo_coord


func is_empty() -> bool:
	return building_type == -1 or owner_name.is_empty()


func is_watchtower() -> bool:
	return building_type == BananaEnums.BuildingType.WATCHTOWER


func is_laboratory() -> bool:
	return building_type == BananaEnums.BuildingType.LABORATORY


func place_watchtower(p_owner: String) -> void:
	owner_name = p_owner
	building_type = BananaEnums.BuildingType.WATCHTOWER


func upgrade_to_laboratory() -> void:
	building_type = BananaEnums.BuildingType.LABORATORY


func clear() -> void:
	owner_name = ""
	building_type = -1


func get_vp() -> int:
	if is_watchtower():
		return 1
	if is_laboratory():
		return 2
	return 0


func get_production_yield() -> int:
	return get_vp()


func to_dict() -> Dictionary:
	return {
		"id": id,
		"gx": geo_coord.x,
		"gy": geo_coord.y,
		"gz": geo_coord.z,
		"owner_name": owner_name,
		"building_type": building_type,
	}


static func from_dict(d: Dictionary) -> IntersectionData:
	var inter := IntersectionData.new(
		int(d.get("id", 0)),
		Vector3i(int(d.get("gx", 0)), int(d.get("gy", 0)), int(d.get("gz", 0)))
	)
	inter.owner_name = String(d.get("owner_name", ""))
	inter.building_type = int(d.get("building_type", -1))
	return inter

class_name HexTileData
extends RefCounted
## Pure data model for one hexagonal terrain tile.

var id: int
var cube: Vector3i
var terrain: int # BananaEnums.TerrainType
var num_token: int


func _init(p_id: int = 0, p_cube: Vector3i = Vector3i.ZERO, p_terrain: int = BananaEnums.TerrainType.DESERT, p_token: int = 0) -> void:
	id = p_id
	cube = p_cube
	terrain = p_terrain
	num_token = p_token


func produce_resource() -> int:
	return BananaEnums.terrain_to_resource(terrain)


func is_desert() -> bool:
	return terrain == BananaEnums.TerrainType.DESERT


func to_dict() -> Dictionary:
	return {
		"id": id,
		"q": cube.x,
		"r": cube.y,
		"s": cube.z,
		"terrain": BananaEnums.terrain_name(terrain),
		"num_token": num_token,
	}


static func from_dict(d: Dictionary) -> HexTileData:
	var c := Vector3i(int(d.get("q", 0)), int(d.get("r", 0)), int(d.get("s", 0)))
	var t := BananaEnums.terrain_from_name(String(d.get("terrain", "DESERT")))
	return HexTileData.new(int(d.get("id", 0)), c, t, int(d.get("num_token", 0)))

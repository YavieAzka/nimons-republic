class_name BoardModel
extends RefCounted
## Central board graph storing all tiles, intersections, paths, harbors,
## adjacency lookup tables, and the single source of truth for robber_tile_id.

var tiles: Array[HexTileData] = []
var intersections: Array[IntersectionData] = []
var paths: Array[PathData] = []
var harbors: Array[HarborData] = []

var tile_by_id: Dictionary = {}          # int -> HexTileData
var intersection_by_id: Dictionary = {}  # int -> IntersectionData
var path_by_id: Dictionary = {}          # int -> PathData
var coord_to_tile_id: Dictionary = {}    # "q,r,s" -> int

var tile_to_intersections: Dictionary = {}   # tile_id -> Array[int]
var intersection_to_tiles: Dictionary = {}   # inter_id -> Array[int]
var intersection_to_paths: Dictionary = {}   # inter_id -> Array[int]
var path_to_intersections: Dictionary = {}   # path_id -> Array[int] (size 2)
var intersection_neighbors: Dictionary = {}  # inter_id -> Array[int]

# Single source of truth for Purple Nimon position (fixes Java BoardContext=-1 desync!)
var robber_tile_id: int = 0


static func build_from_specs(tile_specs: Array, harbor_specs: Array) -> BoardModel:
	## tile_specs: Array of { "cube": Vector3i, "terrain": int, "token": int }
	## harbor_specs: Array of { "cube": Vector3i, "v_a": int, "v_b": int, "resource": int, "ratio": int }
	var board := BoardModel.new()
	var desert_id: int = -1

	# Step 1: Create HexTileData
	for idx in range(tile_specs.size()):
		var spec: Dictionary = tile_specs[idx]
		var cube: Vector3i = spec["cube"]
		var terrain: int = int(spec["terrain"])
		var token: int = int(spec["token"])
		var tile := HexTileData.new(idx, cube, terrain, token)
		board.tiles.append(tile)
		board.tile_by_id[idx] = tile
		board.coord_to_tile_id[HexMath.cube_key(cube)] = idx
		board.tile_to_intersections[idx] = []
		if terrain == BananaEnums.TerrainType.DESERT and desert_id == -1:
			desert_id = idx

	board.robber_tile_id = desert_id if desert_id != -1 else (0 if not board.tiles.is_empty() else -1)

	# Step 2: Derive unique geometric Intersections
	var geo_key_to_inter_id: Dictionary = {}
	var next_inter_id: int = 0

	for tile in board.tiles:
		for v_i in range(6):
			var geo: Vector3i = HexMath.geo_coord_for_vertex(tile.cube, v_i)
			var gkey: String = HexMath.geo_key(geo)
			var inter_id: int
			if not geo_key_to_inter_id.has(gkey):
				inter_id = next_inter_id
				next_inter_id += 1
				geo_key_to_inter_id[gkey] = inter_id
				var inter := IntersectionData.new(inter_id, geo)
				board.intersections.append(inter)
				board.intersection_by_id[inter_id] = inter
				board.intersection_to_tiles[inter_id] = []
				board.intersection_to_paths[inter_id] = []
				board.intersection_neighbors[inter_id] = []
			else:
				inter_id = int(geo_key_to_inter_id[gkey])

			if not board.tile_to_intersections[tile.id].has(inter_id):
				board.tile_to_intersections[tile.id].append(inter_id)
			if not board.intersection_to_tiles[inter_id].has(tile.id):
				board.intersection_to_tiles[inter_id].append(tile.id)

	# Step 3: Derive unique Paths along each tile's 6 perimeter edges
	var edge_key_to_path_id: Dictionary = {}
	var next_path_id: int = 0

	for tile in board.tiles:
		var ring: Array[int] = []
		for v_i in range(6):
			var geo: Vector3i = HexMath.geo_coord_for_vertex(tile.cube, v_i)
			var gkey: String = HexMath.geo_key(geo)
			if geo_key_to_inter_id.has(gkey):
				ring.append(int(geo_key_to_inter_id[gkey]))

		for i in range(ring.size()):
			var a: int = ring[i]
			var b: int = ring[(i + 1) % ring.size()]
			var ekey: String = HexMath.edge_key(a, b)
			if not edge_key_to_path_id.has(ekey):
				var pid: int = next_path_id
				next_path_id += 1
				edge_key_to_path_id[ekey] = pid
				var p := PathData.new(pid, a, b)
				board.paths.append(p)
				board.path_by_id[pid] = p
				board.path_to_intersections[pid] = [a, b]
				board.intersection_to_paths[a].append(pid)
				board.intersection_to_paths[b].append(pid)
				if not board.intersection_neighbors[a].has(b):
					board.intersection_neighbors[a].append(b)
				if not board.intersection_neighbors[b].has(a):
					board.intersection_neighbors[b].append(a)

	# Step 4: Build Harbors
	for hspec in harbor_specs:
		var cube: Vector3i = hspec["cube"]
		var v_a: int = int(hspec["v_a"])
		var v_b: int = int(hspec["v_b"])
		var res: int = int(hspec.get("resource", -1))
		var ratio: int = int(hspec.get("ratio", 3))
		var key_a: String = HexMath.geo_key(HexMath.geo_coord_for_vertex(cube, v_a))
		var key_b: String = HexMath.geo_key(HexMath.geo_coord_for_vertex(cube, v_b))
		if geo_key_to_inter_id.has(key_a) and geo_key_to_inter_id.has(key_b):
			var anchor_id: int = int(board.coord_to_tile_id.get(HexMath.cube_key(cube), -1))
			board.harbors.append(HarborData.new(
				res,
				ratio,
				int(geo_key_to_inter_id[key_a]),
				int(geo_key_to_inter_id[key_b]),
				anchor_id
			))

	return board


func is_tile_producing(tile: HexTileData) -> bool:
	if tile == null:
		return false
	return tile.id != robber_tile_id and not tile.is_desert()


func get_tiles_with_token(dice_roll: int) -> Array[HexTileData]:
	var result: Array[HexTileData] = []
	for tile in tiles:
		if tile.num_token == dice_roll and is_tile_producing(tile):
			result.append(tile)
	return result


func get_tile(tile_id: int) -> HexTileData:
	return tile_by_id.get(tile_id, null)


func get_intersection(inter_id: int) -> IntersectionData:
	return intersection_by_id.get(inter_id, null)


func get_path(path_id: int) -> PathData:
	return path_by_id.get(path_id, null)


func get_robber_tile() -> HexTileData:
	return get_tile(robber_tile_id)


func set_robber_tile(tile_id: int) -> bool:
	if not tile_by_id.has(tile_id):
		return false
	robber_tile_id = tile_id
	return true


func get_adjacent_intersections(inter_id: int) -> Array[IntersectionData]:
	var result: Array[IntersectionData] = []
	for nid in intersection_neighbors.get(inter_id, []):
		var inter: IntersectionData = intersection_by_id.get(nid, null)
		if inter != null:
			result.append(inter)
	return result


func get_paths_from_intersection(inter_id: int) -> Array[PathData]:
	var result: Array[PathData] = []
	for pid in intersection_to_paths.get(inter_id, []):
		var p: PathData = path_by_id.get(pid, null)
		if p != null:
			result.append(p)
	return result


func get_intersections_of_path(path_id: int) -> Array[IntersectionData]:
	var result: Array[IntersectionData] = []
	for iid in path_to_intersections.get(path_id, []):
		var inter: IntersectionData = intersection_by_id.get(iid, null)
		if inter != null:
			result.append(inter)
	return result


func get_intersections_of_tile(tile_id: int) -> Array[IntersectionData]:
	var result: Array[IntersectionData] = []
	for iid in tile_to_intersections.get(tile_id, []):
		var inter: IntersectionData = intersection_by_id.get(iid, null)
		if inter != null:
			result.append(inter)
	return result


func get_tiles_of_intersection(inter_id: int) -> Array[HexTileData]:
	var result: Array[HexTileData] = []
	for tid in intersection_to_tiles.get(inter_id, []):
		var t: HexTileData = tile_by_id.get(tid, null)
		if t != null:
			result.append(t)
	return result


func get_harbors_at_intersection(inter_id: int) -> Array[HarborData]:
	var result: Array[HarborData] = []
	for h in harbors:
		if h.intersection_a == inter_id or h.intersection_b == inter_id:
			result.append(h)
	return result


func get_neighbor_tiles(tile_id: int) -> Array[HexTileData]:
	var tile := get_tile(tile_id)
	if tile == null:
		return []
	var result: Array[HexTileData] = []
	for dir in HexMath.HEX_DIRECTIONS:
		var nkey := HexMath.cube_key(tile.cube + dir)
		if coord_to_tile_id.has(nkey):
			result.append(tile_by_id[int(coord_to_tile_id[nkey])])
	return result


func to_dict() -> Dictionary:
	var tiles_arr: Array = []
	for t in tiles:
		tiles_arr.append(t.to_dict())

	var inter_arr: Array = []
	for i in intersections:
		inter_arr.append(i.to_dict())

	var path_arr: Array = []
	for p in paths:
		path_arr.append(p.to_dict())

	var harbor_arr: Array = []
	for h in harbors:
		harbor_arr.append(h.to_dict())

	return {
		"robber_tile_id": robber_tile_id,
		"tiles": tiles_arr,
		"intersections": inter_arr,
		"paths": path_arr,
		"harbors": harbor_arr,
		"tile_to_intersections": _stringify_int_map(tile_to_intersections),
		"intersection_to_tiles": _stringify_int_map(intersection_to_tiles),
		"intersection_to_paths": _stringify_int_map(intersection_to_paths),
		"path_to_intersections": _stringify_int_map(path_to_intersections),
		"intersection_neighbors": _stringify_int_map(intersection_neighbors),
	}


static func from_dict(d: Dictionary) -> BoardModel:
	var board := BoardModel.new()
	board.robber_tile_id = int(d.get("robber_tile_id", 0))

	for td in d.get("tiles", []):
		var tile := HexTileData.from_dict(td)
		board.tiles.append(tile)
		board.tile_by_id[tile.id] = tile
		board.coord_to_tile_id[HexMath.cube_key(tile.cube)] = tile.id

	for idata in d.get("intersections", []):
		var inter := IntersectionData.from_dict(idata)
		board.intersections.append(inter)
		board.intersection_by_id[inter.id] = inter

	for pdata in d.get("paths", []):
		var p := PathData.from_dict(pdata)
		board.paths.append(p)
		board.path_by_id[p.id] = p

	for hdata in d.get("harbors", []):
		board.harbors.append(HarborData.from_dict(hdata))

	board.tile_to_intersections = _parse_int_map(d.get("tile_to_intersections", {}))
	board.intersection_to_tiles = _parse_int_map(d.get("intersection_to_tiles", {}))
	board.intersection_to_paths = _parse_int_map(d.get("intersection_to_paths", {}))
	board.path_to_intersections = _parse_int_map(d.get("path_to_intersections", {}))
	board.intersection_neighbors = _parse_int_map(d.get("intersection_neighbors", {}))
	return board


static func _stringify_int_map(src: Dictionary) -> Dictionary:
	var out := {}
	for k in src.keys():
		out[str(k)] = src[k].duplicate()
	return out


static func _parse_int_map(src: Dictionary) -> Dictionary:
	var out := {}
	for k in src.keys():
		var arr: Array = []
		for v in src[k]:
			arr.append(int(v))
		out[int(k)] = arr
	return out

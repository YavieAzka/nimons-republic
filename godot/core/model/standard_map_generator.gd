class_name StandardMapGenerator
extends RefCounted
## Standard Banana Republic map generator (19 hex tiles, 54 intersections, 72 paths, 9 harbors).
## Exact coordinate, terrain, token, and harbor parity with Java StandardMapGenerator.java.


func get_map_name() -> String:
	return "Standard Banana Island"


func generate_board() -> BoardModel:
	var T := BananaEnums.TerrainType
	var R := BananaEnums.ResourceType

	var tile_specs: Array = [
		# Ring 0 — center (Desert = initial Purple Nimon tile)
		{"cube": Vector3i(0, 0, 0), "terrain": T.DESERT, "token": 0},

		# Ring 1 — 6 tiles clockwise
		{"cube": Vector3i(1, -1, 0), "terrain": T.FIELD, "token": 9},
		{"cube": Vector3i(1, 0, -1), "terrain": T.HILL, "token": 10},
		{"cube": Vector3i(0, 1, -1), "terrain": T.FOREST, "token": 6},
		{"cube": Vector3i(-1, 1, 0), "terrain": T.BANANAGARDEN, "token": 3},
		{"cube": Vector3i(-1, 0, 1), "terrain": T.MOUNTAIN, "token": 8},
		{"cube": Vector3i(0, -1, 1), "terrain": T.FIELD, "token": 4},

		# Ring 2 — 12 tiles clockwise
		{"cube": Vector3i(2, -2, 0), "terrain": T.FOREST, "token": 5},
		{"cube": Vector3i(2, -1, -1), "terrain": T.BANANAGARDEN, "token": 2},
		{"cube": Vector3i(2, 0, -2), "terrain": T.HILL, "token": 6},
		{"cube": Vector3i(1, 1, -2), "terrain": T.MOUNTAIN, "token": 11},
		{"cube": Vector3i(0, 2, -2), "terrain": T.FOREST, "token": 3},
		{"cube": Vector3i(-1, 2, -1), "terrain": T.FIELD, "token": 4},
		{"cube": Vector3i(-2, 2, 0), "terrain": T.BANANAGARDEN, "token": 5},
		{"cube": Vector3i(-2, 1, 1), "terrain": T.HILL, "token": 9},
		{"cube": Vector3i(-2, 0, 2), "terrain": T.FOREST, "token": 10},
		{"cube": Vector3i(-1, -1, 2), "terrain": T.MOUNTAIN, "token": 8},
		{"cube": Vector3i(0, -2, 2), "terrain": T.FIELD, "token": 11},
		{"cube": Vector3i(1, -2, 1), "terrain": T.BANANAGARDEN, "token": 12},
	]

	var harbor_specs: Array = [
		{"cube": Vector3i(2, -2, 0), "v_a": 0, "v_b": 1, "resource": -1, "ratio": 3},
		{"cube": Vector3i(2, 0, -2), "v_a": 1, "v_b": 2, "resource": R.BRICK, "ratio": 2},
		{"cube": Vector3i(1, 1, -2), "v_a": 1, "v_b": 2, "resource": R.WOOD, "ratio": 2},
		{"cube": Vector3i(0, 2, -2), "v_a": 2, "v_b": 3, "resource": -1, "ratio": 3},
		{"cube": Vector3i(-2, 2, 0), "v_a": 3, "v_b": 4, "resource": R.WHEAT, "ratio": 2},
		{"cube": Vector3i(-2, 0, 2), "v_a": 4, "v_b": 5, "resource": R.ORE, "ratio": 2},
		{"cube": Vector3i(-1, -1, 2), "v_a": 4, "v_b": 5, "resource": -1, "ratio": 3},
		{"cube": Vector3i(0, -2, 2), "v_a": 5, "v_b": 0, "resource": R.BANANA, "ratio": 2},
		{"cube": Vector3i(1, -2, 1), "v_a": 5, "v_b": 0, "resource": -1, "ratio": 3},
	]

	return BoardModel.build_from_specs(tile_specs, harbor_specs)

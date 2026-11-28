extends RefCounted
## Sample Custom Map Mod: Donut Island (12-tile outer ring + desert lagoon hole in center,
## inspired by src/Data/DonutIsland.jar from the Java version).


func get_map_name() -> String:
	return "Donut Island (Mod)"


func generate_board() -> BoardModel:
	var T := BananaEnums.TerrainType
	var R := BananaEnums.ResourceType

	# Ring 2 (12 coastal tiles) + 1 inner desert island bridge
	var tile_specs: Array = [
		{"cube": Vector3i(2, -2, 0), "terrain": T.FOREST, "token": 6},
		{"cube": Vector3i(2, -1, -1), "terrain": T.BANANAGARDEN, "token": 9},
		{"cube": Vector3i(2, 0, -2), "terrain": T.HILL, "token": 5},
		{"cube": Vector3i(1, 1, -2), "terrain": T.MOUNTAIN, "token": 8},
		{"cube": Vector3i(0, 2, -2), "terrain": T.FOREST, "token": 4},
		{"cube": Vector3i(-1, 2, -1), "terrain": T.FIELD, "token": 10},
		{"cube": Vector3i(-2, 2, 0), "terrain": T.BANANAGARDEN, "token": 6},
		{"cube": Vector3i(-2, 1, 1), "terrain": T.HILL, "token": 3},
		{"cube": Vector3i(-2, 0, 2), "terrain": T.FOREST, "token": 11},
		{"cube": Vector3i(-1, -1, 2), "terrain": T.MOUNTAIN, "token": 8},
		{"cube": Vector3i(0, -2, 2), "terrain": T.FIELD, "token": 5},
		{"cube": Vector3i(1, -2, 1), "terrain": T.BANANAGARDEN, "token": 9},
		# Ring 1 ring with center hole at (0,0,0)
		{"cube": Vector3i(1, -1, 0), "terrain": T.DESERT, "token": 0},
		{"cube": Vector3i(1, 0, -1), "terrain": T.FIELD, "token": 4},
		{"cube": Vector3i(0, 1, -1), "terrain": T.HILL, "token": 10},
		{"cube": Vector3i(-1, 1, 0), "terrain": T.MOUNTAIN, "token": 12},
		{"cube": Vector3i(-1, 0, 1), "terrain": T.FOREST, "token": 3},
		{"cube": Vector3i(0, -1, 1), "terrain": T.BANANAGARDEN, "token": 2},
	]

	var harbor_specs: Array = [
		{"cube": Vector3i(2, -2, 0), "v_a": 0, "v_b": 1, "resource": -1, "ratio": 3},
		{"cube": Vector3i(2, 0, -2), "v_a": 1, "v_b": 2, "resource": R.BRICK, "ratio": 2},
		{"cube": Vector3i(0, 2, -2), "v_a": 2, "v_b": 3, "resource": R.WOOD, "ratio": 2},
		{"cube": Vector3i(-2, 2, 0), "v_a": 3, "v_b": 4, "resource": R.WHEAT, "ratio": 2},
		{"cube": Vector3i(-2, 0, 2), "v_a": 4, "v_b": 5, "resource": R.ORE, "ratio": 2},
		{"cube": Vector3i(0, -2, 2), "v_a": 5, "v_b": 0, "resource": R.BANANA, "ratio": 2},
	]

	return BoardModel.build_from_specs(tile_specs, harbor_specs)

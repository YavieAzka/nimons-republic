class_name HexMath
extends RefCounted
## Pure mathematical helpers for pointy-top cube-coordinate hex boards.
## Cube invariant: q + r + s == 0 (stored in Vector3i(q, r, s)).

const HEX_RADIUS: float = 1.0
const SQRT3: float = 1.7320508075688772

# 6 clockwise neighbor directions matching Java StandardMapGenerator
const HEX_DIRECTIONS: Array[Vector3i] = [
	Vector3i(1, -1, 0),
	Vector3i(1, 0, -1),
	Vector3i(0, 1, -1),
	Vector3i(-1, 1, 0),
	Vector3i(-1, 0, 1),
	Vector3i(0, -1, 1),
]


static func cube_to_world(cube: Vector3i, radius: float = HEX_RADIUS, y: float = 0.0) -> Vector3:
	var x: float = radius * SQRT3 * (float(cube.x) + float(cube.y) * 0.5)
	var z: float = radius * 1.5 * float(cube.y)
	return Vector3(x, y, z)


static func geo_coord_for_vertex(tile_cube: Vector3i, vertex_idx: int) -> Vector3i:
	var idx: int = posmod(vertex_idx, 6)
	var d1: Vector3i = HEX_DIRECTIONS[idx]
	var d2: Vector3i = HEX_DIRECTIONS[(idx + 1) % 6]
	return tile_cube * 3 + d1 + d2


static func geo_to_world(geo_coord: Vector3i, radius: float = HEX_RADIUS, y: float = 0.0) -> Vector3:
	var fq: float = float(geo_coord.x) / 3.0
	var fr: float = float(geo_coord.y) / 3.0
	var x: float = radius * SQRT3 * (fq + fr * 0.5)
	var z: float = radius * 1.5 * fr
	return Vector3(x, y, z)


static func vertex_world_offset(vertex_idx: int, radius: float = HEX_RADIUS) -> Vector3:
	# Vertex i lies between direction i and (i+1)%6 -> angle = -30 deg + 60 deg * i in XZ
	var angle: float = deg_to_rad(-30.0 + 60.0 * float(posmod(vertex_idx, 6)))
	return Vector3(radius * cos(angle), 0.0, radius * sin(angle))


static func cube_key(cube: Vector3i) -> String:
	return "%d,%d,%d" % [cube.x, cube.y, cube.z]


static func geo_key(geo: Vector3i) -> String:
	return "%d:%d:%d" % [geo.x, geo.y, geo.z]


static func edge_key(inter_a: int, inter_b: int) -> String:
	return "%d-%d" % [mini(inter_a, inter_b), maxi(inter_a, inter_b)]

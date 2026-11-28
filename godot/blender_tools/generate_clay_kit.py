"""
Banana Republic — Studio Monochrome Clay Blender Asset Generator (Blender 3.6 / 4.x)
====================================================================================
Generates high-craft beveled white-clay miniature .glb models matching the exact
Godot 4 grid scale (HEX_RADIUS = 1.0m, top surface at Y=0 in Godot / Z=0 in Blender)
and exports them directly into `godot/assets/models/`.

Usage (Command Line):
    blender --background --python godot/blender_tools/generate_clay_kit.py

Usage (Inside Blender):
    Open Scripting tab -> Open this file -> Run Script.

Godot's `ProceduralClayMeshes` automatically detects these filenames in
`res://assets/models/` and applies `studio_clay_material.tres`!
"""

import math
import os
import random
import bpy
import bmesh
from mathutils import Vector

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
EXPORT_DIR = os.path.normpath(os.path.join(SCRIPT_DIR, "..", "assets", "models"))
os.makedirs(EXPORT_DIR, exist_ok=True)


def clear_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)


def set_smooth(obj):
    if obj.type != "MESH":
        return
    for poly in obj.data.polygons:
        poly.use_smooth = True


def add_bevel(obj, width=0.015, segments=2):
    mod = obj.modifiers.new(name="ClayBevel", type="BEVEL")
    mod.width = width
    mod.segments = segments
    mod.limit_method = "ANGLE"


def add_subsurf(obj, levels=1):
    mod = obj.modifiers.new(name="ClaySubsurf", type="SUBSURF")
    mod.levels = levels
    mod.render_levels = levels


def join_and_export(objects, filename):
    bpy.ops.object.select_all(action="DESELECT")
    valid = [o for o in objects if o is not None and o.type == "MESH"]
    if not valid:
        return
    for o in valid:
        o.select_set(True)
    bpy.context.view_layer.objects.active = valid[0]

    # Apply modifiers before join for clean static clay meshes
    for o in valid:
        bpy.context.view_layer.objects.active = o
        for mod in list(o.modifiers):
            try:
                bpy.ops.object.modifier_apply(modifier=mod.name)
            except Exception:
                pass

    bpy.ops.object.select_all(action="DESELECT")
    for o in valid:
        o.select_set(True)
    bpy.context.view_layer.objects.active = valid[0]
    if len(valid) > 1:
        bpy.ops.object.join()

    merged = bpy.context.view_layer.objects.active
    merged.name = os.path.splitext(filename)[0]
    set_smooth(merged)

    out_path = os.path.join(EXPORT_DIR, filename)
    bpy.ops.export_scene.gltf(
        filepath=out_path,
        export_format="GLB",
        use_selection=True,
        export_materials="NONE",  # Godot overrides with studio_clay_material.tres
        export_yup=True,
    )
    print(f"[ClayKit] Exported: {out_path}")


def create_hex_slab(radius=0.985, depth=0.28):
    """Pointy-top hex matching Godot HexMath (vertices at -30 + 60*i degrees)."""
    bm = bmesh.new()
    top_verts = []
    bot_verts = []
    for i in range(6):
        ang = math.radians(-30.0 + 60.0 * i)
        x = radius * math.cos(ang)
        y = -radius * math.sin(ang)  # Blender +Y maps to Godot -Z under export_yup
        top_verts.append(bm.verts.new((x, y, 0.0)))
        bot_verts.append(bm.verts.new((x, y, -depth)))

    bm.faces.new(top_verts)
    bm.faces.new(list(reversed(bot_verts)))
    for i in range(6):
        j = (i + 1) % 6
        bm.faces.new([top_verts[i], bot_verts[i], bot_verts[j], top_verts[j]])

    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    mesh = bpy.data.meshes.new("HexSlabMesh")
    bm.to_mesh(mesh)
    bm.free()

    obj = bpy.data.objects.new("HexSlab", mesh)
    bpy.context.collection.objects.link(obj)
    add_bevel(obj, width=0.032, segments=3)
    return obj


def add_ico(loc, rad, scale=(1, 1, 1), subdiv=2):
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=subdiv, radius=rad, location=loc)
    obj = bpy.context.active_object
    obj.scale = scale
    return obj


def add_cyl(loc, r_top, r_bot, depth, verts=12, rot=(0, 0, 0)):
    bpy.ops.mesh.primitive_cone_add(
        vertices=verts, radius1=r_bot, radius2=r_top, depth=depth, location=loc, rotation=rot
    )
    return bpy.context.active_object


def add_box(loc, size, rot=(0, 0, 0), bevel_w=0.01):
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=loc, rotation=rot)
    obj = bpy.context.active_object
    obj.scale = size
    if bevel_w > 0:
        add_bevel(obj, width=bevel_w, segments=2)
    return obj


# ==============================================================================
# 6 ARCHITECTURAL CLAY HEX TERRAINS
# ==============================================================================

def build_hex_forest():
    clear_scene()
    rng = random.Random(101)
    objs = [create_hex_slab()]

    # Lush sculpted botanical foliage clusters + pebble borders (matching reference photo!)
    for idx in range(7):
        ang = math.radians(idx * (360.0 / 7.0) + rng.uniform(-10, 10))
        dist = rng.uniform(0.44, 0.65)
        bx, by = math.cos(ang) * dist, math.sin(ang) * dist
        hs = rng.uniform(0.85, 1.25)

        objs.append(add_cyl((bx, by, 0.11 * hs), 0.024, 0.042, 0.22 * hs, 10))
        # Dense 9-leaf cluster per tree for rich white-clay SSAO crevices
        cz = 0.24 * hs
        objs.append(add_ico((bx, by, cz + 0.06 * hs), 0.078 * hs, (1.1, 1.0, 0.9), 2))
        for k in range(8):
            ka = math.radians(k * 45.0 + rng.uniform(-14, 14))
            kr = rng.uniform(0.055, 0.095) * hs
            kz = cz + rng.uniform(-0.04, 0.05) * hs
            objs.append(add_ico((bx + math.cos(ka) * kr, by + math.sin(ka) * kr, kz), rng.uniform(0.045, 0.068) * hs, (1.1, 0.9, 0.85), 2))

    # Sculpted pebbles around perimeter
    for _ in range(28):
        a = rng.uniform(0, math.tau)
        d = rng.uniform(0.32, 0.78)
        objs.append(add_ico((math.cos(a) * d, math.sin(a) * d, 0.012), rng.uniform(0.018, 0.035), (1.2, 0.9, 0.55), 1))

    join_and_export(objs, "hex_forest.glb")


def build_hex_hill():
    clear_scene()
    rng = random.Random(202)
    objs = [create_hex_slab()]

    for bx, by, sc in [(-0.36, 0.26, 1.15), (0.38, 0.20, 0.95), (0.02, -0.44, 1.05)]:
        objs.append(add_cyl((bx, by, 0.05 * sc), 0.23 * sc, 0.30 * sc, 0.11 * sc, 16))
        objs.append(add_cyl((bx, by, 0.13 * sc), 0.16 * sc, 0.21 * sc, 0.09 * sc, 16))
        objs.append(add_ico((bx, by, 0.18 * sc), 0.15 * sc, (1.0, 1.0, 0.6), 2))

    for idx in range(3):
        a = math.radians(30 + idx * 120)
        bx, by = math.cos(a) * 0.56, math.sin(a) * 0.56
        yaw = rng.uniform(0, math.pi)
        objs.append(add_box((bx, by, 0.022), (0.09, 0.048, 0.042), (0, 0, yaw), 0.005))
        objs.append(add_box((bx + 0.02, by - 0.01, 0.064), (0.09, 0.048, 0.042), (0, 0, yaw + 0.25), 0.005))

    join_and_export(objs, "hex_hill.glb")


def build_hex_field():
    clear_scene()
    objs = [create_hex_slab()]
    for row in [-3, -2, 2, 3]:
        y_off = row * 0.155
        length = 0.72 - abs(row) * 0.08
        objs.append(add_box((0.0, y_off, 0.016), (length, 0.055, 0.032), (0, 0, 0), 0.012))

    # Hay bales + miniature windmill
    for hx, hy in [(-0.48, -0.04), (-0.34, -0.14), (0.48, 0.05)]:
        objs.append(add_cyl((hx, hy, 0.06), 0.065, 0.065, 0.10, 14, (math.radians(90), 0, 0.4)))

    objs.append(add_cyl((0.48, -0.24, 0.14), 0.045, 0.082, 0.28, 10))
    objs.append(add_box((0.48, -0.30, 0.23), (0.24, 0.014, 0.032), (0, math.radians(28), 0), 0.003))
    objs.append(add_box((0.48, -0.30, 0.23), (0.24, 0.014, 0.032), (0, math.radians(118), 0), 0.003))

    join_and_export(objs, "hex_field.glb")


def build_hex_mountain():
    clear_scene()
    rng = random.Random(303)
    objs = [create_hex_slab()]
    for px, py, h, r in [
        (-0.36, 0.26, 0.62, 0.28),
        (0.38, 0.18, 0.50, 0.24),
        (0.04, -0.44, 0.56, 0.26),
        (-0.44, -0.28, 0.34, 0.20),
        (0.42, -0.30, 0.32, 0.19),
    ]:
        pk = add_cyl((px, py, h * 0.48), 0.025, r, h, 7, (0, 0, rng.uniform(0, 1.0)))
        add_bevel(pk, width=0.018, segments=2)
        objs.append(pk)

    join_and_export(objs, "hex_mountain.glb")


def build_hex_banana_garden():
    clear_scene()
    rng = random.Random(404)
    objs = [create_hex_slab()]
    for ang_deg in [25, 145, 265]:
        a = math.radians(ang_deg + rng.uniform(-10, 10))
        bx, by = math.cos(a) * 0.48, math.sin(a) * 0.48
        dx, dy = math.cos(a), math.sin(a)
        objs.append(add_cyl((bx, by, 0.07), 0.026, 0.036, 0.14, 10))
        objs.append(add_cyl((bx + dx * 0.03, by + dy * 0.03, 0.19), 0.022, 0.028, 0.14, 10))
        tx, ty, tz = bx + dx * 0.06, by + dy * 0.06, 0.28
        for f_i in range(6):
            fa = math.radians(f_i * 60.0)
            objs.append(
                add_box(
                    (tx + math.cos(fa) * 0.12, ty + math.sin(fa) * 0.12, tz),
                    (0.22, 0.055, 0.018),
                    (0, math.radians(22), fa),
                    0.006,
                )
            )
        objs.append(add_ico((tx, ty, tz - 0.05), 0.042, (0.8, 0.8, 1.3), 2))

    join_and_export(objs, "hex_bananagarden.glb")


def build_hex_desert():
    clear_scene()
    objs = [create_hex_slab()]
    objs.append(add_ico((-0.24, 0.22, -0.02), 0.40, (1.15, 0.85, 0.28), 3))
    objs.append(add_ico((0.28, -0.24, -0.025), 0.36, (1.05, 0.80, 0.24), 3))
    for rx, ry in [(-0.52, -0.26), (0.48, 0.32), (0.10, 0.56)]:
        objs.append(add_ico((rx, ry, 0.02), 0.055, (1.2, 0.9, 0.65), 2))
    join_and_export(objs, "hex_desert.glb")


# ==============================================================================
# ARCHITECTURAL BUILDINGS, PIPE, & PURPLE NIMON
# ==============================================================================

def build_watchtower():
    clear_scene()
    objs = [
        add_cyl((0, 0, 0.028), 0.15, 0.17, 0.056, 8),
        add_cyl((0, 0, 0.16), 0.095, 0.12, 0.22, 8),
        add_cyl((0, 0, 0.28), 0.14, 0.12, 0.048, 8),
        add_cyl((0, 0, 0.37), 0.012, 0.165, 0.14, 8),
        add_ico((0, 0, 0.45), 0.03, (1, 1, 1), 2),
    ]
    for o in objs[:4]:
        add_bevel(o, width=0.008, segments=2)
    join_and_export(objs, "watchtower.glb")


def build_laboratory():
    clear_scene()
    objs = [
        add_box((0, 0, 0.035), (0.35, 0.29, 0.07), (0, 0, 0), 0.012),
        add_box((-0.02, 0, 0.155), (0.28, 0.21, 0.19), (0, 0, 0), 0.012),
        add_cyl((0.045, 0, 0.28), 0.125, 0.135, 0.11, 20),
        add_ico((0.045, 0, 0.34), 0.128, (1, 1, 0.88), 3),
        add_cyl((-0.09, 0, 0.36), 0.012, 0.028, 0.23, 12),
        add_ico((-0.09, 0, 0.485), 0.034, (1, 1, 1), 2),
    ]
    join_and_export(objs, "laboratory.glb")


def build_transport_pipe():
    clear_scene()
    # Oriented along Blender Y (maps to Godot Z)
    objs = [
        add_cyl((0, 0, 0.052), 0.048, 0.048, 0.68, 16, (math.radians(90), 0, 0)),
        add_cyl((0, -0.26, 0.052), 0.068, 0.068, 0.045, 16, (math.radians(90), 0, 0)),
        add_cyl((0, 0.26, 0.052), 0.068, 0.068, 0.045, 16, (math.radians(90), 0, 0)),
    ]
    for o in objs:
        add_bevel(o, width=0.006, segments=2)
    join_and_export(objs, "transport_pipe.glb")


def build_purple_nimon():
    clear_scene()
    objs = [
        add_cyl((0, 0, 0.024), 0.16, 0.18, 0.048, 20),
        add_cyl((0, 0, 0.21), 0.115, 0.115, 0.20, 20),
        add_ico((0, 0, 0.31), 0.115, (1, 1, 1), 3),
        add_ico((0, 0, 0.11), 0.115, (1, 1, 0.75), 3),
        add_cyl((0, 0, 0.305), 0.123, 0.123, 0.036, 20),
        add_cyl((0, -0.095, 0.305), 0.064, 0.064, 0.055, 18, (math.radians(90), 0, 0)),
        add_cyl((-0.035, 0, 0.435), 0.012, 0.022, 0.085, 8, (0, math.radians(-24), 0)),
        add_cyl((0.0, 0, 0.45), 0.012, 0.022, 0.095, 8, (math.radians(10), 0, 0)),
        add_cyl((0.035, 0, 0.435), 0.012, 0.022, 0.085, 8, (0, math.radians(24), 0)),
    ]
    join_and_export(objs, "purple_nimon.glb")


def main():
    print(f"[ClayKit] Generating Studio Monochrome Clay assets into: {EXPORT_DIR}")
    build_hex_forest()
    build_hex_hill()
    build_hex_field()
    build_hex_mountain()
    build_hex_banana_garden()
    build_hex_desert()
    build_watchtower()
    build_laboratory()
    build_transport_pipe()
    build_purple_nimon()
    print("[ClayKit] All 10 Studio Monochrome Clay .glb assets generated successfully!")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""
Converts blockbench/tamed_penguin.bbmodel (free-form cubes, per-face UVs on a big atlas)
into what the game needs:

  * src/main/java/com/penguinmod/client/TamedPenguinParts.java      (the model parts)
  * src/main/resources/assets/penguinmod/textures/entity/tamed_penguin.png (box-UV texture)

Re-run it whenever you change the tamed model in Blockbench:

    python3 tools/generate_tamed_model.py

Needs: Python 3, Pillow.
"""
import base64, io, json, math, os, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BBMODEL = os.path.join(ROOT, "blockbench", "tamed_penguin.bbmodel")
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/penguinmod/client/TamedPenguinParts.java")
PNG_OUT = os.path.join(ROOT, "src/main/resources/assets/penguinmod/textures/entity/tamed_penguin.png")

# 1 Blockbench unit = M model units. 6.0 is about 1:1 with the atlas (so no detail is lost);
# the renderer scales the tamed model back down by MODEL_UNIT_SCALE (see TamedPenguinParts).
M = 6.0
GROUND = 24.0          # entity models stand on y = 24
PAD = 2                # empty pixels between cubes in the texture
TEX = 1024             # texture size (must match PenguinModel.createBodyLayer)

d = json.load(open(BBMODEL))
elements = {e["uuid"]: e for e in d["elements"]}
groups = {g["name"]: [elements[c] for c in g["children"]] for g in d["outliner"]}
atlas = Image.open(io.BytesIO(base64.b64decode(d["textures"][0]["source"].split(",")[1]))).convert("RGBA")


def J(x, y, z):
    """Blockbench point -> Java model point (x mirrored, y flipped, ground at y=24)."""
    return (-M * x, GROUND - M * y, M * z)


# java part name -> (bb groups merged into it, parent part, pivot in Blockbench coords, rotation in degrees)
PARTS = [
    ("t_body",        ["body"],                  None,       (0.0, 4.6, 0.0),    (0, 0, 0)),
    ("t_pack",        ["backpack"],              "t_body",   (0.0, 4.6, 0.0),    (0, 0, 0)),
    ("t_head",        ["head", "beak"],          "t_body",   (0.0, 23.0, -0.7),  (0, 0, 0)),
    ("t_flipper_pos", ["flipper-east"],          "t_body",   (8.0, 20.8, 0.0),   (0, 0, 8)),
    ("t_flipper_neg", ["flipper-west"],          "t_body",   (-8.0, 20.8, 0.0),  (0, 0, -8)),
    ("t_tail",        ["tail"],                  "t_body",   (0.0, 4.2, 5.6),    (18, 0, 0)),
    ("t_foot_pos",    ["foot-east"],             None,       "FOOT",             (0, 0, 0)),
    ("t_foot_neg",    ["foot-west"],             None,       "FOOT",             (0, 0, 0)),
]

# ---------------------------------------------------------------- texture packing
cubes = []   # every cube with its Java dims and texture position
for pname, gnames, parent, pivot, rot in PARTS:
    for g in gnames:
        for e in groups[g]:
            w = M * (e["to"][0] - e["from"][0])
            h = M * (e["to"][1] - e["from"][1])
            dd = M * (e["to"][2] - e["from"][2])
            # the thin "under-crown" planes sit inside the head: they must turn with it,
            # otherwise they poke out as a square when the head moves
            owner = "t_head" if e["name"].startswith("under-crown") else pname
            cubes.append(dict(part=owner, e=e, w=w, h=h, d=dd,
                              bw=math.ceil(2 * dd + 2 * w) + PAD, bh=math.ceil(dd + h) + PAD))

order = sorted(cubes, key=lambda c: -c["bh"])
x = y = rowh = 0
for c in order:
    if x + c["bw"] > TEX:
        x = 0; y += rowh; rowh = 0
    c["u"], c["v"] = x, y
    x += c["bw"]; rowh = max(rowh, c["bh"])
if y + rowh > TEX:
    sys.exit("texture too small for this scale: needs %d px" % (y + rowh))
print("texture rows used: %d / %d" % (y + rowh, TEX))

out = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))


def face_crop(e, face):
    u = e["faces"][face]["uv"]
    return atlas.crop((int(u[0]), int(u[1]), int(u[2]), int(u[3])))


def put(c, face, x0, x1, y0, y1):
    """Paste the Blockbench face into the (float) layout rectangle, aligned to whole pixels."""
    X0, X1 = round(c["u"] + x0), round(c["u"] + x1)
    Y0, Y1 = round(c["v"] + y0), round(c["v"] + y1)
    X1 = max(X1, X0 + 1); Y1 = max(Y1, Y0 + 1)
    img = face_crop(c["e"], face).resize((X1 - X0, Y1 - Y0), Image.BOX)
    out.paste(img, (X0, Y0))


for c in cubes:
    w, h, dd = c["w"], c["h"], c["d"]
    # Blockbench / Minecraft box-UV layout (verified against the existing penguin.png):
    put(c, "up",    dd,          dd + w,          0,  dd)
    put(c, "down",  dd + w,      dd + 2 * w,      0,  dd)
    put(c, "east",  0,           dd,              dd, dd + h)   # bb east  = java west  (x mirrored)
    put(c, "north", dd,          dd + w,          dd, dd + h)
    put(c, "west",  dd + w,      2 * dd + w,      dd, dd + h)
    put(c, "south", 2 * dd + w,  2 * dd + 2 * w,  dd, dd + h)

os.makedirs(os.path.dirname(PNG_OUT), exist_ok=True)
out.save(PNG_OUT)

# ---------------------------------------------------------------- java generation
def f(v):
    s = ("%.4f" % v).rstrip("0").rstrip(".")
    if s in ("-0", ""): s = "0"
    return s + "F"


pivot_j = {}
for pname, gnames, parent, pivot, rot in PARTS:
    if pivot == "FOOT":
        top = max(e["to"][1] for g in gnames for e in groups[g])
        o = groups[gnames[0]][0]["origin"]
        pivot = (o[0], top, o[2])
    pivot_j[pname] = J(*pivot)

lines = []
for pname, gnames, parent, pivot, rot in PARTS:
    px, py, pz = pivot_j[pname]
    if parent:
        qx, qy, qz = pivot_j[parent]
        ox, oy, oz = px - qx, py - qy, pz - qz
    else:
        ox, oy, oz = px, py, pz
    # rotation conversion: bb -> java is a 180 degree turn about z, so x/y angles flip sign
    rx, ry, rz = (-math.radians(rot[0]), -math.radians(rot[1]), math.radians(rot[2]))
    cube_lines = []
    for c in cubes:
        if c["part"] != pname: continue
        e = c["e"]
        x0, y0, z0 = J(e["to"][0], e["to"][1], e["from"][2])  # min corner in java space
        mnx = -M * e["to"][0]; mny = GROUND - M * e["to"][1]; mnz = M * e["from"][2]
        cube_lines.append("                .texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s) /* %s */" % (
            c["u"], c["v"], f(mnx - px), f(mny - py), f(mnz - pz), f(c["w"]), f(c["h"]), f(c["d"]), e["name"]))
    var = "".join(w.capitalize() for w in pname.split("_"))
    var = var[0].lower() + var[1:]
    parent_var = "tamed" if not parent else "".join(w.capitalize() for w in parent.split("_"))
    if parent: parent_var = parent_var[0].lower() + parent_var[1:]
    lines.append('        PartDefinition %s = %s.addOrReplaceChild("%s",\n            CubeListBuilder.create()\n%s,\n            PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s));\n' % (
        var, parent_var, pname, "\n".join(cube_lines), f(ox), f(oy), f(oz), f(rx), f(ry), f(rz)))

java = '''package com.penguinmod.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GENERATED by tools/generate_tamed_model.py from blockbench/tamed_penguin.bbmodel.
 * Do not edit by hand - change the model in Blockbench and run the script again.
 *
 * Texture: assets/penguinmod/textures/entity/tamed_penguin.png (%dx%d, box UV).
 * The cubes are built %sx larger than the plain penguin so the texture keeps its detail,
 * so the renderer scales the tamed model by 1 / MODEL_UNIT_SCALE (see PenguinRenderer).
 */
final class TamedPenguinParts {
    /** Blockbench units -> model units used for the tamed cubes (the plain penguin uses 0.8). */
    static final float MODEL_UNIT_SCALE = %sF;

    private TamedPenguinParts() {}

    /** Adds the "tamed" group (all tamed parts) below the model root. */
    static void addTo(PartDefinition root) {
        PartDefinition tamed = root.addOrReplaceChild("tamed",
            CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

%s    }
}
''' % (TEX, TEX, f(M / 0.8)[:-1], f(M / 0.8)[:-1], "\n".join(lines))
open(JAVA_OUT, "w").write(java)
print("wrote", JAVA_OUT, "and", PNG_OUT)

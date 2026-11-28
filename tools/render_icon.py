#!/usr/bin/env python3
"""
Renders the tamed penguin from blockbench/tamed_penguin.bbmodel into the mod icon
(src/main/resources/assets/penguinmod/icon.png, 128x128).

    python3 tools/render_icon.py            # icon from the original Blockbench atlas
    python3 tools/render_icon.py --check    # also render from the generated game texture and compare

Needs: Python 3, Pillow, numpy.
"""
import base64, io, json, math, os, re, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BB = json.load(open(os.path.join(ROOT, "blockbench/tamed_penguin.bbmodel")))
ATLAS = np.asarray(Image.open(io.BytesIO(base64.b64decode(BB["textures"][0]["source"].split(",")[1]))).convert("RGBA"))
GAME_TEX = np.asarray(Image.open(os.path.join(ROOT, "src/main/resources/assets/penguinmod/textures/entity/tamed_penguin.png")).convert("RGBA"))
JAVA = open(os.path.join(ROOT, "src/main/java/com/penguinmod/client/TamedPenguinParts.java")).read()
LAYOUT = {m.group(7): (int(m.group(1)), int(m.group(2)), float(m.group(4)), float(m.group(5)), float(m.group(6)))
          for m in re.finditer(r"texOffs\((\d+), (\d+)\)\.addBox\(([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F\) /\* (\S+) \*/", JAVA)
          for _ in [0]} if False else {}
for m in re.finditer(r"texOffs\((\d+), (\d+)\)\.addBox\(([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F, ([-\d.]+)F\) /\* (\S+) \*/", JAVA):
    LAYOUT[m.group(9)] = (int(m.group(1)), int(m.group(2)), float(m.group(6)), float(m.group(7)), float(m.group(8)))

# face -> (top-left corner selector, u axis, v axis) in Blockbench space (x east, y up, z south)
FACES = {
    "north": (("x1", "y1", "z0"), (-1, 0, 0), (0, -1, 0), (0, 0, -1)),
    "south": (("x0", "y1", "z1"), (1, 0, 0), (0, -1, 0), (0, 0, 1)),
    "east":  (("x1", "y1", "z1"), (0, 0, -1), (0, -1, 0), (1, 0, 0)),
    "west":  (("x0", "y1", "z0"), (0, 0, 1), (0, -1, 0), (-1, 0, 0)),
    "up":    (("x0", "y1", "z0"), (1, 0, 0), (0, 0, 1), (0, 1, 0)),
    "down":  (("x0", "y0", "z1"), (1, 0, 0), (0, 0, -1), (0, -1, 0)),
}


def rot_matrix(rot):
    rx, ry, rz = [math.radians(a) for a in rot]
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]); Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def layout_uv(name, face):
    U, V, w, h, d = LAYOUT[name]
    return {"up": (U + d, V, U + d + w, V + d), "down": (U + d + w, V, U + d + 2 * w, V + d),
            "east": (U, V + d, U + d, V + d + h), "north": (U + d, V + d, U + d + w, V + d + h),
            "west": (U + d + w, V + d, U + 2 * d + w, V + d + h),
            "south": (U + 2 * d + w, V + d, U + 2 * d + 2 * w, V + d + h)}[face]


def build_quads(source):
    quads = []
    for e in BB["elements"]:
        x0, y0, z0 = e["from"]; x1, y1, z1 = e["to"]
        sel = dict(x0=x0, x1=x1, y0=y0, y1=y1, z0=z0, z1=z1)
        R = rot_matrix(e.get("rotation") or (0, 0, 0)); o = np.array(e.get("origin", (0, 0, 0)), float)
        for face, (corner, ua, va, nrm) in FACES.items():
            tl = np.array([sel[c] for c in corner], float)
            ua = np.array(ua, float); va = np.array(va, float)
            usize = abs(np.dot(ua, [x1 - x0, y1 - y0, z1 - z0])); vsize = abs(np.dot(va, [x1 - x0, y1 - y0, z1 - z0]))
            if source == "atlas":
                uv = e["faces"][face]["uv"]
            else:
                uv = layout_uv(e["name"], face)
            P = [R @ (tl + ua * usize * a + va * vsize * b - o) + o for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))]
            quads.append((P, uv, R @ np.array(nrm, float)))
    return quads


def render(source, size=512, yaw=38.0, pitch=14.0, zoom=1.0):
    tex = ATLAS if source == "atlas" else GAME_TEX
    yw, pt = math.radians(yaw), math.radians(pitch)
    c = np.array([math.sin(yw) * math.cos(pt), math.sin(pt), -math.cos(yw) * math.cos(pt)])   # toward camera
    f = -c; right = np.cross(f, [0, 1, 0]); right /= np.linalg.norm(right); up = np.cross(right, f)
    center = np.array([0.0, 17.0, 0.0]); scale = size / 46.0 * zoom
    col = np.zeros((size, size, 4), np.uint8); zbuf = np.full((size, size), -1e9)
    light = np.array([-0.4, 0.8, -0.5]); light /= np.linalg.norm(light)
    for P, uv, n in build_quads(source):
        if np.dot(n, c) <= 0.001: continue
        pts = [((np.dot(p - center, right)) * scale + size / 2, size * 0.52 - np.dot(p - center, up) * scale, np.dot(p - center, c)) for p in P]
        xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
        X0, X1 = max(int(min(xs)), 0), min(int(max(xs)) + 1, size - 1); Y0, Y1 = max(int(min(ys)), 0), min(int(max(ys)) + 1, size - 1)
        if X1 <= X0 or Y1 <= Y0: continue
        gx, gy = np.meshgrid(np.arange(X0, X1 + 1) + 0.5, np.arange(Y0, Y1 + 1) + 0.5)
        A = np.array(pts[0][:2]); B = np.array(pts[1][:2]); D = np.array(pts[3][:2])
        M = np.array([[B[0] - A[0], D[0] - A[0]], [B[1] - A[1], D[1] - A[1]]])
        if abs(np.linalg.det(M)) < 1e-9: continue
        inv = np.linalg.inv(M); dx = gx - A[0]; dy = gy - A[1]
        a = inv[0, 0] * dx + inv[0, 1] * dy; b = inv[1, 0] * dx + inv[1, 1] * dy
        inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
        depth = pts[0][2] + a * (pts[1][2] - pts[0][2]) + b * (pts[3][2] - pts[0][2])
        tu = uv[0] + a * (uv[2] - uv[0]); tv = uv[1] + b * (uv[3] - uv[1])
        tx = np.clip(tu.astype(int), 0, tex.shape[1] - 1); ty = np.clip(tv.astype(int), 0, tex.shape[0] - 1)
        px = tex[ty, tx]
        shade = 0.72 + 0.28 * max(0.0, float(np.dot(n, light)))
        sub = zbuf[Y0:Y1 + 1, X0:X1 + 1]
        ok = inside & (px[..., 3] > 128) & (depth > sub)
        sub[ok] = depth[ok]
        rgb = (px[..., :3] * shade).astype(np.uint8)
        region = col[Y0:Y1 + 1, X0:X1 + 1]
        region[ok, :3] = rgb[ok]; region[ok, 3] = 255
    return Image.fromarray(col, "RGBA")


def icon(img):
    S = 512
    bg = Image.new("RGBA", (S, S))
    px = bg.load()
    for y in range(S):          # icy sky gradient
        t = y / S
        for x in range(S):
            px[x, y] = (int(150 + 70 * t), int(205 + 40 * t), int(245 + 8 * t), 255)
    dr = ImageDraw.Draw(bg)
    dr.ellipse((-120, 395, S + 120, S + 160), fill=(240, 247, 252, 255))             # snow ground
    dr.ellipse((-60, 440, S + 60, S + 140), fill=(255, 255, 255, 255))
    for fx, fy, r in ((70, 70, 5), (150, 130, 4), (420, 90, 6), (360, 170, 4), (460, 220, 4), (60, 230, 4), (250, 50, 3), (330, 60, 4)):
        dr.ellipse((fx - r, fy - r, fx + r, fy + r), fill=(255, 255, 255, 235))      # snow flakes
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse((110, 430, 400, 480), fill=(90, 120, 150, 120))
    bg.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(8)))
    bg.alpha_composite(img)
    # rounded corners
    mask = Image.new("L", (S, S), 0); ImageDraw.Draw(mask).rounded_rectangle((0, 0, S - 1, S - 1), radius=70, fill=255)
    bg.putalpha(mask)
    return bg.resize((128, 128), Image.LANCZOS)


if __name__ == "__main__":
    atlas_img = render("atlas")
    out = icon(atlas_img)
    path = os.path.join(ROOT, "src/main/resources/assets/penguinmod/icon.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    out.save(path)
    print("wrote", path)
    if "--check" in sys.argv:
        game_img = render("game")
        a = np.asarray(atlas_img).astype(float); g = np.asarray(game_img).astype(float)
        print("mean abs pixel difference atlas-vs-game-texture render: %.2f / 255" % np.abs(a - g).mean())
        side = Image.new("RGBA", (1024, 512), (60, 100, 130, 255)); side.alpha_composite(atlas_img, (0, 0)); side.alpha_composite(game_img, (512, 0))
        side.save("/home/claude/compare.png")

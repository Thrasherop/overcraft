"""How much of each hero, as drawn, is outside the box Minecraft tests shots against (PvP investigation, 2026-12-10).

    py tools/hero_silhouette.py <hero_models folder> <hero,hero,...>

Reads the local pack's models (never committed), poses each with its own stand and run clips, and draws its outline from the front and
the side on a 2 cm grid. For each: the share of the outline outside the box (you see it, a shot there misses) and the share of the
box with no body in it (a shot there hits air). The weapon isn't in these files, so it doesn't count.
"""
import json
import struct
import sys
from pathlib import Path

import numpy as np

CT = {5120: np.int8, 5121: np.uint8, 5122: np.int16, 5123: np.uint16, 5125: np.uint32, 5126: np.float32}
N = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}
GRID = 0.02


class Glb:
    def __init__(self, path):
        b = path.read_bytes()
        n = struct.unpack("<I", b[12:16])[0]
        self.j, self.b = json.loads(b[20:20 + n]), b[28 + n:]

    def acc(self, i):
        a = self.j["accessors"][i]
        v = self.j["bufferViews"][a["bufferView"]]
        t, k = CT[a["componentType"]], N[a["type"]]
        off, stride = v.get("byteOffset", 0) + a.get("byteOffset", 0), v.get("byteStride", 0)
        size = np.dtype(t).itemsize * k
        if stride and stride != size:
            raw = np.frombuffer(self.b, np.uint8, stride * (a["count"] - 1) + size, off)
            out = np.stack([raw[r * stride:r * stride + size] for r in range(a["count"])]).copy().view(t)
        else:
            out = np.frombuffer(self.b, t, a["count"] * k, off)
        out = out.reshape(-1, k)
        return out / np.iinfo(t).max if a.get("normalized") else out


def trs(t, q, s):
    x, y, z, w = q / np.linalg.norm(q)
    m = np.eye(4)
    m[:3, :3] = np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                          [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                          [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]]) * s
    m[:3, 3] = t
    return m


def pose(g, anim, at):
    local = {}
    for i, n in enumerate(g.j["nodes"]):
        local[i] = [np.array(n.get("translation", [0, 0, 0]), float), np.array(n.get("rotation", [0, 0, 0, 1]), float), np.array(n.get("scale", [1, 1, 1]), float)]
    for c in anim["channels"] if anim else []:
        s = anim["samplers"][c["sampler"]]
        k = {"translation": 0, "rotation": 1, "scale": 2}.get(c["target"]["path"])
        if k is None:
            continue
        times, vals = g.acc(s["input"])[:, 0], g.acc(s["output"])
        local[c["target"]["node"]][k] = vals[min(len(vals) - 1, int(np.searchsorted(times, at * times[-1])))].astype(float)
    parent = {c: i for i, n in enumerate(g.j["nodes"]) for c in n.get("children", [])}
    world = {}

    def w(i):
        if i not in world:
            world[i] = (w(parent[i]) if i in parent else np.eye(4)) @ trs(*local[i])
        return world[i]
    for i in local:
        w(i)
    return world


def mesh(g, world):
    skin = g.j["skins"][0]
    inv = g.acc(skin["inverseBindMatrices"]).reshape(-1, 4, 4).transpose(0, 2, 1)
    jm = np.stack([world[n] @ inv[k] for k, n in enumerate(skin["joints"])])
    tris = []
    for m in g.j["meshes"]:
        for p in m["primitives"]:
            a = p["attributes"]
            v = np.c_[g.acc(a["POSITION"]), np.ones(len(g.acc(a["POSITION"])))]
            joints, weights = g.acc(a["JOINTS_0"]).astype(int), g.acc(a["WEIGHTS_0"]).astype(float)
            weights = weights / np.maximum(weights.sum(1, keepdims=True), 1e-9)
            out = np.einsum("vk,vkij,vj->vi", weights, jm[joints], v)[:, :3]
            tris.append(out[g.acc(p["indices"])[:, 0].astype(int)].reshape(-1, 3, 3))
    return np.concatenate(tris)


def outline(tris, axis):
    """A 2 cm picture of the triangles: across (x or z) by up; every cell any triangle covers."""
    img = np.zeros((300, 200), bool)
    p = np.stack([tris[:, :, axis] / GRID + 100, tris[:, :, 1] / GRID + 50], -1)
    for a, b, c in p:
        n = int(max(np.abs(b - a).max(), np.abs(c - a).max(), np.abs(c - b).max())) + 2
        u, v = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, 1, n))
        keep = u + v <= 1
        q = (a + np.outer(u[keep], b - a) + np.outer(v[keep], c - a)).astype(int)
        ok = (q[:, 0] >= 0) & (q[:, 0] < 200) & (q[:, 1] >= 0) & (q[:, 1] < 300)
        img[q[ok, 1], q[ok, 0]] = True
    return img


def main():
    folder = Path(sys.argv[1])
    sizes = [(0.6, 1.8), (0.8, 1.9), (1.0, 2.0)]
    ys, xs = np.mgrid[0:300, 0:200]
    xs, ys = (xs - 100 + 0.5) * GRID, (ys - 50 + 0.5) * GRID
    boxes = [(np.abs(xs) <= bw / 2) & (ys >= 0) & (ys <= bh) for bw, bh in sizes]
    print(f"boxes {sizes} (m): share of the drawn outline outside each / share of each that's empty; outline width x top (m)")
    for hero in sys.argv[2].split(","):
        g = Glb(folder / f"{hero}.glb")
        anims = {a["name"]: a for a in g.j.get("animations", [])}
        row = []
        for want in ("idle", "run"):
            name = next((n for n in (want, want + "_forward", want + "_fwd", "stand", "walk") if n in anims), None)
            if name is None:
                row.append(f"{want}: -")
                continue
            for axis, view in ((0, "front"), (2, "side")):
                outs, empties, width, top = [], [], [], []
                for at in (0.1, 0.35, 0.6, 0.85):
                    img = outline(mesh(g, pose(g, anims[name], at)), axis)
                    outs.append([(img & ~box).sum() / img.sum() for box in boxes])
                    empties.append([(box & ~img).sum() / box.sum() for box in boxes])
                    cols = np.where(img.any(0))[0]
                    width.append((cols[-1] - cols[0] + 1) * GRID)
                    top.append((np.where(img.any(1))[0][-1] - 50 + 1) * GRID)
                both = " ".join(f"{o:.0%}/{e:.0%}" for o, e in zip(np.mean(outs, 0), np.mean(empties, 0)))
                row.append(f"{name} {view} {both} ({np.mean(width):.2f}x{np.mean(top):.2f})")
        print(f"{hero:12s}", " | ".join(row), flush=True)

if __name__ == "__main__":
    main()

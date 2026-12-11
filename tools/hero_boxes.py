"""Each hero's body as shots see it, from their own model (owner, 2026-12-10: "The hitbox should be based on the actual hero model, right?").

    py tools/hero_boxes.py <hero_models folder> <poses folder>     writes src/main/resources/overcraft/hero_boxes.json

The poses are the ones the game really draws, recorded in a dev client (DevPvp: "pvp poses start", "pvp poses <stance>.bin", with a bot
of every hero doing the same thing, "pvp all <stance>"). Not the model's clips on their own: the aim and the hips' turn are laid over
them, and Ana's plain idle clip stands the other way round from how she's drawn (found 2026-12-11, looking at the boxes with F3+B).
Cuts the body into slices SLICE m tall, and keeps for each the box the body fills, seen from the front and from the side: what's there at
least SHARE of the time, less the thinnest TRIM at each edge (a strand of hair, a ribbon, a finger). The head is what its head bone
carries, trimmed the same. Metres, feet at 0, x to the hero's left, z ahead. dev.overcraft.hero.HeroBoxes reads it. The models and the
recorded poses are never committed: only these measurements are.
"""
import struct
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from hero_silhouette import Glb, GRID  # noqa: E402

SLICE, SHARE, TRIM = 0.2, 0.3, 0.04
HEAD_PAD = 0.05  # ours: the head bone carries the face and skull; its hair, ears or hat are other bones
SAMPLES = 16  # of each recording, evenly apart
LEAST = 0.1  # ours: no part of a lying body thinner, or a shot along the ground misses it
GAP = 2  # cells: a lying body's parts further apart than this are boxes of their own
HALF = 100  # cells each way: 1.2 m


def recorded(path):
    """{model: [(scale, its joints' matrices)]}, as DevPvp writes them."""
    b, at, out = path.read_bytes(), 0, {}
    while at < len(b):
        n = struct.unpack(">H", b[at:at + 2])[0]
        name = b[at + 2:at + 2 + n].decode()
        scale, count = struct.unpack(">fi", b[at + 2 + n:at + 10 + n])
        at += 10 + n
        m = np.frombuffer(b, ">f4", count, at).reshape(-1, 4, 4).transpose(0, 2, 1).astype(float)
        at += 4 * count
        out.setdefault(name, []).append((scale, m))
    return out


def skinned(g, scale, jm):
    """Every triangle's corners, and the bone that carries the most of each."""
    out, bones = [], []
    for m in g.j["meshes"]:
        for p in m["primitives"]:
            a = p["attributes"]
            v = np.c_[g.acc(a["POSITION"]), np.ones(len(g.acc(a["POSITION"])))]
            j, w = g.acc(a["JOINTS_0"]).astype(int), g.acc(a["WEIGHTS_0"]).astype(float)
            w = w / np.maximum(w.sum(1, keepdims=True), 1e-9)
            at = np.einsum("vk,vkij,vj->vi", w, jm[j], v)[:, :3]
            i = g.acc(p["indices"])[:, 0].astype(int)
            out.append(at[i].reshape(-1, 3, 3) * scale)
            bones.append(j[np.arange(len(j)), w.argmax(1)][i].reshape(-1, 3)[:, 0])
    return np.concatenate(out), np.concatenate(bones)


def points(tris):
    """The triangles as points no more than a grid cell apart."""
    out = []
    edge = np.max([np.linalg.norm(tris[:, i] - tris[:, (i + 1) % 3], axis=1) for i in range(3)], 0)
    n = np.clip(np.ceil(edge / GRID).astype(int) + 1, 2, 60)
    for k in np.unique(n):
        u, v = np.meshgrid(np.linspace(0, 1, k), np.linspace(0, 1, k))
        keep = u + v <= 1 + 1e-9
        u, v, t = u[keep], v[keep], tris[n == k]
        out.append((t[:, None, 0] * (1 - u - v)[None, :, None] + t[:, None, 1] * u[None, :, None] + t[:, None, 2] * v[None, :, None]).reshape(-1, 3))
    return np.concatenate(out)


def picture(p, axis):
    """Up by across: the cells the points cover."""
    img = np.zeros((200, 2 * HALF), bool)
    c, r = np.floor(p[:, axis] / GRID).astype(int) + HALF, np.floor(p[:, 1] / GRID).astype(int)
    ok = (c >= 0) & (c < 2 * HALF) & (r >= 0) & (r < 200)
    img[r[ok], c[ok]] = True
    return img


def span(part):
    """The across-range that holds a slice's picture, its thinnest edges off; filled between the body's own edges."""
    n = part.sum(0).astype(float)
    if n.sum() == 0:
        return None
    cum = np.cumsum(n) / n.sum()
    lo, hi = int(np.searchsorted(cum, TRIM)), int(np.searchsorted(cum, 1 - TRIM))
    return (lo - HALF) * GRID, (hi + 1 - HALF) * GRID


def along(p):
    """Across by ahead, from above: how high the points in each cell reach (nothing: -1)."""
    img = np.full((2 * HALF, 2 * HALF), -1.0)
    x, z = np.floor(p[:, 0] / GRID).astype(int) + HALF, np.floor(p[:, 2] / GRID).astype(int) + HALF
    ok = (x >= 0) & (x < 2 * HALF) & (z >= 0) & (z < 2 * HALF)
    np.maximum.at(img, (x[ok], z[ok]), p[ok, 1])
    return img


def lying(plans):
    """
    A body on the ground, sliced from head to foot, not by height (a slab as long as the body hid the head inside it), and each slice by its
    separate parts: an arm flung out beside the head isn't a block from the one to the other.
    """
    plans = np.array(plans)
    there = np.mean(plans >= 0, 0) >= SHARE
    high = np.ma.median(np.ma.masked_less(plans, 0), 0).filled(0)
    boxes, cells = [], round(SLICE / GRID)
    used = np.where(there.sum(0) >= 3)[0]
    for c in range(used[0], used[-1] + 1, cells):
        e = min(c + cells, used[-1] + 1)
        row = np.where(there[:, c:e].any(1))[0]
        for part in np.split(row, np.where(np.diff(row) > GAP)[0] + 1):
            cellsof = there[part[0]:part[-1] + 1, c:e]
            if cellsof.sum() < 6:
                continue
            n = np.cumsum(cellsof.sum(1)) / cellsof.sum()
            lo, hi = part[0] + int(np.searchsorted(n, TRIM)), part[0] + int(np.searchsorted(n, 1 - TRIM))
            top = float(np.quantile(high[part[0]:part[-1] + 1, c:e][cellsof], 1 - TRIM))
            boxes.append([(lo - HALF) * GRID, 0, (c - HALF) * GRID, (hi + 1 - HALF) * GRID, max(top, LEAST), (e - HALF) * GRID])
    return boxes


def measure(g, poses, headbones, hidden=(), down=False):
    front, side, heads, plans = [], [], [], []
    for k in np.unique(np.linspace(0, len(poses) - 1, SAMPLES).astype(int)):
        tris, bone = skinned(g, *poses[k])
        tris, bone = tris[~np.isin(bone, hidden)], bone[~np.isin(bone, hidden)]
        p = points(tris)
        front.append(picture(p, 0))
        side.append(picture(p, 2))
        plans.append(along(p))
        h = points(tris[np.isin(bone, headbones)])
        a, b = picture(h, 0), picture(h, 2)
        up = np.cumsum(a.sum(1)) / max(1, a.sum())
        if span(a) and span(b):
            heads.append([span(a)[0], int(np.searchsorted(up, TRIM)) * GRID, span(b)[0], span(a)[1], (int(np.searchsorted(up, 1 - TRIM)) + 1) * GRID, span(b)[1]])
    keep = lambda pics: np.mean(pics, 0) >= SHARE
    f, s = keep(front), keep(side)
    rows = np.where((f.sum(1) >= 3) & (s.sum(1) >= 3))[0]
    top = (rows[-1] + 1) * GRID
    cells = round(SLICE / GRID)
    boxes = []
    for r in range(0, rows[-1] + 1, cells):
        x, z = span(f[r:r + cells]), span(s[r:r + cells])
        if x and z:
            boxes.append([x[0], r * GRID, z[0], x[1], min((r + cells) * GRID, top), z[1]])
    if down:
        boxes = lying(plans)
    # (the middle of where it was, not the whole of it: a head that travels 40 cm in a jump is still a head's size)
    head = np.median(heads, 0) + np.array([-1, -1, -1, 1, 1, 1]) * HEAD_PAD
    share = lambda pic, k: sum(pic[round(b[1] / GRID):round(b[4] / GRID), round(b[k] / GRID) + HALF:round(b[k + 3] / GRID) + HALF].sum() for b in boxes)
    area = lambda k: sum((b[4] - b[1]) * (b[k + 3] - b[k]) for b in boxes) / GRID ** 2
    fits = [1 - share(f, 0) / f.sum(), 1 - share(s, 2) / s.sum(), 1 - share(f, 0) / area(0), 1 - share(s, 2) / area(2)]
    r = lambda b: [round(float(v), 2) for v in b]
    return {"body": [r(b) for b in boxes], "head": r(head)}, fits, top


STANCES = ("stand", "ahead", "back", "left", "right", "crouch", "air", "down")


def one(job):
    path, hero, stance, frames = job
    g = Glb(path)
    head = [k for k, n in enumerate(g.j["skins"][0]["joints"]) if g.j["nodes"][n].get("name") == "Head"]
    # (Kiriko's kunai and paper, put away while she lies: HeroModelRenderer)
    props = [k for k, n in enumerate(g.j["skins"][0]["joints"]) if g.j["nodes"][n].get("name", "").startswith(("bone_006", "bone_008", "bone_30E", "bone_30F", "bone_3437"))] if hero == "kiriko" and stance == "down" else []
    shape, fits, top = measure(g, frames, head, props, stance == "down")
    h = shape["head"]
    if hero == "dva":
        del shape["head"]  # the pilot's, inside the mech: its crits keep their own rule (Headshot)
    return hero, stance, shape, (f"{hero:12s} {stance:6s} {len(frames):3d} top {top:.2f}  outside: front {fits[0]:4.0%} side {fits[1]:4.0%}  empty: {fits[2]:4.0%} {fits[3]:4.0%}"
                                 f"  head {h[3] - h[0]:.2f} x {h[4] - h[1]:.2f} x {h[5] - h[2]:.2f} at {h[1]:.2f} to {h[4]:.2f}, {(h[2] + h[5]) / 2:+.2f} ahead")


def main():
    folder, poses = Path(sys.argv[1]), Path(sys.argv[2])
    out = Path(__file__).parent.parent / "src/main/resources/overcraft/hero_boxes.json"
    jobs = [(folder / f"{hero}.glb", hero, stance, frames) for stance in STANCES for hero, frames in sorted(recorded(poses / f"{stance}.bin").items())
            if hero != "dva" or stance != "crouch"]  # (the mech doesn't crouch: HeroBody)
    table = {}
    with ProcessPoolExecutor(8) as pool:
        for hero, stance, shape, line in pool.map(one, jobs):
            table.setdefault(hero, {})[stance] = shape
            print(line, flush=True)
    nl, tab = chr(10), chr(9)
    rows = [f'{tab}"{k}": {{{nl}' + f",{nl}".join(f'{tab}{tab}"{s}": {json.dumps(v)}' for s, v in t.items()) + f"{nl}{tab}}}" for k, t in sorted(table.items())]
    out.write_text("{" + nl + f",{nl}".join(rows) + nl + "}" + nl, newline=nl)


if __name__ == "__main__":
    main()

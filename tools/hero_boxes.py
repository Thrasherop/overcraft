"""Each hero's body as shots see it, from their own model (owner, 2026-12-10: "The hitbox should be based on the actual hero model, right?").

    py tools/hero_boxes.py <hero_models folder> [hero,hero,...]     writes src/main/resources/overcraft/hero_boxes.json

Poses each model with its own stand, run and crouch clips (the local pack's, never committed: only these measurements are), cuts the
body into slices SLICE m tall, and keeps for each the box the body fills, seen from the front and from the side: what's there at least
SHARE of the clip, less the thinnest TRIM at each edge (a strand of hair, a ribbon, a finger). The head is what its head bone carries,
trimmed the same. Metres, feet at 0, x to the hero's left, z ahead. dev.overcraft.hero.HeroBoxes reads it.
"""
import json
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from hero_silhouette import Glb, pose, GRID  # noqa: E402

SLICE, SHARE, TRIM = 0.2, 0.3, 0.04
HEAD_PAD = 0.05  # ours: the head bone carries the face and skull; its hair, ears or hat are other bones
TIMES = (0.05, 0.2, 0.35, 0.5, 0.65, 0.8, 0.95)
HALF = 60  # cells each way: 1.2 m


def skinned(g, world):
    """Every triangle's corners, and how much of each corner the head bone carries."""
    skin = g.j["skins"][0]
    inv = g.acc(skin["inverseBindMatrices"]).reshape(-1, 4, 4).transpose(0, 2, 1)
    jm = np.stack([world[n] @ inv[k] for k, n in enumerate(skin["joints"])])
    out, bones = [], []
    for m in g.j["meshes"]:
        for p in m["primitives"]:
            a = p["attributes"]
            v = np.c_[g.acc(a["POSITION"]), np.ones(len(g.acc(a["POSITION"])))]
            j, w = g.acc(a["JOINTS_0"]).astype(int), g.acc(a["WEIGHTS_0"]).astype(float)
            w = w / np.maximum(w.sum(1, keepdims=True), 1e-9)
            at = np.einsum("vk,vkij,vj->vi", w, jm[j], v)[:, :3]
            i = g.acc(p["indices"])[:, 0].astype(int)
            out.append(at[i].reshape(-1, 3, 3))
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


def measure(g, anim, headbones):
    front, side, hf, hs = [], [], [], []
    for at in TIMES:
        tris, bone = skinned(g, pose(g, anim, at))
        p = points(tris)
        front.append(picture(p, 0))
        side.append(picture(p, 2))
        h = points(tris[np.isin(bone, headbones)])
        hf.append(picture(h, 0))
        hs.append(picture(h, 2))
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
    a, b = keep(hf), keep(hs)
    if not a.any() or not b.any():
        a, b = hf[0], hs[0]  # a head that never keeps still: the clip's start
    up = np.cumsum(a.sum(1)) / a.sum()
    x, z = span(a), span(b)
    head = [x[0] - HEAD_PAD, int(np.searchsorted(up, TRIM)) * GRID - HEAD_PAD, z[0] - HEAD_PAD, x[1] + HEAD_PAD, (int(np.searchsorted(up, 1 - TRIM)) + 1) * GRID + HEAD_PAD, z[1] + HEAD_PAD]
    share = lambda pic, k: sum(pic[round(b[1] / GRID):round(b[4] / GRID), round(b[k] / GRID) + HALF:round(b[k + 3] / GRID) + HALF].sum() for b in boxes)
    area = lambda k: sum((b[4] - b[1]) * (b[k + 3] - b[k]) for b in boxes) / GRID ** 2
    fits = [1 - share(f, 0) / f.sum(), 1 - share(s, 2) / s.sum(), 1 - share(f, 0) / area(0), 1 - share(s, 2) / area(2)]
    r = lambda b: [round(float(v), 2) for v in b]
    return {"body": [r(b) for b in boxes], "head": r(head)}, fits, top


# the clips each stance is drawn with (HeroAnimator), the first a model has; a stance with none is the stand's
STANCES = {
    "stand": ["idle"],
    "run": ["run", "skate_forward", "skate", "walk", "fly_forward"],
    "crouch": ["crouch_idle", "crouch", "crouch_walk", "crouch_tree"],
    "air": ["fall", "jump_apex", "jump", "jump_forward"],
}


def main():
    folder = Path(sys.argv[1])
    names = sys.argv[2].split(",")
    out = Path(__file__).parent.parent / "src/main/resources/overcraft/hero_boxes.json"
    table = json.loads(out.read_text()) if out.exists() else {}
    for hero in names:
        g = Glb(folder / f"{hero}.glb")
        anims = {a["name"]: a for a in g.j.get("animations", [])}
        joints = g.j["skins"][0]["joints"]
        head = [k for k, n in enumerate(joints) if g.j["nodes"][n].get("name") == "Head"]
        table[hero] = {}
        for stance, wants in STANCES.items():
            clip = next((w for w in wants if w in anims), None)
            if clip is None:
                continue
            if hero == "dva" and stance == "crouch":
                continue  # the mech doesn't crouch (HeroBody)
            table[hero][stance], fits, top = measure(g, anims[clip], head)
            h = table[hero][stance]["head"]
            if hero == "dva":
                del table[hero][stance]["head"]  # the pilot's, inside the mech: its crits keep their own rule (Headshot)
            print(f"{hero:12s} {stance:6s} {clip:14s} top {top:.2f}  outside: front {fits[0]:4.0%} side {fits[1]:4.0%}  empty: {fits[2]:4.0%} {fits[3]:4.0%}  head {h[3] - h[0]:.2f} x {h[4] - h[1]:.2f} x {h[5] - h[2]:.2f} at {h[1]:.2f} to {h[4]:.2f}, {(h[2] + h[5]) / 2:+.2f} ahead", flush=True)
    nl, tab = chr(10), chr(9)
    rows = [f'{tab}"{k}": {{{nl}' + f",{nl}".join(f'{tab}{tab}"{s}": {json.dumps(v)}' for s, v in t.items()) + f"{nl}{tab}}}" for k, t in sorted(table.items())]
    out.write_text("{" + nl + f",{nl}".join(rows) + nl + "}" + nl, newline=nl)


if __name__ == "__main__":
    main()

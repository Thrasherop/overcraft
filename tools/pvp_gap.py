"""Reads DevPvp's recordings (dev.py "pvp start" / "pvp stop"): how far the drawn enemy is behind the server's, and how many perfectly
aimed shots would hit at a given ping.   py tools/pvp_gap.py <recording.csv> ...

The recording has no ping (the server is in the same process). Ping is added by arithmetic: the shot is tested that much later than it
was here (half of it made what's drawn older, half the press later). Only sideways error counts: the target walks across the view.
"""
import bisect
import statistics
import sys

HALF = 0.3  # half of Minecraft's player box


def load(path):
    s, f, ct = [], [], []
    shots = hits = 0
    for line in open(path, encoding="utf8"):
        a = line.split()
        t = float(a[0])
        if a[1] == "S":
            s.append((t, *map(float, a[2:])))
        elif a[1] == "F":
            f.append((t, *map(float, a[2:])))
        elif a[1] == "CT":
            ct.append(t)
        shots += a[1] == "SHOT"
        hits += a[1] == "HIT"
    return s, f, ct, shots, hits


for path in sys.argv[1:]:
    s, f, ct, shots, hits = load(path)
    st = [r[0] for r in s]
    at = lambda t: s[min(bisect.bisect_left(st, t), len(s) - 1)]
    print(f"\n{path.split('/')[-1]}: real shots {shots}, hits {hits}; {len(f) / (f[-1][0] - f[0][0]) * 1000:.0f} fps")
    # the delay: the shift that best lines the drawn path up with the server's
    sample = [r for r in f[::5] if 1000 < r[0] < f[-1][0] - 500]
    interp = lambda t: next(((1 - k) * a[1] + k * b[1] for a, b, k in [(s[i - 1], s[i], (t - s[i - 1][0]) / (s[i][0] - s[i - 1][0]))]), 0) if 0 < (i := bisect.bisect_left(st, t)) < len(s) else None
    best = min(range(0, 260, 5), key=lambda d: statistics.mean(abs(r[1] - interp(r[0] - d)) for r in sample))
    print(f"  the drawn enemy is where the server had them {best} ms earlier")
    for ping in (0, 30, 60, 100, 150):
        off = {"now": [], "rewound to the drawn moment": []}
        for r in sample:
            press = ct[min(bisect.bisect_left(ct, r[0]), len(ct) - 1)]
            server = at(press + ping)
            off["now"].append(abs(server[1] - r[1]))
            # undone by the server's own history, one tick's rounding (the nearest of its ticks to what was drawn)
            i = bisect.bisect_left(st, r[0] - best)
            off["rewound to the drawn moment"].append(min(abs(s[k][1] - r[1]) for k in (i - 1, i) if 0 <= k < len(s)))
        print(f"  ping {ping:3d} ms: " + "; ".join(f"{k}: off {statistics.mean(v):.2f} m, {sum(x < HALF for x in v) / len(v):4.0%} hit" for k, v in off.items()))

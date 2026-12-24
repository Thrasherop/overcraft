"""Overcraft's sound balance (offline, text only): each sound event's correction in dB, from the sound maps' data gains.

Each map rule's layer gains are the game's net gain (Wwise volume + make-up gain up its containers, mixers and bus chain,
read from the banks: the "net" numbers in each rule's comment) plus an offset that brought the rule's family (a hero's own
sounds, the ones others hear, one hero's emotes; or, in lucio.txt, each rule) to full scale. So a family whose data is quiet
was pushed up as far as a loud one: Lúcio's songs +6 dB and the songs others hear +22 dB, Jetpack Cat's sounds others hear
+13, Mercy's +8, against Tracer's -1.5 / -3. This reads each rule's offset back (its first layer's gain less that layer's
net), and gives each event a cut of min(0, REFERENCE - offset): a rule pushed up past the reference goes back down to where
the data puts it against the rest; one already louder in the data than the reference stays as built (the pack can't be
made louder at play, and its loudest sounds sit at full scale). The reference is the median offset of the heroes' ability
rules. Kiriko's own map and the match music have no data gains
(hand-set): no cut.

    py tools/sound_balance.py            writes src/main/resources/assets/overcraft/sound_balance.json and prints a summary
"""
import json
import re
import statistics
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MAPS = ROOT / "tools" / "soundmaps"
OUT = ROOT / "src" / "main" / "resources" / "assets" / "overcraft" / "sound_balance.json"

# lucio.txt (the first map, before nets were written per layer): each rule's offset as its comments give it
LUCIO = {
    "lucio.amp.fire": -15, "lucio.amp.fire_3p": -15, "lucio.amp.hit": 9, "lucio.amp.reload": 10, "lucio.amp.reload_3p": 20,
    "lucio.soundwave": -3, "lucio.soundwave_3p": 7, "lucio.crossfade.heal": 6, "lucio.crossfade.speed": 6,
    "lucio.song.heal": 6, "lucio.song.speed": 6, "lucio.song.heal_3p": 22, "lucio.song.speed_3p": 22,
    "lucio.wallride.start": 20, "lucio.wallride.end": 28, "lucio.barrier.cast": 10, "lucio.barrier.cast_3p": 10,
    "lucio.barrier.slam": 5, "lucio.song.scratch_3p": 22,
}
# Lúcio's family offset, as the later maps set one: his loudest single layer (the Sonic Amplifier's thump, net +8) to
# -1 dBFS. His rules pushed past it come down to it (the songs 15 dB, the songs others hear 31).
LUCIO_FAMILY = -9
# The wall ride sits under his music (owner, 2026-10-27: "the skate sound effects are WAY too loud. They should be
# background; quieter than the music"): its rules take the own songs' cut.
WALLRIDE = ("lucio.wallride", "lucio.wallride_3p", "lucio.wallride.start", "lucio.wallride.end")

NUM = r"([+-]?\d+(?:\.\d+)?)"


def first_layer(rule):
    """(letter or name of the first layer, its gain in dB) of '@event = src[*pitch][@delay][:gain] + ...'."""
    body = rule.split("=", 1)[1].strip()
    first = body.split(" + ")[0].strip()
    m = re.match(r"([^*@:\s]+)(?:\*[\d.]+)?(?:@[\d.]+)?(?::" + NUM + ")?", first)
    if not m:
        return None, 0.0  # an empty rule (no layers left)
    return m.group(1), float(m.group(2) or 0)


def layer_net(comment, letter):
    """The data's net gain of layer {letter} in a rule's comment, or None."""
    text = " ".join(line.lstrip("#").strip() for line in comment)
    # "Layers: a 9058 ... net -2; b ..." (the ability maps)
    m = re.search(r"(?:^|[:;]\s*)" + re.escape(letter) + r"\s[^;]*?\bnet\s+" + NUM, text)
    if m:
        return float(m.group(1))
    # "Net gains (...): a -17.5, b -14.5" (the emote map)
    m = re.search(r"Net gains[^:]*:\s*(.*?)(?:;|$)", text)
    if m:
        m2 = re.search(r"(?:^|,\s*)" + re.escape(letter) + r"\s+" + NUM, m.group(1))
        if m2:
            return float(m2.group(1))
    return None


def offsets():
    """{event: (map, offset dB or None)} for every rule of every map."""
    out = {}
    for path in sorted(MAPS.glob("*.txt")):
        comment = []
        for line in path.read_text(encoding="utf-8").splitlines():
            if line.startswith("@"):
                event = line[1:].split("=", 1)[0].strip()
                if path.name == "lucio.txt":
                    out[event] = (path.name, LUCIO.get(event))
                elif path.name == "kiriko.txt":
                    out[event] = (path.name, None)
                else:
                    name, gain = first_layer(line)
                    if name is None:
                        out[event] = (path.name, None)
                        comment = []
                        continue
                    letter = name.rsplit(".", 1)[-1] if "." in name else name
                    net = layer_net(comment, letter)
                    out[event] = (path.name, None if net is None else gain - net)
                comment = []
            elif line.startswith("#"):
                comment.append(line)
            elif line.strip() and not line.startswith("@"):
                comment = []
    return out


def main(argv):
    rules = offsets()
    known = [o for _, o in rules.values() if o is not None]
    # the reference: the middle of the heroes' ability sounds (the emote map's 452 rules, one offset a hero, left out of it so
    # they don't outvote the abilities)
    reference = statistics.median(o for m, o in rules.values() if o is not None and m != "emotes.txt")
    cuts = {}
    for event, (m, off) in sorted(rules.items()):
        if off is None:
            continue
        cut = 0.0
        if m == "lucio.txt":
            cut = min(0.0, LUCIO_FAMILY - off)
            off = min(off, LUCIO_FAMILY)
        cut += min(0.0, reference - off)
        if cut < 0:
            cuts[event] = round(cut, 1)
    for event in WALLRIDE:
        cuts[event] = cuts["lucio.song.heal"]
    OUT.write_text(json.dumps({"reference_offset_db": reference, "cuts_db": cuts}, indent=1) + "\n", encoding="utf-8")
    by_map = {}
    for event, (m, off) in rules.items():
        by_map.setdefault(m, []).append(off)
    print(f"{len(rules)} rules, {len(known)} with an offset read; reference (median offset) {reference:+.1f} dB; {len(cuts)} cut")
    for m, offs in sorted(by_map.items()):
        got = [o for o in offs if o is not None]
        print(f"  {m}: {len(offs)} rules, {len(got)} read" + (f", offsets {min(got):+.1f} .. {max(got):+.1f}" if got else ""))
    for event in ["lucio.song.heal", "lucio.song.speed", "lucio.wallride", "lucio.soundwave", "lucio.song.heal_3p", "lucio.amp.fire", "tracer.pistol.fire", "jetpack_cat.paw.fire_3p",
                  "mercy.staff.heal" ]:
        if event in rules:
            print(f"  {event}: offset {rules[event][1]}, cut {cuts.get(event, 0)}")


if __name__ == "__main__":
    main(sys.argv[1:])

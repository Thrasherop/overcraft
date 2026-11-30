"""Reads a hero's emotes from the game data (offline, read-only; Overwatch must be closed) and writes what the mod
needs to play their props: src/main/resources/assets/overcraft/emotes/<hero>.json. techniques/emotes/emote_reproduction.md says why and how.

    <research venv python> tools/emote_data.py <hero> <DataTool output dir> <hero model .owmdl> [<hero .glb>]

<hero .glb> defaults to the pack's (local-assets/pack/assets/overcraft/hero_models/<hero>.glb). The emote unlocks are
found by name in DataTool's unlock list (UNLOCKS below).

Runs under the research environment's Python (pythonnet + TankLib: E:\\Overwatch Archive\\research\\kiriko-anim\\venv),
since each clip's animation effect is read through TankLib. Blender reads the models' hardpoint tables.

What it writes, per emote (named as tools/owm_survey.py names them: emote_<slug>_<n>, n in path order):
- the windows in which a clip puts the hero's own weapon away ("stow", Mercy's blaster "stowBlaster": EntityControls on
  the weapon's slot with no clip, WEAPON_SLOTS), the weapon's own clips it plays ("weaponClips": a control on its slot
  with a clip) and, for any other control that names a clip, that clip on the entity it spawned;
- each clip's sounds and voice lines ("events"): each Sound component of its animation effect (a 02C, when it starts in
  the clip and how long it's held: 0 a one-shot; Killer Beam's whoosh 4.33 s in) and each VoiceStimulus (an 078 and
  when: Killer Beam's "Killer Beam! ...or whatever" 2.53 s in). The mod plays them as <hero>.emote.s<id> and
  <hero>.emote.v<id> (tools/soundmaps/emotes.txt);
- each clip's game id and length, and the spawns in its animation effect (08F): a model or an entity, the hardpoint
  it hangs on (03C id), when it shows (start, duration in the clip) and the prop's own clip if the effect names one;
  an entity's model is resolved from its definition, and a projectile entity (STUProjectileVisualComponent) is
  marked to fall when its window ends (Mic Drop);
- a clip is hers when at least 80% of the bones it animates are her skeleton's (her clips: 91-100%; the fox's, the
  cat's, the umbrella's, the pod's, the whirlwind's: 8-62%), else it is a prop's ("skeleton": "prop");
- an entity spawn that names no clip of its own takes the prop clip in the emote's folder that lasts as long as the
  window (the fox: spawn 0.767 + 3.733 s, clip E921 3.733 s; "clipStart" 0.767, when in her clip it begins) or as her
  whole clip, running with it (the pod: spawn 0.067 + 4.333 s, clip 19C45 4.4 s, her clip 4.4 s; "clipStart" 0).
  This pairing is the data's lengths agreeing, not a field (techniques/emotes/kiriko_emotes.md, open);
- each clip's GeoSetFlags timeline ("geosets"), from the emote's blend tree set (unlock 0A5 -> m_emoteBlendTreeSet
  021 -> STUAnimGameData_PoseData, one per clip by m_animationID): masks sampled evenly over the clip (at most 45), a
  bit set hiding that geoset of her model. Kneeling's first clip goes 1 -> 3 -> 7 as she puts her ofuda, Suzu and
  kunai away; Laugh is 7 (her kunai, else in her mouth);
- "pieceGeosets": which geoset bit each of her stowed weapon pieces in our .glb is. Her model's submeshes each carry
  one geoset bit (SubmeshDescriptor.m_40: 1, 2, 4 ... 128); a .glb mesh is matched to the geoset with the most
  vertices not above its own (the export splits vertices along seams, never merges them): Kiriko's ofuda (372 vertices
  in the .glb) is geoset 1 (200), the Suzu (1371) 2 (1054), the three kunai (7458) 4 (6779). Only these stowed pieces
  are hidden by the masks: bit 8, set only in Pod Pet and Friendly Kitty, is her body's geoset, which can't be what
  it means there;
- the hardpoint table: each hardpoint id used, its bone and offset, from the hero's model. One her model doesn't
  define (Kiriko's has no 000A / 000B, Overwatch's standard weapon hardpoints: not in her model's own hardpoint list
  either, read through TankLib) hangs on the bone another model puts it on, with no offset ("borrowed"): Lucio's
  000A is Weapon_R turned 180 degrees about X, and on her that turn held the Skateboard's bubble tea upside down, its
  straw never nearer her mouth than 0.55 m; on the bone itself the straw reaches 3 cm from her mouth 7.27 s into the
  ride (her sip) and the cup stays upright (tools/emote_contacts.py; techniques/emotes/kiriko_emotes.md).
"""
import json
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
# DataTool's unlock list (list-unlocks, JSON) for every hero: names the emote unlocks
UNLOCKS = Path("E:/Overwatch Archive/research/kiriko-anim/unlocks/unlocks_all_heroes.json")
# a stowed piece: small and parked at the model's origin (HeroModelRenderer.isProp's PROP_SIZE and STOWED_RADIUS)
PROP_SIZE, STOWED_RADIUS = 0.6, 0.3
RESEARCH = Path(r"E:\Overwatch Archive\research\kiriko-anim\scripts")
BLENDER = Path(r"C:\Program Files\Blender Foundation\Blender 5.2\blender.exe")

HARDPOINTS_PY = r'''
import sys, json, addon_utils, importlib
from mathutils import Quaternion, Vector, Matrix, Euler
addon_utils.enable("bl_ext.user_default.io_scene_owm", default_set=True)
r = importlib.import_module("bl_ext.user_default.io_scene_owm.readers.OWModelReader")
def q(t):
    t = list(t)
    return Euler(t).to_quaternion() if len(t) == 3 else Quaternion((t[3], t[0], t[1], t[2]))
out = {}
for p in sys.argv[sys.argv.index("--") + 1:]:
    try:
        m = r.read(p)
    except Exception:
        continue
    if not m or not m.refPoseBones:
        continue
    bones = m.refPoseBones
    by = {b.name: b for b in bones}
    cache = {}
    def world(name):
        if name in cache: return cache[name]
        b = by[name]
        M = Matrix.Translation(Vector(b.pos)) @ q(b.rot).to_matrix().to_4x4()
        par = b.parent
        if isinstance(par, int) and 0 <= par < len(bones) and bones[par].name != name:
            M = world(bones[par].name) @ M
        cache[name] = M
        return M
    for e in m.empties:
        hid = e.name.replace("hardpoint_", "").upper()
        if e.hardpoint not in by or hid in out.get(p, {}):
            continue
        H = Matrix.Translation(Vector(e.position)) @ q(e.rotation).to_matrix().to_4x4()
        rel = world(e.hardpoint).inverted() @ H
        t = rel.to_translation(); rq = rel.to_quaternion()
        out.setdefault(p, {})[hid] = {"bone": e.hardpoint, "t": [round(x, 4) for x in t],
                                      "q": [round(rq.x, 4), round(rq.y, 4), round(rq.z, 4), round(rq.w, 4)]}
print("HPJSON " + json.dumps(out))
'''


# Hardpoints no extracted model defines, inferred from the emote clips, per hero (labelled; replace when the data
# shows them).
INFERRED = {
    "kiriko": {
        # Rainy Stroll's umbrella: the only prop bone her clip keeps at her right hand (about 0.13 m from the wrist)
        # while the umbrella shows; its own clip holds the handle at its origin with the shaft along +Y
        "02A9": {"bone": "bone_2BAE", "t": [0, 0, 0], "q": [0, 0, 0, 1],
                 "inferred": "the prop bone her Rainy Stroll clip keeps at her right hand"},
    },
}


# Standard hardpoints a hero's own models don't define, hung on the bone another hero's model puts them on, no offset
# (as "borrowed" above), when no model in the hero's own extraction has them. Juno's has no 000A / 000B (Cheer Routine's
# pom-poms, Mic Drop's mic) but has their bones: Brigitte's skin model 10C10 puts 000A on Weapon_R and 000B on Weapon_L
# (emotes/brigitte.json); checked by contact (techniques/emotes/juno_emotes.md)
BORROWED = {
    "juno": {
        "000A": {"bone": "Weapon_R", "t": [0, 0, 0], "q": [0, 0, 0, 1],
                 "borrowed": "Brigitte's 10C10 hangs it on this bone (her model has no 000A; its offset not taken)"},
        "000B": {"bone": "Weapon_L", "t": [0, 0, 0], "q": [0, 0, 0, 1],
                 "borrowed": "Brigitte's 10C10 hangs it on this bone (her model has no 000B; its offset not taken)"},
    },
}


# The EntityControl chunk (ECEC) is read from the effect's raw bytes: TankLib 2.25's structure predates a field, so what
# it calls the "action" byte is the low byte of the control's identifier (Lúcio's "204" was his weapon slot 12CC). The raw
# chunk (0x40 bytes): 0x00 the clip (006), 0x08 a second GUID, 0x10 the identifier (01C: the hero's child-entity slot it
# controls), 0x20 the action in the low 16 bits: 1 with no clip = that entity put away over the window, 4 with a clip =
# it stays out and plays the clip (research\mercy\emote_weapons.md, 2026-10-28; techniques/emotes/mercy_emotes.md).
PUT_AWAY, PLAY = 1, 4
# each hero's weapon slots (the hero entity's STUChildEntityDefinition, m_49F782CE: H) -> the emote data key of its
# stow windows, its name in "weaponClips" and the clip map naming its clips (a clip it plays must be exported into it)
WEAPON_SLOTS = {
    "lucio": {"12CC": ("stow", "amplifier", "lucio_weapon.txt")},
    "mercy": {"12A5": ("stow", "staff", "mercy_staff.txt"), "206C": ("stowBlaster", "blaster", "mercy_blaster.txt")},
    # Ana's rifle 159C hangs in slot 1EC3 on 00C9 (her hero entity 1424's children: research/ana/work/ents_ana_out.txt)
    "ana": {"1EC3": ("stow", "rifle", "ana_rifle.txt")},
    # Sombra's Machine Pistol 1221 hangs in slot 209F on 000A (research/sombra/work/assets.md: "slot var 209F"); her
    # emotes put it away there (EMOTE_CONTROLS=1: 28 action-1 controls on 209F, no clip played on it)
    "sombra": {"209F": ("stow", "pistol", "sombra_weapon.txt")},
    # Brigitte's hero entity 1B1B (research/brigitte/work/ents_brigitte_out.txt): the flail 2282 in slot 3572 on 000A, the
    # hand shield 24C5 in 3816 on 000B, the folded shield 1B25 in 339E on 01D8 (no emote touches it), and the flail's
    # seated head 2378 in 33C0 on the handle's 0254. EMOTE_CONTROLS=1: 3572 put away 20 times and 5265 played (Cheer);
    # 3816 put away 14 times, 52F0 (Cheer) and 5108 (Recalibrate) played; 33C0 plays 525F (Cheer)
    "brigitte": {"3572": ("stow", "flail", "brigitte_flail.txt"), "3816": ("stowShield", "shield", "brigitte_shield.txt"),
                 "33C0": ("stowHead", "head", "brigitte_flail_head.txt")},
    # Juno's Mediblaster is a geoset of her body, but the cell on its hardpoint 01B5 is an entity in slot E709 (5ADB, model
    # 167A9: research/juno/work/assets.md). EMOTE_CONTROLS=1: E709 put away 35 times, each window the one in which the
    # clip's GeoSetFlags set mask 1 (Heart Wave 0.07-2.7 s against the mask's 0.1-2.7; Game Start 0.97-3.33 against
    # 1.0-3.3), and over the whole of Listen Up, Mic Drop and Salty (the shared carrier 18537). Her gun geoset follows these
    # windows where a clip has no mask (Listen Up, Salty): BODY_WEAPON_STOW. DA1A (child 3024, effect 2B1E) is put away
    # 30 times but not in Heart Wave, Mic Drop or the shared ones: not the pod (Mic Drop's mask 7 hides it), not read
    "juno": {"E709": ("stow", "mediblaster", "juno.txt")},
    # Sojourn's Railgun 2D20 hangs in slot 4E30 on 00C9 (research/sojourn/work/assets.md: "var 4E30"). EMOTE_CONTROLS=1: put
    # away (action 1) in Triumph, Heroic, Handstand Push-ups, Wobble and the shared Mic Drop / 178AD; clips played on it
    # (action 4) in Confidence (8F4B), Standing By (7DD9, 7DDB, 7DDA) and Weapons Check (9546): sojourn_weapon.txt
    "sojourn": {"4E30": ("stow", "railgun", "sojourn_weapon.txt")},
    # Sigma's hand spheres 31A7 (model 106B4, the classic skin's D7DD) hang in slot 54CE on 000A (research/sigma/work/
    # ents_sigma_out.txt: hero entity 2AB1's child 31A7 "var 54CE"). EMOTE_CONTROLS=1: put away (action 1) in Dans, Magic
    # Pumpkins, Applause, Inconsequential, Laugh, Maestro, Stepping Stones, Constellation's 2.0-5.9 s and the shared Listen Up /
    # Mic Drop / Salty layer; clips played on it (action 4) in Heroic (7459), Observations (72F1), Relaxation (7365, 7367,
    # 7366) and Constellation (CBE3): sigma_weapon.txt (techniques/emotes/sigma_emotes.md)
    "sigma": {"54CE": ("stow", "spheres", "sigma_weapon.txt")},
    # Pharah's Rocket Launcher 003B (model F131) hangs in slot 1B9F on 000A (research/pharah/work/ents_pharah_out.txt: hero entity
    # 0032's child 3B.003 "hp A.03C var 1B9F"; tools/reference/pharah-map.md): pharah_weapon.txt
    "pharah": {"1B9F": ("stow", "launcher", "pharah_weapon.txt")},
    # Tracer's two Pulse Pistols, entity 0017 (model DA61) twice: slot 1B9B on 000A and slot 1B9C on 000B
    # (research/tracer/work/ents_tracer_out.txt: hero entity children "17.003 hp A.03C var 1B9B" / "hp B.03C var 1B9C";
    # work_kit/kit_tracer_weapon.md): tracer_weapon.txt. The 000B one's windows go under "stowLeft" (EmoteData's second-weapon keys)
    "tracer": {"1B9B": ("stow", "pistol", "tracer_weapon.txt"), "1B9C": ("stowLeft", "pistolLeft", "tracer_weapon.txt")},
    # Cassidy's Peacekeeper, entity 02A6 (model 0915, the classic skin's EECF) in slot 1901 on 000A (research/cassidy/work/
    # ents_cassidy_out.txt: hero entity 02A3's child "2A6.003 hp A.03C var 1901.01C"): cassidy_weapon.txt
    "cassidy": {"1901": ("stow", "revolver", "cassidy_weapon.txt")},
    # Junkrat's Frag Launcher, entity 0452 (model 1283, the classic skin's 1022D) in slot 193F on 000A (research/junkrat/work/
    # ents_junkrat_out.txt: hero entity 0380's child "452.003 hp A.03C var 193F.01C"): junkrat_weapon.txt
    # and his Concussion Mine in the left hand, entity 04E8 (model 1445, the skin's 10095) in slot 1DB2 on 000B (child "4E8.003 hp B.03C
    # var 1DB2.01C"; put away in 14 controls, never played): junkrat_mine.txt, under "stowLeft" (EmoteData's second-weapon keys)
    "junkrat": {"193F": ("stow", "launcher", "junkrat_weapon.txt"), "1DB2": ("stowLeft", "mine", "junkrat_mine.txt")},
    # Ashe's The Viper, entity 2523 (model 7B28, the classic skin's 1079F) in slot 4082 on 00C9 (research/ashe/work/ents_ashe_out.txt:
    # hero entity 251C's child "2523.003 hp C9.03C var 4082.01C"): ashe_viper.txt. Her Coach Gun 2560 (slot 40C1) and the Dynamite in
    # her hand 2B66 (slot 41F4) are both on 000B: the Coach Gun's windows go under "stowLeft" (EmoteData's second-weapon keys)
    "ashe": {"4082": ("stow", "viper", "ashe_viper.txt"), "40C1": ("stowLeft", "coach_gun", "ashe_coach_gun.txt")},
    # Torbjorn's Rivet Gun, entity 0147 (model 091B, the classic skin's DB4F) in slot 1D35 on 000A, and his Forge Hammer, entity 01BC
    # (model 0A2A, the skin's EED9) in slot 12A4 on 000A and slot 1DAD on 0010 (research/torbjorn/work/ents_torbjorn_out.txt: hero entity
    # 28B6's children "147.003 hp A.03C var 1D35.01C", "1BC.003 hp A.03C var 12A4.01C", "1BC.003 hp 10.03C var 1DAD.01C"; the hammer
    # graph 168C #73 spawns 01BC on 000A in var 12A4): torbjorn_weapon.txt; the hammer's in-hand slot 12A4 under "stowLeft"
    # (EmoteData's second-weapon keys; it is in his right hand, not the left)
    "torbjorn": {"1D35": ("stow", "rivet gun", "torbjorn_weapon.txt"), "12A4": ("stowLeft", "hammer", "torbjorn_hammer.txt")},
    # Widowmaker's Widow's Kiss, entity 002A (model 01D4, the classic skin's E003) in slot 12BB on 000A (research/widowmaker/work_assets/
    # ents_widowmaker_out.txt: hero entity 001C's child "2A.003 hp A.03C var 12BB.01C"; its own child 13F6, model 306C / skin F64A, on the
    # gun's hardpoint 0068 in var 1AFF): widowmaker_kiss.txt
    "widowmaker": {"12BB": ("stow", "kiss", "widowmaker_kiss.txt")},
}
# a hero whose weapon geosets follow the stow windows where a clip has no GeoSetFlags: the mask bits that do (Juno's
# Mediblaster, mask bit 1; her pod has no slot the emotes put away, so it stays where the data says nothing)
BODY_WEAPON_STOW = {"juno": [1]}

# how each emote sound plays, decoded from its Wwise events (research/emote-sounds/sounds.json, written with
# tools/soundmaps/emotes.txt): copied onto each sound event as "loop" (restarted every so many seconds while held),
# "cut" (stopped after so many seconds by its own event), "chance" / "nth" (sounds only some plays), "audience" (own:
# only the emoting player hears it, their 2D copy; others: everyone else, the 3D twin) and "fade" (seconds it fades out
# when stopped)
EMOTE_SOUNDS = Path("E:/Overwatch Archive/research/emote-sounds/sounds.json")
# sounds that duplicate another at the same moment: Dance Party's music plays on two buses at once (49D9 and 4A52) and
# its intro hit twice (49DA and B1B9, the second adding only a duck state); one of each plays (sounds.json notes: M)
DUPLICATES = {"lucio": {"4A52", "B1B9"},
              # Maestro's music twice, the same file on two mixers at once (60D4 and 610B): the louder kept
              "sigma": {"60D4"}}

# heroes whose weapon is an entity of its own, put away by the emotes' stow windows (EntityControls on its slot: WEAPON_SLOTS): their pieces
# take their geosets one for one from the model's submeshes
STOWS = {"lucio": True, "mercy": True, "ana": True, "sombra": True, "brigitte": True, "sojourn": True, "sigma": True}
# heroes with no weapon pieces in their body .glb: their geosets are body variants (Pharah: geoset 1 her bare head and visor-up
# look, geoset 2 her helmet, the submeshes 7-13 all 1.5-1.8 m up), so no mask or stow may hide them; her launcher is its own
# entity (WEAPON_SLOTS), put away with the stow windows
NO_PIECES = {"pharah", "tracer", "cassidy", "junkrat", "ashe", "torbjorn", "widowmaker", "moira"}  # Moira: no weapon at all (her hands are the weapon: entity 1C46's children are the hand glows 2001 / 201F, research/moira/work/ents_moira_out.txt); Widowmaker: Widow's Kiss is an entity; Ashe: The Viper and the Coach Gun are entities; Tracer: her pistols are entities, no submesh of her body .glb sits stowed at the origin; Cassidy's Peacekeeper and Junkrat's launcher too

# props that are children of the hero entity itself, by slot (STUChildEntityDefinition of the hero entity: H), shown by an
# EntityControl that plays a clip on them (action 4) over its window: slot -> (model, hardpoint). Ana's (her hero entity
# 1424's children, research/ana/work/ents_ana_out.txt / assets.md): the teacup 1611 (model 372A) on 00C9, the teabag
# 1610 (373A) on 000B, the saucer 1609 (3730) on 00A5. Tea Time plays 3D76 on the teacup and 3D77 on the teabag,
# Protector 3D0F on the saucer
# the blend tree of a hero's gallery preview idle, which an emote set used as the preview set also holds (Ana's Heroic)
PREVIEW_TREE = "5C6"
# the shared emotes' tree (Listen Up, Salty, Mic Drop) whose clip #3 puts the hero's weapon away over the whole emote
CARRIER_TREE = "58F"

# heroes whose weapons are geosets of their own body model, not entities or parked props: bit -> what it is. Juno's
# model 0159.118 (research/juno/work/assets.md, models_summary.txt: H by the vertex counts): 2 the torpedo pod (3572
# vertices, exactly the preview pod 16686's mesh), 4 the Mediblaster (6304 + 85 + 40 at the first LOD, the preview gun
# 167A8's submeshes); 1 her body, 8 and 16 meshes her third-person look doesn't draw
# The value is the bit of the emotes' GeoSetFlags mask that hides it, which for her is not the geoset's own bit (her body
# is geoset 1, and 1 is the mask most of her emotes set: read as the geoset it would hide her body). Mask 1 is the
# Mediblaster: Cheer Routine sets it 0.1 s in and from 0.37 s she holds a pom-pom on 000A, the hand the gun's bone (37DC)
# stays at, 0.13 m from Wrist_R (techniques/emotes/juno_emotes.md). The masks only ever read 0, 1, 3, 7, nested as
# Kiriko's 1 -> 3 -> 7 are; 2 is taken as the pod, 4 as geoset 8 (her first-person arms, not drawn in third person): M
# Illari (open, 2026-11-14): her Solar Rifle is in her body model 117.118 too (submeshes 7 / 8 / 15 / 16, the ones her 3P and 1P looks
# both draw: 9704 + 125 + 32 + 6 vertices, 1.3 m along the weapon bone at the origin, so not a parked piece), and her masks read 0, 1, 3,
# 7 as Juno's do; but the model's first-LOD descriptors list only two submeshes (both geoset 4), so the rifle's bit isn't matched here
# and she has no entry yet: pieceGeosets stays empty until it is read (model_data.md geosets)
BODY_WEAPON_GEOSETS = {"juno": {4: 1, 2: 2}}

CHILD_PROPS = {"ana": {"1F90": ("372A", "00C9"), "1F8F": ("373A", "000B"), "1F66": ("3730", "00A5")}}

# DataTool's folder for a hero whose name isn't our id capitalised
HERO_FOLDERS = {"lucio": "Lúcio", "jetpack_cat": "Jetpack Cat", "dva": "D.Va", "torbjorn": "Torbjörn"}
# weapon clips the data plays that the weapon's clip map lacks: all listed before the run stops (nothing is written)
MISSING_WEAPON_CLIPS = []


def plain(name):
    """A name without its accents, lower case ("Lúcio" -> "lucio")."""
    import unicodedata
    return "".join(c for c in unicodedata.normalize("NFKD", name) if not unicodedata.combining(c)).lower()


def slug(name):
    return "".join(c if c.isalnum() else "_" for c in name.lower()).strip("_")


def hardpoints(models):
    """{model path: {hardpoint id: {bone, t, q}}} read by Blender (offsets in the bone's own space)."""
    script = ROOT / "build" / "emote_hardpoints.py"
    script.parent.mkdir(exist_ok=True)
    script.write_text(HARDPOINTS_PY, encoding="utf8")
    found = {}
    for i in range(0, len(models), 40):
        r = subprocess.run([str(BLENDER), "--background", "--factory-startup", "--python", str(script), "--"]
                           + [str(m) for m in models[i:i + 40]], capture_output=True, text=True)
        for line in r.stdout.splitlines():
            if line.startswith("HPJSON "):
                found.update(json.loads(line[7:]))
    return found


def glb_meshes(path):
    """The .glb's meshes: name -> (vertex count, bounding size, centre's distance from the origin)."""
    import struct
    data = path.read_bytes()
    n = struct.unpack_from("<I", data, 12)[0]
    doc = json.loads(data[20:20 + n])
    out = {}
    for mesh in doc["meshes"]:
        count, lo, hi = 0, [1e9] * 3, [-1e9] * 3
        for prim in mesh["primitives"]:
            a = doc["accessors"][prim["attributes"]["POSITION"]]
            count += a["count"]
            lo = [min(x, y) for x, y in zip(lo, a["min"])]
            hi = [max(x, y) for x, y in zip(hi, a["max"])]
        size = sum((y - x) ** 2 for x, y in zip(lo, hi)) ** 0.5
        centre = sum(((x + y) / 2) ** 2 for x, y in zip(lo, hi)) ** 0.5
        out[mesh["name"]] = (count, size, centre)
    return out


def main():
    hero, source, hero_model = sys.argv[1].lower(), Path(sys.argv[2]), Path(sys.argv[3])
    hero_glb = Path(sys.argv[4]) if len(sys.argv) > 4 else ROOT / "local-assets" / "pack" / "assets" / "overcraft" / "hero_models" / f"{hero}.glb"
    sys.path.insert(0, str(RESEARCH))
    import owinit as o  # stops if Overwatch or Battle.net runs
    import System
    import TankLib
    import DataTool

    def guid(text, typ):
        return o.guid(int(text, 16), typ)

    def chunks_of(fx):
        s = o.TH.OpenFile(System.UInt64(o.u64(fx)))
        return [c for c in TankLib.teChunkedData(s).Chunks if c is not None]

    def get(obj, name):
        t = obj.GetType()
        f = t.GetField(name)
        return f.GetValue(obj) if f is not None else t.GetProperty(name).GetValue(obj)

    def gid(v):
        return None if v is None or int(o.u64(v)) == 0 else "%X" % (int(o.u64(v)) & 0xFFFFFFFFFFFF)

    def entity(eid):
        """An entity definition's model, and whether it flies off as a projectile."""
        data = json.dumps(o.instances(guid(eid, 0x003)))
        model = re.search(r'"m_model": "0*([0-9A-F]+)\.00C"', data)
        # a ragdoll (STURagdollConfig) falls by physics once spawned too: Make it Rain's bills 5E1F (162CA), spawned for 0.067 s
        # off her hands (techniques/emotes/dva_emotes.md)
        # Pharah (2026-11-11): only a blink of a window releases a ragdoll (the bills' 0.067 s); one held on its hardpoint for its
        # window stays there (her Rocket Guitar's launcher 1588, a ragdoll with no projectile, on Weapon_L for the whole 7.83 s
        # loop): "ragdoll" here, sorted by the window where the spawn is read (M)
        if "STUProjectileVisualComponent" in data:
            return (model.group(1) if model else None), True
        return (model.group(1) if model else None), "ragdoll" if "STURagdollConfig" in data else False

    def raw_controls(fx):
        """The effect's EntityControls in file order (as TankLib lists them), read raw: (identifier, action)."""
        import struct
        s = o.TH.OpenFile(System.UInt64(o.u64(fx)))
        ms = System.IO.MemoryStream()
        s.CopyTo(ms)
        s.Dispose()
        data = bytes(ms.ToArray())
        out = []

        def walk(pos, end):
            while pos + 16 <= end:
                tag = data[pos:pos + 4][::-1].decode("latin1")
                total, own = struct.unpack_from("<II", data, pos + 4)
                body = pos + 16
                if tag == "ECEC" and own >= 0x24:
                    ident = struct.unpack_from("<Q", data, body + 0x10)[0] & 0xFFFFFFFFFFFF
                    out.append(("%X" % ident if ident else None, struct.unpack_from("<I", data, body + 0x20)[0] & 0xFFFF))
                if total > own:
                    walk(body + own, body + total)
                pos = body + total

        walk(16, len(data))
        return out

    def clip_names(clipmap):
        """Clip id -> our name, from a clip map's "<folder>_<id> = name" lines."""
        names = {}
        for line in (ROOT / "tools" / "clipmaps" / clipmap).read_text(encoding="utf-8").splitlines():
            line = line.split("#", 1)[0].strip()
            if "=" in line and "_" in line:
                key, value = (part.strip() for part in line.split("=", 1))
                names[key.rsplit("_", 1)[1].lstrip("0").upper()] = value
        return names

    slots = WEAPON_SLOTS.get(hero, {})

    def chunks_of_file(g):
        s = o.TH.OpenFile(System.UInt64(int(g)))
        return list(TankLib.teChunkedData(s).Chunks)

    def model_guid(folder):
        """The full id of a model DataTool exported as <idx>.<type> (the variant with a skeleton)."""
        idx, typ = folder.split(".")
        want, typ = int(idx, 16), typ.upper().zfill(3)
        for kv in DataTool.Program.TrackedFiles:
            for x in kv.Value:
                if (int(x) & 0xFFFFFFFF) == want and o.name(x).endswith(typ):
                    if any(c is not None and c.GetType().Name == "teModelChunk_Skeleton" for c in chunks_of_file(x)):
                        return x
        return None

    skeletons, clip_bone_cache = {}, {}

    def skeleton_ids(model):
        """A model's skeleton bone ids (16-bit), empty for a model with none."""
        if model not in skeletons:
            ids = set()
            try:
                for c in chunks_of_file(o.u64(guid(model, 0x00C))):
                    if c is not None and c.GetType().Name == "teModelChunk_Skeleton":
                        v = c.GetType().GetField("IDs").GetValue(c)
                        ids = set(int(x) & 0xFFFF for x in v) if v is not None else set()
            except Exception:
                pass
            skeletons[model] = ids
        return skeletons[model]

    def clip_bones(cid):
        """The bone ids (16-bit) a clip animates."""
        if cid not in clip_bone_cache:
            stream = o.TH.OpenFile(System.UInt64(o.u64(guid(cid, 0x006))))
            clip_bone_cache[cid] = set(int(b) & 0xFFFF for b in TankLib.teAnimation(stream).BoneList)
        return clip_bone_cache[cid]

    def walk(node, found):
        if isinstance(node, dict):
            if node.get("$type") == "STUAnimGameData_PoseData" and node.get("m_geoSetFlags"):
                found["%X" % node["m_animationID"]] = [g["m_CFB09B58"] for g in node["m_geoSetFlags"]]
            for v in node.values():
                walk(v, found)
        elif isinstance(node, list):
            for v in node:
                walk(v, found)

    # each emote's GeoSetFlags timelines, by clip id: unlock (by name) -> blend tree set -> pose data
    geosets = {}
    previews = {}
    carriers = {}
    unlocks = json.loads(UNLOCKS.read_text(encoding="utf8"))
    emote_unlocks = []

    def collect(node):
        # the list nests unlocks in groups (level, loot box, other)
        if isinstance(node, dict):
            if node.get("Type") == "Emote":
                emote_unlocks.append(node)
            for v in node.values():
                collect(v)
        elif isinstance(node, list):
            for v in node:
                collect(v)

    # the unlock list names heroes as shown ("Jetpack Cat"): compared as our ids
    collect(next((v for k, v in unlocks.items() if slug(plain(k)).replace("_", "") == hero.replace("_", "")), {}))
    for u in emote_unlocks:
        root = o.instances(o.u64(guid(u["GUID"].split(".")[0], 0x0A5)))[0]
        bts = root.get("m_emoteBlendTreeSet")
        if bts and os.environ.get("EMOTE_UNLOCK"):
            # the emote's blend tree set, whole, for reading what plays when (EMOTE_UNLOCK=<dir>)
            dump = Path(os.environ["EMOTE_UNLOCK"]) / f"{hero}_{slug(u['Name'])}_set.json"
            dump.write_text(json.dumps(o.instances(o.u64(guid(bts.split(".")[0], 0x021))), default=str, indent=1), encoding="utf8")
        if bts:
            found = {}
            tree_set = o.instances(o.u64(guid(bts.split(".")[0], 0x021)))
            walk(tree_set, found)
            geosets[slug(u["Name"])] = found
            # clips that are only in the set's gallery preview tree (05C6: the hero gallery's idle, Ana's Heroic set 0639 is
            # also her preview set, research/ana/work/assets.md): not the emote's, never played by it
            in_tree = {}
            for item in (tree_set[0] if isinstance(tree_set, list) else tree_set).get("m_blendTreeItems") or []:
                tree = (item.get("m_C0214513") or "").split(".")[0].lstrip("0").upper()
                for c in ((item.get("m_F6E6D4B1") or {}).get("m_5AD927D3") or []):
                    if c:
                        in_tree.setdefault(c.split(".")[0].lstrip("0").upper(), set()).add(tree)
            previews[slug(u["Name"])] = {c for c, trees in in_tree.items() if trees == {PREVIEW_TREE}}
            # the shared emotes' tree 058F: its clip #3 (Listen Up and Salty: 178AD, Lucio's 185DE, 0 bones) plays on a layer
            # over the whole emote with no weight, driver or condition, and carries the weapon put-away block Mic Drop's
            # own clip has over its whole length: its windows cover the emote's main clip whole (M: whether that layer holds
            # past the clip's 0.3 s isn't read; research/emote-trees/tree_058F.md)
            root_set = tree_set[0] if isinstance(tree_set, list) else tree_set
            items = root_set.get("m_blendTreeItems") or []
            layer = [item for item in items if (item.get("m_C0214513") or "").split(".")[0].lstrip("0").upper() == CARRIER_TREE]
            if layer:
                listed = (layer[0].get("m_F6E6D4B1") or {}).get("m_5AD927D3") or []
                carrier = listed[2].split(".")[0].lstrip("0").upper() if len(listed) > 2 and listed[2] else None
                mains = [((item.get("m_F6E6D4B1") or {}).get("m_5AD927D3") or [None])[0] for item in items if item not in layer]
                if carrier:
                    carriers[slug(u["Name"])] = (carrier, {m.split(".")[0].lstrip("0").upper() for m in mains if m})

    # which geoset bit each stowed piece of our .glb is (see above)
    piece_geosets = {}
    g = model_guid(hero_model.parent.name)
    if g is not None and hero_glb.exists():
        per = {}
        for c in chunks_of_file(g):
            if c is not None and c.GetType().Name == "teModelChunk_RenderMesh":
                best = {}
                for d in c.GetType().GetField("SubmeshDescriptors").GetValue(c):
                    key = (int(str(d.m_40)), int(str(d.Material)))
                    best[key] = max(best.get(key, 0), int(str(d.VerticesToDraw)))
                for (bit, _), verts in best.items():
                    per[bit] = per.get(bit, 0) + verts
        if any(c.GetType().Name == "teModelChunk_RenderMesh" for c in chunks_of_file(g) if c is not None) and STOWS.get(hero):
            # a hero whose weapon is an entity of its own (Lúcio): the .glb's Submesh_<i> is the model's submesh i (the
            # vertex counts agree one for one), so each piece takes its own geoset. His geoset 1 is the cable on his
            # weapon arm, weighted to Weapon_R: the masks hide it with the stowed Sonic Amplifier
            # (research/lucio/emotes.md); else it stretched to wherever the stowed weapon's bone was parked
            # the model's variants share its index (LOD sets): the one exported is the one whose submesh i has the .glb's
            # Submesh_i's vertex count (the export splits a few along seams: 4506 -> 4510, never merges)
            meshes = glb_meshes(hero_glb)
            by_index = {int(m.group(1)): c for n, (c, _, _) in meshes.items() if (m := re.match(r"Submesh_(\d+)\.", n))}

            def fits(d):
                return len(d) == len(by_index) and all(
                    i in by_index and v <= by_index[i] <= v * 1.02 + 2 for i, (_, v) in enumerate(d))
            descriptors = []
            want = int(hero_model.parent.name.split(".")[0], 16)
            for kv in DataTool.Program.TrackedFiles:
                for x in kv.Value:
                    if (int(x) & 0xFFFFFFFF) == want and o.name(x).endswith("00C"):
                        for c in chunks_of_file(x):
                            if c is not None and c.GetType().Name == "teModelChunk_RenderMesh":
                                d = [(int(str(m.m_40)), int(str(m.VerticesToDraw)))
                                     for m in c.GetType().GetField("SubmeshDescriptors").GetValue(c)]
                                if fits(d):
                                    descriptors = d
            for name, (count, size, centre) in meshes.items():
                m = re.match(r"Submesh_(\d+)\.", name)
                if m and int(m.group(1)) < len(descriptors):
                    bit, verts = descriptors[int(m.group(1))]
                    if bit >= 0:
                        piece_geosets[name] = bit
            print("submeshes (geoset, vertices):", descriptors)
        if hero in BODY_WEAPON_GEOSETS:
            # her weapons are geosets of her body (Juno's torpedo pod 2 and Mediblaster 4): the .glb's Submesh_<i> is the
            # i-th of the model's first-LOD submeshes (the export keeps that LOD only, numbering them in order and skipping
            # none: Submesh_4 has the pod's 3572 vertices, Submesh_7 the gun's 6304 + seam splits); only the weapon bits
            # are pieces, so a mask can never hide her body
            lod1 = []
            for c in chunks_of_file(g):
                if c is not None and c.GetType().Name == "teModelChunk_RenderMesh":
                    for d in c.GetType().GetField("SubmeshDescriptors").GetValue(c):
                        if int(str(d.LOD)) & 1:
                            lod1.append((int(str(d.m_40)), int(str(d.VerticesToDraw))))
            for name, (count, size, centre) in glb_meshes(hero_glb).items():
                m = re.match(r"(?:holoc?_)?Submesh_(\d+)\.", name)
                if m and int(m.group(1)) < len(lod1):
                    bit, verts = lod1[int(m.group(1))]
                    if bit in BODY_WEAPON_GEOSETS[hero] and verts <= count <= verts * 1.02 + 2:
                        piece_geosets[name] = BODY_WEAPON_GEOSETS[hero][bit]
            print("first-LOD submeshes (geoset, vertices):", lod1)
        for name, (count, size, centre) in (() if hero in BODY_WEAPON_GEOSETS or hero in NO_PIECES else glb_meshes(hero_glb).items()):
            if size <= PROP_SIZE and centre <= STOWED_RADIUS:
                under = [(v, bit) for bit, v in per.items() if v <= count]
                if under:
                    piece_geosets[name] = max(under)[1]
        print("geosets (vertices):", per, "pieces:", piece_geosets)

    emotes_dir = source / "Unlocks" / "Heroes" / HERO_FOLDERS.get(hero, hero.capitalize()) / "Emote"
    out = {"hero": hero, "source": "game data via TankLib (tools/emote_data.py)", "emotes": {}, "hardpoints": {},
           "pieceGeosets": piece_geosets}
    if hero in BODY_WEAPON_STOW:
        out["stowPieces"] = BODY_WEAPON_STOW[hero]
    used = set()
    bone_ids = {}
    found = []
    emote_dirs = {}
    for emote in sorted(d for d in emotes_dir.glob("*/*") if (d / "Animations").is_dir()):
        name = slug(emote.name)
        clips = {}
        others = []
        for n, path in enumerate(sorted((emote / "Animations").rglob("*.owanimclip")), 1):
            cid = path.stem.lstrip("0") or "0"
            s = o.TH.OpenFile(System.UInt64(o.u64(guid(cid, 0x006))))
            anim = TankLib.teAnimation(s)
            header = anim.Header
            info = {"id": cid, "duration": round(float(str(header.Duration)), 4), "bones": int(str(header.BoneCount)),
                    "folder": path.relative_to(emote / "Animations").parts[0], "spawns": [], "events": [], "stow": []}
            for key, _, _ in slots.values():
                info[key] = []
            if slots:
                info["weaponClips"] = []
            bone_ids[cid] = set(int(b) for b in anim.BoneList)
            clips[f"emote_{name}_{n}"] = info
            fx = header.Effect
            if gid(fx) is None:
                continue
            last = None
            controls = []
            raw = iter(raw_controls(fx))
            for c in chunks_of(fx):
                kind = c.GetType().Name
                if kind == "teEffectChunkComponent":
                    h = get(c, "Header")
                    hp = int(str(get(h, "Unk"))) & 0xFFFFFFFFFFFF
                    last = ("%04X" % hp if hp else None, round(float(str(get(c, "StartTime"))), 4),
                            round(float(str(get(c, "Duration"))), 4))
                    continue
                if last is None or not kind.startswith("teEffectComponent"):
                    continue
                hp, start, dur = last
                last = None
                h = get(c, "Header")
                fields = {f.Name: f.GetValue(h) for f in h.GetType().GetFields()}
                if kind == "teEffectComponentModel":
                    clip = gid(fields.get("Animation"))
                    spawn = {"model": gid(fields.get("Model")), "hardpoint": hp, "start": start, "duration": dur,
                             "clip": clip, "clipStart": start if clip else None}
                    info["spawns"].append(spawn)
                elif kind == "teEffectComponentEntity":
                    model, projectile = entity(gid(fields.get("Entity")))
                    if projectile == "ragdoll":
                        projectile = dur <= 0.1
                    spawn = {"model": model, "entity": gid(fields.get("Entity")), "hardpoint": hp, "start": start,
                             "duration": dur, "clip": None, "falls": projectile}
                    info["spawns"].append(spawn)
                elif kind == "teEffectComponentVoiceStimulus":
                    info["events"].append({"voice": gid(fields.get("VoiceStimulus")), "at": start})
                    continue
                elif kind == "teEffectComponentEntityControl":
                    clip = gid(fields.get("Animation"))
                    ident, action = next(raw, (None, None))
                    if os.environ.get("EMOTE_CONTROLS"):
                        # every control, for finding a new hero's weapon slots (WEAPON_SLOTS)
                        print("control", f"emote_{name}_{n}", ident, action, clip, start, dur)
                    slot = slots.get(ident)
                    if slot and clip is None and action == PUT_AWAY:
                        # the hero's own weapon entity put away over the window
                        info[slot[0]].append([start, round(start + dur, 4)])
                    elif slot and clip is not None and action == PLAY:
                        # the weapon stays out and plays its own clip over the window
                        own = clip_names(slot[2]).get(clip.lstrip("0").upper())
                        if own is None:
                            # listed all at once (Pharah: so one re-export takes every clip), then the run stops
                            MISSING_WEAPON_CLIPS.append(f"{slot[1]} plays clip {clip} ({name} {start}-{round(start + dur, 4)} s): not in "
                                                        f"tools/clipmaps/{slot[2]} (export it into the model first)")
                            continue
                        info["weaponClips"].append({"clip": own, "weapon": slot[1], "start": start, "end": round(start + dur, 4)})
                    elif ident in CHILD_PROPS.get(hero, {}) and clip is not None and action == PLAY:
                        # a prop that is a child of the hero entity itself, shown and playing its clip over the window
                        # (Ana's teacup, teabag and saucer: no 08F spawns them)
                        model, child_hp = CHILD_PROPS[hero][ident]
                        info["spawns"].append({"model": model, "hardpoint": child_hp, "start": start, "duration": dur,
                                               "clip": clip, "clipStart": start, "child": ident})
                        used.add(child_hp)
                    elif clip is not None:
                        controls.append((clip, start))
                    continue
                elif kind == "teEffectComponentSound":
                    # a sound (02C), from start, held for duration (0: a one-shot); the pack's <hero>.emote.s<id> event
                    # (tools/soundmaps/emotes.txt)
                    info["events"].append({"sound": gid(fields.get("Sound")), "at": start, "duration": dur, "hardpoint": hp})
                    continue
                else:
                    continue
                if hp:
                    used.add(hp)
            info["_controls"] = controls
        for info in clips.values():
            for clip, start in info.pop("_controls", []):
                # a control's clip plays on an entity this clip spawned: the one whose skeleton holds the clip's bones
                # (Lúcio's A Suave Gift spawns F559 and F698 together; its 7-bone B4D9 fits F559's), among those
                # spawned when the control starts if any (research/lucio/emotes.md: every pair checked that way)
                spawned = [x for x in info["spawns"] if x.get("entity")]
                same = [x for x in spawned if abs(x["start"] - start) < 0.02] or spawned
                if not same:
                    continue
                # one control per entity: Yut Nori spawns four sticks together, each with a clip of its own (640C-640F);
                # matched among those not yet given one, all four clips landed on the same stick
                # (only among copies of one model: the earlier heroes' pairs, two different entities, keep their matching)
                if len(same) > 1 and len({x["model"] for x in same}) == 1:
                    same = [x for x in same if x.get("clipBy") != "control"] or same
                bones = clip_bones(clip)
                target = max(reversed(same), key=lambda x: len(bones & skeleton_ids(x["model"])) if x["model"] else -1)
                target["clip"], target["clipStart"], target["clipBy"] = clip, start, "control"
        if name in carriers:
            carrier, mains = carriers[name]
            held = next((c for c in clips.values() if c["id"] == carrier), None)
            for c in clips.values():
                if held is not None and c["id"] in mains:
                    for key, _, _ in slots.values():
                        if held.get(key):
                            # the layer's put-away over the whole main clip (see CARRIER_TREE)
                            c[key] = [[0.0, c["duration"]]]
                            c["stowBy"] = f"{carrier} on tree {CARRIER_TREE}'s layer (M)"
        for c in clips.values():
            if c["id"] in previews.get(name, set()):
                c["preview"] = True
            if c["id"] in geosets.get(name, {}):
                c["geosets"] = geosets[name][c["id"]]
        out["emotes"][name] = {"clips": clips}
        found.append((name, clips))
        emote_dirs[name] = emote
    # her skeleton: every bone her full-body clips animate
    most = max(c["bones"] for _, clips in found for c in clips.values())
    hers = set().union(*(bone_ids[c["id"]] for _, clips in found for c in clips.values() if c["bones"] >= 0.9 * most))
    for name, clips in found:
        for c in clips.values():
            ids = bone_ids[c["id"]]
            c["skeleton"] = "hers" if not ids or len(ids & hers) >= 0.8 * len(ids) else "prop"
        others = {c["id"]: c["duration"] for c in clips.values() if c["skeleton"] == "prop"}
        for clip in clips.values():
            for spawn in clip["spawns"]:
                if spawn.get("entity") and spawn["clip"] is None:
                    # the prop model's own clips first: DataTool exports them under the emote's Models/<model>/Animations
                    # (the entity's 020 names them). Game On's three sprites 38EF / 38F0 / 38F4 each have their own 1.8 s
                    # clip (3E69 / 3E6E / 3E72); by length alone all three took 3E6E (techniques/emotes/dva_emotes.md)
                    own_dir = emote_dirs[name] / "Models" / f"{int(spawn['model'], 16):012X}.00C" / "Animations"
                    own = {q.stem.lstrip("0").upper() for q in own_dir.rglob("*.owanimclip")} if own_dir.is_dir() else set()
                    for length, begins in ((spawn["duration"], spawn["start"]), (clip["duration"], 0.0)):
                        mine = [c["id"] for c in clips.values() if c["id"] in own and abs(c["duration"] - length) < 0.02]
                        if mine:
                            spawn["clip"], spawn["clipStart"], spawn["clipBy"] = mine[0], begins, "its own folder"
                            break
                    if spawn["clip"] is not None:
                        continue
                    # a prop clip as long as the window (starts with it), else as long as her clip (runs with it)
                    for length, begins in ((spawn["duration"], spawn["start"]), (clip["duration"], 0.0)):
                        # never the clip whose effect spawns it: Magic Pumpkins' pumpkins (3B50) are spawned by the
                        # carrier's own clip AE48 (on 1024E's bones 0986-0989), as long as itself, which isn't theirs
                        match = [i for i, d in others.items() if abs(d - length) < 0.02 and i != clip["id"]]
                        # only clips whose bones the prop's skeleton holds (Dance Party's amplifier on the booth: 5677
                        # fits its 17 bones, the booth's own 5678 of the same length doesn't)
                        fitting = [i for i in match if bone_ids[i]
                                   and {b & 0xFFFF for b in bone_ids[i]} <= skeleton_ids(spawn["model"])]
                        match = fitting or match
                        if match:
                            spawn["clip"], spawn["clipStart"], spawn["clipBy"] = match[0], begins, "length"
                            if len(match) > 1:
                                # more than one prop clip that long: the first is taken, and said so
                                spawn["clipAmbiguous"] = match
                                print("ambiguous clip for", name, spawn["model"], match)
                            break
        print(name, {k: [(s["model"], s["hardpoint"], s["start"], s["duration"], s["clip"], s.get("clipStart"))
                         for s in v["spawns"]] for k, v in clips.items() if v["spawns"]})
    # hardpoints: the hero's own model first, then any other model that defines one it lacks
    table = hardpoints([hero_model]).get(str(hero_model), {})
    missing = sorted(used - set(table))
    if missing:
        models = sorted(source.rglob("*.owmdl"))
        for path, defs in hardpoints(models).items():
            for hid in list(missing):
                if hid in defs:
                    # the bone, not the other model's offset (see above)
                    table[hid] = {"bone": defs[hid]["bone"], "t": [0, 0, 0], "q": [0, 0, 0, 1],
                                  "borrowed": f"{Path(path).name} hangs it on this bone (its offset t {defs[hid]['t']} "
                                              f"q {defs[hid]['q']} not taken)"}
                    missing.remove(hid)
    # what no model defines: inferred from the clips, and said so (techniques/emotes/emote_reproduction.md)
    for hid in list(missing):
        if hid in BORROWED.get(hero, {}):
            table[hid] = BORROWED[hero][hid]
            missing.remove(hid)
    for hid in list(missing):
        if hid in INFERRED.get(hero, {}):
            table[hid] = INFERRED[hero][hid]
            missing.remove(hid)
    out["hardpoints"] = {k: table[k] for k in sorted(used) if k in table}
    out["unresolvedHardpoints"] = missing
    how = json.loads(EMOTE_SOUNDS.read_text(encoding="utf8")).get(hero, {}) if EMOTE_SOUNDS.exists() else {}
    for emote in out["emotes"].values():
        for clip in emote["clips"].values():
            clip["events"] = [e for e in clip["events"] if e.get("sound") not in DUPLICATES.get(hero, set())]
            for e in clip["events"]:
                h = how.get(e["sound"]) if e.get("sound") else None
                if not h:
                    continue
                if h.get("loops") and h.get("loop_length"):
                    e["loop"] = h["loop_length"]
                for ours, theirs in (("cut", "cut_at"), ("chance", "chance"), ("nth", "every_nth_play"), ("fade", "stop_fade")):
                    if h.get(theirs):
                        e[ours] = h[theirs]
                if h.get("audience") in ("own", "others"):
                    e["audience"] = h["audience"]
    if MISSING_WEAPON_CLIPS:
        sys.exit("\n".join(MISSING_WEAPON_CLIPS))
    target = ROOT / "src" / "main" / "resources" / "assets" / "overcraft" / "emotes" / f"{hero}.json"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(out, indent=1), encoding="utf8")
    print("wrote", target, "unresolved hardpoints:", missing)


if __name__ == "__main__":
    main()

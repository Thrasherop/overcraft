"""py tools/make_bundle.py <mod jar> <previous bundle folder> <out folder>

Makes a jar-only bundle for the players: the mod jar (overcraft-<version>.jar), the previous bundle's two Fabric jars and its
HOW TO INSTALL.txt to edit. Refuses a jar with another name: 0.3.136 to 0.3.145 went out as "Mystery Mod", from a branch of their
own, until the owner took the name back (2026-12-10). Bundles are built from main now. The players' mystery-mod-assets.zip still
works (LocalAssetPack.MODS_ZIPS).
"""
import json
import shutil
import sys
import zipfile
from pathlib import Path

NAME = "Overcraft"


def main():
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    jar, previous, out = map(Path, sys.argv[1:])
    with zipfile.ZipFile(jar) as z:
        mod = json.loads(z.read("fabric.mod.json"))
    if mod["name"] != NAME:
        sys.exit(f'{jar.name} is named "{mod["name"]}", not "{NAME}": build it from main')
    fabric = sorted(previous.glob("fabric-*.jar"))
    if len(fabric) != 2:
        sys.exit(f"expected Fabric API and Fabric Language Kotlin in {previous}, found {[f.name for f in fabric]}")
    out.mkdir()
    shutil.copy2(jar, out / f"overcraft-{mod['version']}.jar")
    for f in [*fabric, previous / "HOW TO INSTALL.txt"]:
        shutil.copy2(f, out / f.name)
    print(f"{out}: {mod['name']} {mod['version']}. Now update HOW TO INSTALL.txt, then zip the folder.")


if __name__ == "__main__":
    main()

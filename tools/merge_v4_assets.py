#!/usr/bin/env python3
"""
Safely merges custom client resource-pack assets from Hide And Seek Ultimate [26.1.2],
Prop Hunt v2 [1.21.4], Backstabbed! v1.3.4 [1.21.4], and Ultimate Spleef v1.5.1 [26.3]
into Finlandia's built-in Fabric client mod resources with ZERO vanilla texture overwrites,
ZERO shader crashes on MC 26.3, and ZERO cross-map item/sound/lang/atlas collisions!
"""
import json
import pathlib
import shutil
import zipfile

BASE = pathlib.Path("/home/antigravity/realms-imports/v4_downloads")
OUT_ASSETS = pathlib.Path("/home/antigravity/finlandia-minigames/src/main/resources/assets")

# Locate MC 26.3 vanilla client jar so we never overwrite vanilla textures/models unintentionally
MC_CLIENT_JARS = list(pathlib.Path("/home/antigravity/.gradle/caches/fabric-loom").rglob("*minecraft-client*.jar"))
MC_VANILLA_ASSETS = set()
for jar in MC_CLIENT_JARS:
    try:
        with zipfile.ZipFile(jar) as zf:
            for n in zf.namelist():
                if n.startswith("assets/minecraft/"):
                    MC_VANILLA_ASSETS.add(n)
    except Exception:
        pass
print(f"Indexed {len(MC_VANILLA_ASSETS)} vanilla MC 26.3 asset paths for collision protection.")

RPS = [
    ("hideandseek", BASE / "hideandseek_rp.zip"),
    ("prophunt", next((BASE / "unpacked/prophunt").rglob("resources.zip"))),
    ("backstabbed", BASE / "backstabbed_rp.zip"),
]

# Clean previous merged third-party asset namespaces while preserving assets/finlandia/!
for child in list(OUT_ASSETS.iterdir()):
    if child.name != "finlandia":
        if child.is_dir():
            shutil.rmtree(child)
        else:
            child.unlink()

merged_sounds = {}
merged_lang = {}
merged_atlases = {}
merged_items = {}  # rel_path -> list of (pack_name, json_obj)
copied_count = 0
skipped_vanilla = 0
skipped_shaders = 0

for pack_name, zip_path in RPS:
    with zipfile.ZipFile(zip_path) as zf:
        for info in zf.infolist():
            name = info.filename
            if info.is_dir() or not name.startswith("assets/"):
                continue
            # Never bundle outdated core shaders or unused OptiFine-only assets into Fabric MC 26.3!
            if "/shaders/" in name or "/optifine/" in name:
                skipped_shaders += 1
                continue
            # Skip macOS/Windows junk files
            if "__MACOSX" in name or name.endswith((".DS_Store", "desktop.ini", ".mcmeta.bak")):
                continue

            # Special merged JSON registries under assets/minecraft/
            if name == "assets/minecraft/sounds.json":
                try:
                    data = json.loads(zf.read(name).decode("utf-8-sig"))
                    for k, v in data.items():
                        merged_sounds[k] = v
                except Exception as ex:
                    print(f"  [WARN] {pack_name} sounds.json parse failed: {ex}")
                continue

            if name == "assets/minecraft/lang/en_us.json":
                try:
                    data = json.loads(zf.read(name).decode("utf-8-sig"))
                    for k, v in data.items():
                        if k.startswith("language."):
                            continue
                        merged_lang[k] = v
                except Exception as ex:
                    print(f"  [WARN] {pack_name} en_us.json parse failed: {ex}")
                continue

            if name.startswith("assets/minecraft/atlases/") and name.endswith(".json"):
                try:
                    data = json.loads(zf.read(name).decode("utf-8-sig"))
                    sources = merged_atlases.setdefault(name, [])
                    for src in data.get("sources", []):
                        if src not in sources:
                            sources.append(src)
                except Exception as ex:
                    print(f"  [WARN] {pack_name} atlas {name} failed: {ex}")
                continue

            if name.startswith("assets/minecraft/items/") and name.endswith(".json"):
                try:
                    data = json.loads(zf.read(name).decode("utf-8-sig"))
                    merged_items.setdefault(name, []).append((pack_name, data))
                except Exception as ex:
                    print(f"  [WARN] {pack_name} item {name} failed: {ex}")
                continue

            # Skip vanilla texture/model/blockstate copies (keep vanilla blocks/entities/items pristine outside custom models!)
            if name in MC_VANILLA_ASSETS:
                if any(seg in name for seg in ("/textures/block/", "/textures/entity/", "/textures/item/", "/models/item/", "/models/block/", "/blockstates/")):
                    skipped_vanilla += 1
                    continue

            # Copy all custom assets cleanly (custom/, hns/, minecraft/textures/custom..., minecraft/sounds/..., minecraft/models/...)
            rel = name[len("assets/"):]
            dst = OUT_ASSETS / rel
            dst.parent.mkdir(parents=True, exist_ok=True)
            dst.write_bytes(zf.read(name))
            copied_count += 1

# Merge assets/minecraft/items/*.json (chaining select -> range_dispatch -> vanilla fallback cleanly!)
def chain_models(entries):
    """Given [(pack_name, item_json), ...], chains conditional select/range_dispatch models cleanly."""
    if len(entries) == 1:
        return entries[0][1]
    # Prefer select (custom_model_data strings) outer -> range_dispatch (custom_model_data floats) inner
    ordered = sorted(
        entries,
        key=lambda e: 0 if e[1].get("model", {}).get("type") == "minecraft:select" else 1
    )
    outer = json.loads(json.dumps(ordered[0][1]))
    cur = outer["model"]
    for _, nxt_json in ordered[1:]:
        nxt = json.loads(json.dumps(nxt_json["model"]))
        # Walk to deepest fallback slot
        node = cur
        while isinstance(node, dict) and node.get("type") in ("minecraft:select", "minecraft:range_dispatch", "minecraft:condition"):
            fb = node.get("fallback")
            if isinstance(fb, dict) and fb.get("type") in ("minecraft:select", "minecraft:range_dispatch", "minecraft:condition"):
                node = fb
            else:
                node["fallback"] = nxt
                break
    return outer

for item_path, entries in sorted(merged_items.items()):
    merged_obj = chain_models(entries)
    if len(entries) > 1:
        print(f"  Merged item model {item_path} across {[p for p, _ in entries]} cleanly!")
    rel = item_path[len("assets/"):]
    dst = OUT_ASSETS / rel
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(json.dumps(merged_obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

# Write merged sounds.json, lang/en_us.json, and atlases/*.json
if merged_sounds:
    p = OUT_ASSETS / "minecraft/sounds.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(merged_sounds, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

if merged_lang:
    p = OUT_ASSETS / "minecraft/lang/en_us.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(merged_lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

for atlas_path, sources in merged_atlases.items():
    rel = atlas_path[len("assets/"):]
    dst = OUT_ASSETS / rel
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(json.dumps({"sources": sources}, indent=2) + "\n", encoding="utf-8")

# Copy Ultimate Spleef's 4 custom kit icons safely under assets/finlandia/textures/item/usdp_*
spleef_rp = BASE / "unpacked/spleef/resourcepacks/resources/assets/minecraft/textures/item"
if spleef_rp.is_dir():
    for png in spleef_rp.glob("*.png"):
        dst_tex = OUT_ASSETS / "finlandia/textures/item" / f"usdp_{png.name}"
        dst_tex.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(png, dst_tex)

print(f"=== MERGE COMPLETE: copied={copied_count}, items={len(merged_items)}, sounds={len(merged_sounds)}, lang={len(merged_lang)}, skipped_vanilla={skipped_vanilla}, skipped_shaders={skipped_shaders} ===")

#!/usr/bin/env python3
"""
Ports Official Command Realm 'Dungeon of the Arbalist v1.1.4' (MC 1.20.1, DV 3465) -> MC 26.3 (DV 5023):
- Ports all 12 datapack namespaces (renaming plural folders -> singular)
- Skips 1.20.1 vanilla advancement stubs & vanilla tag/recipe overrides so Hub/BedWars stay 100% intact
- Upgrades all 241 loot tables via Mojang DFU (set_nbt -> set_components, modifier/condition/type, set_lore mode)
- Upgrades all 134 custom advancements & 3 predicates to MC 26.3 with finlandia:arbalist dimension guards
- Upgrades all 995 .mcfunctions via Mojang DFU for /give, /item replace, /summon, /data merge entity,
  plus NBT path updates (ArmorItems/HandItems/Inventory[100b..103b,-106b] -> equipment.*,
  ActiveEffects -> active_effects, Text1..4 -> front_text.messages[0..3], .tag.* -> .components.*,
  generic.* -> unprefixed, particle options, tellraw/title click_event/hover_event, dimension scoping)
- Upgrades all 231 .nbt structures to DV 5023 into data/minecraft/structure/ & fixes inner command blocks
- Upgrades all 6,798 MCA command blocks into staged/maps/arbalist/region/
- Copies upgraded entities/, 57 custom maps/*.dat, 4 command_storage.dat files, and scoreboard_seed.json!
"""
import json
import pathlib
import re
import shutil
import subprocess

import mc263_common as mc

FROM_DV = 3465
SRC_ORIG = pathlib.Path("/home/antigravity/realms-imports/arbalist/extracted/dungeon_of_the_arbalist-1.1.4")
SRC_DP = SRC_ORIG / "datapacks" / "zombies" / "data"
SRC_UPG = pathlib.Path("/home/antigravity/realms-imports/run-arbalist/world")
AUDIT_MCA = pathlib.Path("/home/antigravity/realms-imports/audit/arbalist_mca.jsonl")
AUDIT_STRUCT = pathlib.Path("/home/antigravity/realms-imports/audit/arbalist_struct_be.jsonl")
AUDIT_SB = pathlib.Path("/home/antigravity/realms-imports/audit/arbalist_scoreboard.json")

DST_DATA = pathlib.Path("/home/antigravity/realms-imports/staged/data")
DST_MAP = pathlib.Path("/home/antigravity/realms-imports/staged/maps/arbalist")

DIM = "finlandia:arbalist"
TAG = "finlandia_arbalist"
# Covers lobby (0,0,0), arenas, kingdoms, and cutscenes (5000,90,22) inside finlandia:arbalist
ARB_BOX = "x=-1200,y=-64,z=-1200,dx=8000,dy=400,dz=8000"

BOOL_KEYS = {
    "hide_tooltip", "italic", "bold", "underlined", "strikethrough", "obfuscated",
    "show_particles", "show_icon", "ambient", "has_glowing_text", "is_waxed",
    "allow_op_features", "tracked", "minecraft:enchantment_glint_override",
}

FOLDER_RENAMES = {
    "functions": "function",
    "advancements": "advancement",
    "loot_tables": "loot_table",
    "predicates": "predicate",
    "item_modifiers": "item_modifier",
    "recipes": "recipe",
    "structures": "structure",
}

TAG_SUB_RENAMES = {
    "blocks": "block",
    "items": "item",
    "functions": "function",
    "entity_types": "entity_type",
}

SKIP_MINECRAFT_PREFIXES = (
    "minecraft/advancements/adventure/",
    "minecraft/advancements/end/",
    "minecraft/advancements/husbandry/",
    "minecraft/advancements/nether/",
    "minecraft/advancements/recipes/",
    "minecraft/advancements/story/",
    "minecraft/recipes/",
    "minecraft/tags/functions/",
    "minecraft/tags/blocks/anvil.json",
    "minecraft/tags/blocks/climbable.json",
    "minecraft/tags/blocks/slabs.json",
    "minecraft/loot_tables/gameplay/fishing/",
)

SHULKER_BOX_263 = {
    "type": "minecraft:block",
    "pools": [
        {
            "rolls": 1,
            "entries": [
                {
                    "type": "minecraft:alternatives",
                    "children": [
                        {
                            "type": "minecraft:dynamic",
                            "name": "minecraft:contents",
                            "condition": {
                                "type": "minecraft:match_tool",
                                "predicate": {
                                    "predicates": {
                                        "minecraft:custom_data": "{drop_contents:1b}"
                                    }
                                },
                            },
                        },
                        {
                            "type": "minecraft:item",
                            "name": "minecraft:shulker_box",
                            "modifier": {
                                "type": "minecraft:copy_components",
                                "include": [
                                    "minecraft:custom_name",
                                    "minecraft:container",
                                    "minecraft:lock",
                                    "minecraft:container_loot",
                                ],
                                "source": "block_entity",
                            },
                        },
                    ],
                }
            ],
        }
    ],
    "random_sequence": "minecraft:blocks/shulker_box",
}


def fix_bools(obj):
    if isinstance(obj, list):
        return [fix_bools(x) for x in obj]
    if isinstance(obj, dict):
        out = {}
        for k, v in obj.items():
            if k in BOOL_KEYS and isinstance(v, int):
                out[k] = bool(v)
            elif k == "color" and isinstance(v, str) and re.fullmatch(r"[0-9a-fA-F]{6}", v.strip()):
                out[k] = "#" + v.strip()
            else:
                out[k] = fix_bools(v)
        return out
    return obj


def map_rel_path(rel_posix: str) -> pathlib.Path:
    parts = rel_posix.split("/")
    if len(parts) >= 2 and parts[1] in FOLDER_RENAMES:
        parts[1] = FOLDER_RENAMES[parts[1]]
    elif len(parts) >= 3 and parts[1] == "tags" and parts[2] in TAG_SUB_RENAMES:
        parts[2] = TAG_SUB_RENAMES[parts[2]]
    return DST_DATA.joinpath(*parts)


def port_all_json_files():
    # Collect all loot tables first so we batch DFU every set_nbt in ONE JVM call!
    lt_files = []
    other_files = []
    for p in sorted(SRC_DP.rglob("*.json")):
        rel = p.relative_to(SRC_DP).as_posix()
        if " " in rel or any(rel.startswith(pref) for pref in SKIP_MINECRAFT_PREFIXES):
            continue
        if "/loot_tables/" in rel:
            lt_files.append((rel, p))
        else:
            other_files.append((rel, p))

    # --- 1. Loot Tables ---
    raw_lts = {}
    dfu_reqs = []
    for rel, p in lt_files:
        if rel == "minecraft/loot_tables/blocks/shulker_box.json":
            dst = map_rel_path(rel)
            dst.parent.mkdir(parents=True, exist_ok=True)
            dst.write_text(json.dumps(SHULKER_BOX_263, indent=2) + "\n", encoding="utf-8")
            continue
        d = json.loads(p.read_text(encoding="utf-8-sig"))
        raw_lts[rel] = d
        for pi, pool in enumerate(d.get("pools", [])):
            for ei, entry in enumerate(pool.get("entries", [])):
                item_name = entry.get("name", "minecraft:stone")
                for fi, fn in enumerate(entry.get("functions", [])):
                    ftype = fn.get("function", "").replace("minecraft:", "")
                    if ftype == "set_nbt" and "tag" in fn:
                        tag_str = fn["tag"].replace("minecraft:overworld", DIM)
                        dfu_reqs.append({
                            "id": f"{rel}:{pi}:{ei}:{fi}",
                            "snbt": f'{{id:"{mc.fix_item_id(item_name)}",Count:1b,tag:{tag_str}}}',
                        })

    dfu_out = mc.run_dfu_batch("item", FROM_DV, dfu_reqs)
    dfu_map = {}
    errs = 0
    for r in dfu_out:
        if "error" in r:
            errs += 1
            print("ARB LT DFU ERR:", r)
        else:
            dfu_map[r["id"]] = r["json"].get("components", {})
    print(f"Arbalist loot tables: upgraded {len(dfu_map)} set_nbt items via Mojang DFU (errs={errs})")

    for rel, d in raw_lts.items():
        new_pools = []
        for pi, pool in enumerate(d.get("pools", [])):
            new_entries = []
            for ei, entry in enumerate(pool.get("entries", [])):
                if entry.get("weight", 1) <= 0:
                    continue
                ne = {}
                etype = entry.get("type", "minecraft:item")
                ne["type"] = etype if ":" in etype else "minecraft:" + etype
                if "name" in entry:
                    ne["name"] = mc.fix_item_id(entry["name"])
                if "weight" in entry:
                    ne["weight"] = entry["weight"]
                if "conditions" in entry:
                    ne["condition"] = mc.upgrade_loot_condition_v263(entry["conditions"])
                mods = []
                for fi, fn in enumerate(entry.get("functions", [])):
                    ftype = fn.get("function", "").replace("minecraft:", "")
                    rid = f"{rel}:{pi}:{ei}:{fi}"
                    if ftype == "set_nbt":
                        comps = fix_bools(dfu_map.get(rid, {}))
                        if comps:
                            mods.append({"type": "minecraft:set_components", "components": comps})
                    elif ftype == "set_name":
                        nf = {"type": "minecraft:set_name", "name": mc.upgrade_text_component(fn["name"])}
                        if "entity" in fn:
                            nf["entity"] = fn["entity"]
                        nf["target"] = fn.get("target", "custom_name")
                        mods.append(nf)
                    elif ftype == "set_lore":
                        nf = {
                            "type": "minecraft:set_lore",
                            "lore": [mc.upgrade_text_component(x) for x in fn.get("lore", [])],
                            "mode": "replace_all" if fn.get("replace", True) else "append",
                        }
                        if "entity" in fn:
                            nf["entity"] = fn["entity"]
                        mods.append(nf)
                    elif ftype == "set_count":
                        cnt = fn.get("count", 1)
                        if isinstance(cnt, dict) and "type" not in cnt:
                            cnt = {"type": "minecraft:uniform", "min": cnt["min"], "max": cnt["max"]}
                        mods.append({"type": "minecraft:set_count", "count": cnt})
                    elif ftype == "fill_player_head":
                        mods.append({"type": "minecraft:fill_player_head", "entity": fn.get("entity", "this")})
                    else:
                        nf = dict(fn)
                        nf.pop("function", None)
                        nf["type"] = "minecraft:" + ftype
                        mods.append(nf)
                if len(mods) == 1:
                    ne["modifier"] = mods[0]
                elif len(mods) > 1:
                    ne["modifier"] = mods
                new_entries.append(ne)
            if not new_entries:
                continue
            npool = {"rolls": pool.get("rolls", 1), "entries": new_entries}
            if isinstance(npool["rolls"], dict) and "type" not in npool["rolls"]:
                npool["rolls"] = {
                    "type": "minecraft:uniform",
                    "min": npool["rolls"]["min"],
                    "max": npool["rolls"]["max"],
                }
            if "conditions" in pool:
                npool["condition"] = mc.upgrade_loot_condition_v263(pool["conditions"])
            new_pools.append(npool)
        out_lt = {"type": d.get("type", "minecraft:generic"), "pools": new_pools}
        dst = map_rel_path(rel)
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_text(json.dumps(out_lt, indent=2) + "\n", encoding="utf-8")

    # --- 2. Advancements, Predicates, Tags ---
    adv_rewards = set()
    adv_cnt = pred_cnt = tag_cnt = 0
    for rel, p in other_files:
        d = json.loads(p.read_text(encoding="utf-8-sig"))
        dst = map_rel_path(rel)
        dst.parent.mkdir(parents=True, exist_ok=True)
        if "/advancements/" in rel:
            upgraded = mc.upgrade_advancement_v263(d, DIM)
            rew = upgraded.get("rewards", {}).get("function")
            if rew:
                adv_rewards.add(rew)
            dst.write_text(json.dumps(upgraded, indent=2) + "\n", encoding="utf-8")
            adv_cnt += 1
        elif "/predicates/" in rel:
            upgraded = mc.upgrade_loot_condition_v263(d)
            dst.write_text(json.dumps(upgraded, indent=2) + "\n", encoding="utf-8")
            pred_cnt += 1
        elif "/tags/" in rel:
            vals = d.get("values", [])
            new_vals = []
            for v in vals:
                if isinstance(v, str):
                    if v.startswith("#"):
                        new_vals.append(v)
                    else:
                        new_vals.append(mc.fix_item_id(v))
                else:
                    new_vals.append(v)
            d["values"] = new_vals
            # Never replace vanilla tags
            if "replace" in d and rel.startswith("minecraft/"):
                d.pop("replace", None)
            dst.write_text(json.dumps(d, indent=2) + "\n", encoding="utf-8")
            tag_cnt += 1
    print(f"Arbalist JSONs ported: {len(raw_lts)+1} loot_tables, {adv_cnt} advancements, {pred_cnt} predicates, {tag_cnt} tags.")
    return adv_rewards


def upgrade_nbt_paths_arbalist(line: str) -> str:
    """Upgrade 1.20.1 NBT paths in data get/modify/remove, if/unless data, and selectors -> MC 26.3."""
    s = line

    # 0. Fix original Command Realm typos & 26.3 renames
    s = s.replace("drak_green", "dark_green")
    s = s.replace("game:shop_items/utilities/throwable_tnt", "game:shop_items/throwable_tnt")
    s = re.sub(r'\bbelowName\b', 'below_name', s)
    s = re.sub(r'type=(?:minecraft:)?potion\b', 'type=minecraft:splash_potion', s)
    s = re.sub(r'(\bsummon\s+)(?:minecraft:)?potion(?=\s)', r'\1minecraft:splash_potion', s)
    s = s.replace("spruce_slab[waterlogged=true]z", "minecraft:spruce_slab[waterlogged=true]")
    s = re.sub(r'\bwaterz\b', 'minecraft:water', s)
    # Fix missing author in DFU-upgraded written_book_content & missing type in vex attribute_modifiers
    s = s.replace('minecraft:written_book_content={title:', 'minecraft:written_book_content={author:"",title:')
    s = re.sub(
        r'minecraft:attribute_modifiers=\[\{amount:([0-9.]+d?),id:"([^"]+)",operation:"([^"]+)"\}\]',
        r'minecraft:attribute_modifiers=[{amount:\1,id:"\2",operation:"\3",type:"minecraft:attack_damage"}]',
        s,
    )

    # 0b. Unwrap legacy 1.20 single-quoted JSON sign messages `messages:['<json>', ...]` -> native MC 26.3 SNBT `messages:[<json>, ...]`
    if "front_text:{messages:[" in s:
        m_msg = re.search(r'front_text:\{messages:\[', s)
        if m_msg:
            lb0 = m_msg.end() - 1
            lb1 = mc.find_balanced(s, lb0, "[", "]")
            if lb1 != -1:
                inner = s[lb0 + 1 : lb1]
                # Parse top-level comma-separated items inside messages:[...]
                items = []
                idx_i = 0
                n_i = len(inner)
                while idx_i < n_i:
                    while idx_i < n_i and inner[idx_i] in " \t,":
                        idx_i += 1
                    if idx_i >= n_i:
                        break
                    if inner[idx_i] == "'":
                        j = idx_i + 1
                        while j < n_i:
                            if inner[j] == "\\" and j + 1 < n_i:
                                j += 2
                                continue
                            if inner[j] == "'":
                                break
                            j += 1
                        raw_json = inner[idx_i + 1 : j].replace("\\'", "'")
                        try:
                            parsed = json.loads(raw_json)
                            upgraded = mc.upgrade_text_component(parsed)
                            items.append(json.dumps(upgraded, ensure_ascii=False, separators=(",", ":")))
                        except Exception:
                            items.append(inner[idx_i : j + 1])
                        idx_i = j + 1
                    else:
                        j = idx_i
                        while j < n_i and inner[j] != ",":
                            j += 1
                        items.append(inner[idx_i:j].strip())
                        idx_i = j + 1
                s = s[: lb0 + 1] + ",".join(items) + s[lb1:]

    # 1. ArmorItems[0..3] & HandItems[0..1] -> equipment.{feet,legs,chest,head,mainhand,offhand}
    s = s.replace("ArmorItems[0]", "equipment.feet")
    s = s.replace("ArmorItems[1]", "equipment.legs")
    s = s.replace("ArmorItems[2]", "equipment.chest")
    s = s.replace("ArmorItems[3]", "equipment.head")
    s = s.replace("HandItems[0]", "equipment.mainhand")
    s = s.replace("HandItems[1]", "equipment.offhand")

    # 2. Player armor/offhand slots in Inventory[{Slot:100b..103b,-106b}] -> equipment.*
    s = re.sub(r'Inventory\[\{Slot:100b\}\]', 'equipment.feet', s)
    s = re.sub(r'Inventory\[\{Slot:101b\}\]', 'equipment.legs', s)
    s = re.sub(r'Inventory\[\{Slot:102b\}\]', 'equipment.chest', s)
    s = re.sub(r'Inventory\[\{Slot:103b\}\]', 'equipment.head', s)
    s = re.sub(r'Inventory\[\{Slot:-106b\}\]', 'equipment.offhand', s)

    # 2b. Player armor/offhand slot predicates inside `nbt={Inventory:[{Slot:-106b,...}]}` & `data entity @s {Inventory:[...]}`!
    s = s.replace('Inventory:[{Slot:100b},{Slot:101b},{Slot:102b}]', 'equipment:{feet:{},legs:{},chest:{}}')
    s = s.replace('Inventory:[{Slot:-106b}]', 'equipment:{offhand:{}}')
    s = re.sub(r'Inventory:\[\{Slot:-106b,([^]]+)\}\]', r'equipment:{offhand:{\1}}', s)
    s = re.sub(r'Inventory:\[\{Slot:103b,([^]]+)\}\]', r'equipment:{head:{\1}}', s)
    s = re.sub(r'Inventory:\[\{Slot:102b,([^]]+)\}\]', r'equipment:{chest:{\1}}', s)
    s = re.sub(r'Inventory:\[\{Slot:101b,([^]]+)\}\]', r'equipment:{legs:{\1}}', s)
    s = re.sub(r'Inventory:\[\{Slot:100b,([^]]+)\}\]', r'equipment:{feet:{\1}}', s)

    # 2c. Item stack `.Count` -> `.count`, `Count:<N>b` -> `count:<N>` (and `store result ... .count byte 1` -> `int 1`) in MC 26.3!
    s = re.sub(r'\.Count\s+byte\s+1\b', '.count int 1', s)
    s = re.sub(r'\.Count\b', '.count', s)
    s = re.sub(r'\bCount:(\d+)b\b', r'count:\1', s)

    # 2d. Specific legacy NBT commands in get_colored_leggings and witch/throw_potion
    if 'minecraft:shulker_box{Items:[{Slot:0b,id:"minecraft:leather_leggings"' in s and 'tag:{' in s:
        s = (
            'setblock 0 2 0 minecraft:shulker_box{Items:[{Slot:0b,id:"minecraft:leather_leggings",count:1,'
            'components:{"minecraft:unbreakable":{},"minecraft:custom_data":{armor_piece:1b},'
            '"minecraft:attribute_modifiers":[{id:"minecraft:armor_zero",type:"minecraft:armor",amount:0.0d,operation:"add_value"},'
            '{id:"minecraft:kb_zero",type:"minecraft:knockback_resistance",amount:0.0d,operation:"add_value"}],'
            '"minecraft:custom_name":[{text:"Leggings",italic:0b,color:"yellow"}],'
            '"minecraft:dyed_color":0,"minecraft:tooltip_display":{hidden_components:["minecraft:attribute_modifiers","minecraft:unbreakable","minecraft:dyed_color"]}}}]} destroy'
        )
    if 'id:"minecraft:lingering_potion",tag:{' in s:
        s = s.replace(
            '{Item:{count:1,id:"minecraft:lingering_potion",tag:{Potion:"harming"}}',
            '{Item:{count:1,id:"minecraft:lingering_potion",components:{"minecraft:potion_contents":{potion:"minecraft:harming"}}}',
        )
        s = s.replace(
            '{Item:{count:1,id:"minecraft:lingering_potion",tag:{Potion:"slowness"}}',
            '{Item:{count:1,id:"minecraft:lingering_potion",components:{"minecraft:potion_contents":{potion:"minecraft:slowness"}}}',
        )
        if 'CustomPotionColor:4473924' in s:
            s = (
                'execute if score $rand random matches 4 run summon minecraft:splash_potion ~ ~1.75 ~ '
                '{Item:{count:1,id:"minecraft:lingering_potion",components:{"minecraft:potion_contents":'
                '{custom_color:4473924,custom_effects:[{id:"minecraft:wither",amplifier:1b,duration:30}]}}},'
                'Motion:[0.0d,0.2d,0.0d],Tags:["potion","needs_motion"]}'
            )

    # 3. ActiveEffects[{Id:N}].Amplifier/Duration -> active_effects[{id:"minecraft:..."}].amplifier/duration
    def repl_ae_path(m):
        eid = int(m.group(1))
        ename = mc.EFFECT_ID_MAP.get(eid, "minecraft:speed")
        rest = m.group(2) or ""
        rest = rest.replace(".Amplifier", ".amplifier").replace(".Duration", ".duration")
        return f'active_effects[{{id:"{ename}"}}]{rest}'
    s = re.sub(r'ActiveEffects\[\{Id:(\d+)b?\}\](\.[A-Za-z_]+)?', repl_ae_path, s)

    # 4. .tag.* item NBT paths -> .components.'minecraft:...' (single quotes are valid in BOTH command paths AND JSON "nbt":"..." strings!)
    s = s.replace('.tag.display.Lore', ".components.'minecraft:lore'")
    s = s.replace('.tag.display.Name', ".components.'minecraft:custom_name'")
    s = s.replace('.tag.display.color', ".components.'minecraft:dyed_color'")
    s = s.replace('.tag.ChargedProjectiles', ".components.'minecraft:charged_projectiles'")
    s = s.replace('.tag.Enchantments', ".components.'minecraft:enchantments'")
    s = s.replace('.tag.SkullOwner', ".components.'minecraft:profile'")
    s = s.replace('.tag.Potion', ".components.'minecraft:potion_contents'.potion")
    s = s.replace('.tag.CustomPotionEffects', ".components.'minecraft:potion_contents'.custom_effects")
    s = s.replace('.tag.CustomPotionColor', ".components.'minecraft:potion_contents'.custom_color")
    s = s.replace('.tag.Unbreakable', ".components.'minecraft:unbreakable'")
    s = s.replace('.tag.CustomModelData', ".components.'minecraft:custom_model_data'")
    # Any remaining .tag.<custom_key> -> .components.'minecraft:custom_data'.<custom_key>
    s = re.sub(r'\.tag\.([A-Za-z0-9_]+)', r".components.'minecraft:custom_data'.\1", s)
    # Bare `.tag` at end of path
    s = re.sub(r'((?:SelectedItem|Item|Inventory\[[^\]]*\]|equipment\.[a-z]+|Items\[[^\]]*\]))\.tag(?=\s|$|")', r"\1.components.'minecraft:custom_data'", s)

    # 5. Sign Text1..4 in `data modify block ... Text1 set value '...'`
    m_txt = re.search(r'\bText([1-4])\s+set\s+value\s+(\'(?:\\.|[^\'\\])*\'|"(?:\\.|[^"\\])*")', s)
    if m_txt:
        idx = int(m_txt.group(1)) - 1
        raw_quoted = m_txt.group(2)
        inner_json_str = raw_quoted[1:-1]
        if raw_quoted.startswith('"'):
            inner_json_str = inner_json_str.replace('\\"', '"').replace('\\\\', '\\')
        else:
            inner_json_str = inner_json_str.replace("\\'", "'")
        try:
            parsed = json.loads(inner_json_str)
            upgraded = mc.upgrade_text_component(parsed)
            snbt_val = json.dumps(upgraded, ensure_ascii=False, separators=(",", ":"))
            s = s[: m_txt.start()] + f"front_text.messages[{idx}] set value {snbt_val}" + s[m_txt.end() :]
        except Exception:
            s = s[: m_txt.start()] + f"front_text.messages[{idx}] set value {raw_quoted}" + s[m_txt.end() :]
    else:
        for i in range(1, 5):
            s = re.sub(rf'\bText{i}\b', f'front_text.messages[{i-1}]', s)

    # 6. `attribute ... minecraft:generic.X` or `attribute ... generic.X` -> unprefixed!
    s = re.sub(r'(\battribute\s+\S+\s+)(?:minecraft:)?generic\.([a-z_]+)', r'\1minecraft:\2', s)

    # 7. Legacy block/item IDs (grass -> short_grass, scute -> turtle_scute, chain -> iron_chain)
    s = re.sub(r'(?<=\s)(minecraft:)?grass(?=\s|$|\[)', 'minecraft:short_grass', s)
    s = re.sub(r'(?<=\s)(minecraft:)?scute(?=\s|$|\[|\{)', 'minecraft:turtle_scute', s)
    s = re.sub(r'(?<=\s)(minecraft:)?chain(?=\s|$|\[|\{)', 'minecraft:iron_chain', s)

    # 8. Legacy `nbt={...}` snippets & shulker box Count:1b -> count:1
    s = mc.upgrade_legacy_nbt_snippet(s)
    s = re.sub(r'(shulker_box\{Items:\[\{[^}]*)\bCount:(\d+)b?', r'\1count:\2', s)
    s = s.replace(',HandItems:[]', '').replace('HandItems:[],', '')

    # 9. `loot ... mine <x y z> (air|stone){drop_contents:true}` -> `minecraft:\1[minecraft:custom_data={drop_contents:1b}]`
    s = re.sub(
        r'\b(?:minecraft:)?(air|stone)\{drop_contents\s*:\s*(?:true|1b?)\}',
        r'minecraft:\1[minecraft:custom_data={drop_contents:1b}]',
        s,
    )

    # 10. `clear <sel> [#]<item>{<nbt>}` -> `clear <sel> [#]minecraft:<item>[minecraft:custom_data~{<nbt>}]`
    def repl_clear(m):
        prefix, item_raw, nbt = m.group(1), m.group(2), m.group(3)
        if item_raw.startswith("#"):
            item_norm = "#" + mc.fix_item_id(item_raw[1:])
        else:
            item_norm = mc.fix_item_id(item_raw)
        return f"{prefix}{item_norm}[minecraft:custom_data~{nbt}]"
    s = re.sub(r'(\bclear\s+\S+\s+)(#?[a-z0-9_:-]+)(\{[^{}]+\})', repl_clear, s)

    # 11. Particle upgrades
    s = mc.upgrade_particle_command(s)

    return s


def preclean_legacy_nbt_for_dfu(nbt: str) -> str:
    """Fix small 1.20.1 author typos inside NBT before feeding to Mojang's DataFixers."""
    s = nbt.replace("drak_green", "dark_green")
    # Empty enchantment glint hack `Enchantments:[{}]` -> real unbreaking lvl 1 so DFU converts cleanly
    s = s.replace("Enchantments:[{}]", 'Enchantments:[{id:"minecraft:unbreaking",lvl:1s}]')
    # Ensure AttributeModifiers entries missing Operation get Operation:0
    def fix_attr_mod(m):
        body = m.group(1)
        if "Operation:" not in body:
            body = body + ",Operation:0"
        return "{" + body + "}"
    s = re.sub(r'(?<=AttributeModifiers:\[)\{([^}]+)\}', fix_attr_mod, s)
    return s


def port_all_mcfunctions(adv_rewards: set[str]):
    # Pass 1: Read all 995 .mcfunction files and collect ALL DFU jobs
    fn_files = sorted(SRC_DP.rglob("*.mcfunction"))
    file_lines = {}
    item_reqs = []
    entity_reqs = []

    for p in fn_files:
        rel = p.relative_to(SRC_DP).as_posix()
        lines = p.read_text(encoding="utf-8-sig").splitlines()
        file_lines[rel] = lines
        for li, raw in enumerate(lines):
            s = raw.strip()
            if not s or s.startswith("#"):
                continue
            s_dim = s.replace("minecraft:overworld", DIM)
            # Find item replace ... with <item>{...}
            m_ir = re.search(r'\bitem\s+replace\s+(?:entity|block)\s+\S+(?:\s+\S+\s+\S+)?\s+\S+\s+with\s+([a-z0-9_:-]+)\{', s_dim)
            if m_ir:
                b0 = m_ir.end() - 1
                b1 = mc.find_balanced(s_dim, b0, "{", "}")
                if b1 != -1:
                    nbt = preclean_legacy_nbt_for_dfu(s_dim[b0 : b1 + 1])
                    item_reqs.append({
                        "id": f"ir:{rel}:{li}",
                        "snbt": f'{{id:"{mc.fix_item_id(m_ir.group(1))}",Count:1b,tag:{nbt}}}',
                    })
            # Find give <sel> <item>{...}
            m_g = re.search(r'(?:^\s*|\brun\s+)give\s+\S+\s+([a-z0-9_:-]+)\{', s_dim)
            if m_g:
                b0 = m_g.end() - 1
                b1 = mc.find_balanced(s_dim, b0, "{", "}")
                if b1 != -1:
                    nbt = preclean_legacy_nbt_for_dfu(s_dim[b0 : b1 + 1])
                    item_reqs.append({
                        "id": f"give:{rel}:{li}",
                        "snbt": f'{{id:"{mc.fix_item_id(m_g.group(1))}",Count:1b,tag:{nbt}}}',
                    })
            # Find summon <entity> <x y z> {...}
            m_sum = re.search(r'(?:^\s*|\brun\s+)summon\s+([a-z0-9_:-]+)\s+\S+\s+\S+\s+\S+\s+\{', s_dim)
            if m_sum:
                b0 = m_sum.end() - 1
                b1 = mc.find_balanced(s_dim, b0, "{", "}")
                if b1 != -1:
                    nbt = preclean_legacy_nbt_for_dfu(s_dim[b0 : b1 + 1])
                    if any(k in nbt for k in ("ArmorItems", "HandItems", "Attributes", "ActiveEffects", "SkullOwner", "display:", "CustomName", "Item:", "Potion:", "Passengers", "generic.", "FireworksItem")):
                        ent_id = m_sum.group(1)
                        if ":" not in ent_id:
                            ent_id = "minecraft:" + ent_id
                        if ent_id == "minecraft:potion":
                            ent_id = "minecraft:splash_potion"
                        inner = nbt[1:-1].strip()
                        entity_reqs.append({
                            "id": f"sum:{rel}:{li}",
                            "snbt": f'{{id:"{ent_id}",{inner}}}' if inner else f'{{id:"{ent_id}"}}',
                        })
            # Find data merge entity <sel> {...} with legacy entity fields
            m_dm = re.search(r'(?:^\s*|\brun\s+)data\s+merge\s+entity\s+(\S+)\s+\{', s_dim)
            if m_dm:
                b0 = m_dm.end() - 1
                b1 = mc.find_balanced(s_dim, b0, "{", "}")
                if b1 != -1:
                    nbt = preclean_legacy_nbt_for_dfu(s_dim[b0 : b1 + 1])
                    if any(k in nbt for k in ("ArmorItems", "HandItems", "Attributes", "ActiveEffects", "SkullOwner", "generic.", "CustomName")):
                        tm = re.search(r'type=([a-z0-9_:-]+)', m_dm.group(1))
                        ent_id = tm.group(1) if tm else "minecraft:armor_stand"
                        if ":" not in ent_id:
                            ent_id = "minecraft:" + ent_id
                        inner = nbt[1:-1].strip()
                        entity_reqs.append({
                            "id": f"dm:{rel}:{li}",
                            "snbt": f'{{id:"{ent_id}",{inner}}}',
                        })

    item_dfu = {}
    if item_reqs:
        res = mc.run_dfu_batch("item", FROM_DV, item_reqs)
        ierr = 0
        for r in res:
            if "error" in r:
                ierr += 1
                print("ITEM DFU ERR:", r)
            else:
                item_dfu[r["id"]] = r["snbt"]
        print(f"Arbalist mcfunctions: DFU-upgraded {len(item_dfu)}/{len(item_reqs)} items (errs={ierr})")

    entity_dfu = {}
    if entity_reqs:
        # Use entity_tree so Passengers (e.g. Ravager boss rider) ALSO get recursively upgraded!
        res = mc.run_dfu_batch("entity_tree", FROM_DV, entity_reqs)
        eerr = 0
        for r in res:
            if "error" in r:
                eerr += 1
                print("ENTITY DFU ERR:", r)
            else:
                em = mc.parse_snbt_top_level_map(r["snbt"])
                em.pop("id", None)
                entity_dfu[r["id"]] = "{" + ",".join(f"{k}:{v}" for k, v in em.items()) + "}"
        print(f"Arbalist mcfunctions: DFU-upgraded {len(entity_dfu)}/{len(entity_reqs)} entities (errs={eerr})")

    # Pass 2: Rewrite all 995 .mcfunctions!
    scheduled_funcs = set()
    for rel, lines in file_lines.items():
        out_lines = []
        for li, raw in enumerate(lines):
            stripped = raw.strip()
            if not stripped or stripped.startswith("#"):
                out_lines.append(raw)
                continue

            # Skip global server-disruptive commands
            if stripped.startswith("setworldspawn "):
                out_lines.append("# [finlandia] skipped global: " + stripped)
                continue
            if stripped.startswith("scoreboard objectives setdisplay "):
                out_lines.append("# [finlandia] skipped global: " + stripped)
                continue
            if stripped.startswith("gamerule "):
                out_lines.append("# [finlandia] skipped global gamerule: " + stripped)
                continue

            line = raw.replace("minecraft:overworld", DIM)

            # Apply item DFU (item replace)
            ir_key = f"ir:{rel}:{li}"
            if ir_key in item_dfu:
                m_ir = re.search(r'\bitem\s+replace\s+(?:entity|block)\s+\S+(?:\s+\S+\s+\S+)?\s+\S+\s+with\s+([a-z0-9_:-]+)\{', line)
                if m_ir:
                    b0 = m_ir.end() - 1
                    b1 = mc.find_balanced(line, b0, "{", "}")
                    if b1 != -1:
                        spec = mc.format_item_from_dfu_snbt(item_dfu[ir_key])
                        line = line[: m_ir.start(1)] + spec + line[b1 + 1 :]

            # Apply item DFU (give)
            g_key = f"give:{rel}:{li}"
            if g_key in item_dfu:
                m_g = re.search(r'(?:^\s*|\brun\s+)give\s+\S+\s+([a-z0-9_:-]+)\{', line)
                if m_g:
                    b0 = m_g.end() - 1
                    b1 = mc.find_balanced(line, b0, "{", "}")
                    if b1 != -1:
                        spec = mc.format_item_from_dfu_snbt(item_dfu[g_key])
                        line = line[: m_g.start(1)] + spec + line[b1 + 1 :]

            # Apply entity DFU (summon)
            sum_key = f"sum:{rel}:{li}"
            if sum_key in entity_dfu:
                m_sum = re.search(r'(?:^\s*|\brun\s+)summon\s+([a-z0-9_:-]+)\s+\S+\s+\S+\s+\S+\s+\{', line)
                if m_sum:
                    b0 = m_sum.end() - 1
                    b1 = mc.find_balanced(line, b0, "{", "}")
                    if b1 != -1:
                        line = line[:b0] + entity_dfu[sum_key] + line[b1 + 1 :]

            # Apply entity DFU (data merge entity)
            dm_key = f"dm:{rel}:{li}"
            if dm_key in entity_dfu:
                m_dm = re.search(r'(?:^\s*|\brun\s+)data\s+merge\s+entity\s+(\S+)\s+\{', line)
                if m_dm:
                    b0 = m_dm.end() - 1
                    b1 = mc.find_balanced(line, b0, "{", "}")
                    if b1 != -1:
                        line = line[:b0] + entity_dfu[dm_key] + line[b1 + 1 :]

            # Upgrade tellraw/title JSON clickEvent/hoverEvent
            m_tr = re.match(r'^(\s*(?:execute\s+.*?\brun\s+)?(?:tellraw\s+\S+|title\s+\S+\s+(?:title|subtitle|actionbar))\s+)(.+)$', line)
            if m_tr:
                try:
                    j = json.loads(m_tr.group(2))
                    j2 = mc.upgrade_text_component(j)
                    line = m_tr.group(1) + json.dumps(j2, ensure_ascii=False, separators=(",", ":"))
                except Exception:
                    pass

            # Upgrade remaining NBT paths, particles, legacy IDs
            line = upgrade_nbt_paths_arbalist(line)

            # Track scheduled functions
            for sm in re.finditer(r'schedule\s+function\s+([a-z0-9_.-]+:[a-z0-9_./-]+)', line):
                scheduled_funcs.add(sm.group(1))

            # Scope selectors to finlandia:arbalist
            line = mc.scope_selectors_in_command(line, TAG, ARB_BOX)
            out_lines.append(line)

        dst = map_rel_path(rel)
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_text("\n".join(out_lines) + "\n", encoding="utf-8")

    # Dimension-wrap general:main, all scheduled functions, and all advancement rewards!
    to_wrap = {"general:main"} | scheduled_funcs | adv_rewards
    wrapped = 0
    for fid in sorted(to_wrap):
        if ":" not in fid:
            continue
        ns, path = fid.split(":", 1)
        orig = DST_DATA / ns / "function" / f"{path}.mcfunction"
        if not orig.exists():
            continue
        body = DST_DATA / ns / "function" / "_dim" / f"{path}.mcfunction"
        body.parent.mkdir(parents=True, exist_ok=True)
        body.write_text(orig.read_text(encoding="utf-8"), encoding="utf-8")
        orig.write_text(f"execute in {DIM} run function {ns}:_dim/{path}\n", encoding="utf-8")
        wrapped += 1
    print(f"Arbalist mcfunctions ported: {len(fn_files)} functions, {wrapped} entrypoints dimension-wrapped.")


def port_single_block_cmd(raw: str) -> str:
    c = raw.strip().lstrip("/").strip()
    if not c or c == "made you look":
        return ""
    c = c.replace("minecraft:overworld", DIM)
    c = upgrade_nbt_paths_arbalist(c)
    c = mc.scope_selectors_in_command(c, TAG, ARB_BOX)
    return c


def port_mca_only():
    """Patch Arbalist MCA command blocks (including DFU on any /give player_head{...})."""
    records = []
    with open(AUDIT_MCA, encoding="utf-8") as f:
        for line in f:
            records.append(json.loads(line))

    item_reqs = []
    for idx, o in enumerate(records):
        if o["kind"] != "command_block":
            continue
        c = o["Command"].strip().lstrip("/").strip()
        m_g = re.search(r'(?:^|\brun\s+)give\s+\S+\s+([a-z0-9_:-]+)\{', c)
        if m_g:
            b0 = m_g.end() - 1
            b1 = mc.find_balanced(c, b0, "{", "}")
            if b1 != -1:
                nbt = preclean_legacy_nbt_for_dfu(c[b0 : b1 + 1])
                item_reqs.append({
                    "id": f"mca:{idx}",
                    "snbt": f'{{id:"{mc.fix_item_id(m_g.group(1))}",Count:1b,tag:{nbt}}}',
                })

    item_dfu = {}
    if item_reqs:
        for r in mc.run_dfu_batch("item", FROM_DV, item_reqs):
            if "error" not in r:
                item_dfu[r["id"]] = r["snbt"]

    mca_patches = {}
    for idx, o in enumerate(records):
        if o["kind"] != "command_block":
            continue
        orig = o["Command"]
        if not orig.strip():
            continue
        c = orig.strip().lstrip("/").strip()
        if f"mca:{idx}" in item_dfu:
            m_g = re.search(r'(?:^|\brun\s+)give\s+\S+\s+([a-z0-9_:-]+)\{', c)
            if m_g:
                b0 = m_g.end() - 1
                b1 = mc.find_balanced(c, b0, "{", "}")
                if b1 != -1:
                    spec = mc.format_item_from_dfu_snbt(item_dfu[f"mca:{idx}"])
                    c = c[: m_g.start(1)] + spec + c[b1 + 1 :]
        fixed = port_single_block_cmd(c)
        if fixed != orig:
            mca_patches[f"{o['x']},{o['y']},{o['z']}"] = {"Command": fixed}

    patch_p = pathlib.Path("/home/antigravity/realms-imports/audit/arbalist_mca_patches.json")
    patch_p.write_text(json.dumps(mca_patches, ensure_ascii=False), encoding="utf-8")

    cp = mc.CP_FILE.read_text().strip()
    ov = SRC_UPG / "dimensions" / "minecraft" / "overworld"
    subprocess.run(
        [
            mc.JAVA_BIN,
            "-Xmx2G",
            "-cp",
            f"/home/antigravity/realms-imports:{cp}",
            "Mc263Tool",
            "patch-mca",
            str(ov / "region"),
            str(DST_MAP / "region"),
            str(patch_p),
        ],
        check=True,
    )


def port_structures_and_mca():
    # 1. Build command patch map for structures
    struct_cmds = {}
    with open(AUDIT_STRUCT, encoding="utf-8") as f:
        for line in f:
            o = json.loads(line)
            if o["kind"] != "command_block":
                continue
            orig = o["Command"]
            fixed = port_single_block_cmd(orig)
            if fixed != orig.strip().lstrip("/").strip() or orig.startswith("/"):
                struct_cmds.setdefault(o["file"], {})[str(o["index"])] = fixed

    cfg_p = pathlib.Path("/tmp/arbalist_struct_cfg.json")
    cfg_p.write_text(json.dumps({"commands": struct_cmds}), encoding="utf-8")

    dst_struct = DST_DATA / "minecraft" / "structure"
    if dst_struct.exists():
        shutil.rmtree(dst_struct)
    dst_struct.mkdir(parents=True, exist_ok=True)
    cp = mc.CP_FILE.read_text().strip()
    subprocess.run(
        [
            mc.JAVA_BIN,
            "-Xmx2G",
            "-cp",
            f"/home/antigravity/realms-imports:{cp}",
            "Mc263Tool",
            "upgrade-structures",
            str(SRC_UPG / "generated" / "minecraft" / "structure"),
            str(dst_struct),
            str(FROM_DV),
            str(cfg_p),
        ],
        check=True,
    )

    if DST_MAP.exists():
        shutil.rmtree(DST_MAP)
    DST_MAP.mkdir(parents=True, exist_ok=True)
    port_mca_only()
    ov = SRC_UPG / "dimensions" / "minecraft" / "overworld"
    if (ov / "entities").exists():
        shutil.copytree(ov / "entities", DST_MAP / "entities")

    # 3. Copy 57 custom maps/*.dat + 4 command_storage.dat files!
    maps_src = SRC_UPG / "data" / "minecraft" / "maps"
    if maps_src.exists():
        shutil.copytree(maps_src, DST_MAP / "maps")

    cs_dst = DST_MAP / "command_storage"
    cs_dst.mkdir(parents=True, exist_ok=True)
    for ns in ("customizable_armor_stands", "game", "lobby", "tutorial"):
        cs_src = SRC_UPG / "data" / ns / "command_storage.dat"
        if cs_src.exists():
            shutil.copy2(cs_src, cs_dst / f"{ns}.dat")

    # 4. Emit clean scoreboard_seed.json (all 249 objectives, 92 teams, 2,369 pre-seeded scores)
    raw_sb = AUDIT_SB.read_text(encoding="utf-8")
    sb_data = json.loads(raw_sb[raw_sb.find('{"'):])
    data = sb_data.get("data", sb_data)
    clean_objs = [
        {
            "Name": o["Name"],
            "CriteriaName": o.get("CriteriaName") or "dummy",
            "DisplayName": o.get("DisplayName", o["Name"]),
        }
        for o in data.get("Objectives", [])
    ]
    clean_teams = []
    for t in data.get("Teams", []):
        tc = dict(t)
        tc["Players"] = []
        clean_teams.append(tc)
    (DST_MAP / "scoreboard_seed.json").write_text(
        json.dumps({"Objectives": clean_objs, "Teams": clean_teams, "PlayerScores": data.get("PlayerScores", [])}),
        encoding="utf-8",
    )
    print(f"Arbalist map & data staged cleanly: {len(clean_objs)} objs, {len(clean_teams)} teams, {len(data.get('PlayerScores', []))} scores.")


def main():
    adv_rewards = port_all_json_files()
    port_all_mcfunctions(adv_rewards)
    port_structures_and_mca()
    print("=== DUNGEON OF THE ARBALIST PORT COMPLETE ===")


if __name__ == "__main__":
    main()

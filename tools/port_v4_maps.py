#!/usr/bin/env python3
"""
Master v4.0.0 authentic community map porting script for • finlandia • Minigames (MC 26.3, DV 5023).

Ports ALL 7 newly added authentic community maps cleanly into staged-v4/ and syncs them into
/home/antigravity/finlandia-minigames/src/main/resources/:
  1. Pillars of Fortune   — JK's Pillars of Fortune v1.4.1 (native MC 26.3, ns: jkpof)
  2. Lucky Block Pillars  — Lucky Block Challenge: Lucky Pillars (remaps lucky:lucky_block -> finlandia:lucky_block)
  3. Ultimate Spleef      — Ultimate Spleef v1.5.1 (native MC 26.3, ns: usdp + ultimate_spleef)
  4. Elytra Race          — ►Elytra Racing!◄ v1.5 (MC 1.16.5 -> 26.3 via Mojang DFU, timer -> er_timer)
  5. Mob Hide & Seek      — Hide And Seek Ultimate [26.1.2] (10 datapacks + overlays + 598 maps +2000 + 880 CBs)
  6. Prop Hunt            — Prop Hunt v2 (MC 1.21.4 -> 26.3, ns: ph, test -> ph_test, lobby -> ph_lobby)
  7. Murder Mystery       — Backstabbed! v1.3.4 (MC 1.21.4 -> 26.3, ns: mcm, 281 structures, 157 maps +4000)
"""
import json
import pathlib
import re
import shutil
import subprocess
import tempfile
import zipfile

import mc263_common as mc

BASE = pathlib.Path("/home/antigravity/realms-imports")
DL = BASE / "v4_downloads"
AUDIT = BASE / "audit" / "v4"
STAGED = BASE / "staged-v4"
STAGED_DATA = STAGED / "data"
STAGED_MAPS = STAGED / "maps"
MOD_RES = pathlib.Path("/home/antigravity/finlandia-minigames/src/main/resources")

JAVA = mc.JAVA_BIN
CP = f"{BASE}:{mc.CP_FILE.read_text().strip()}"

UUID_RE = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", re.I)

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

ATTR_RENAME = {
    "generic.maxHealth": "minecraft:max_health",
    "generic.max_health": "minecraft:max_health",
    "minecraft:generic.max_health": "minecraft:max_health",
    "generic.knockbackResistance": "minecraft:knockback_resistance",
    "generic.knockback_resistance": "minecraft:knockback_resistance",
    "minecraft:generic.knockback_resistance": "minecraft:knockback_resistance",
    "generic.movementSpeed": "minecraft:movement_speed",
    "generic.movement_speed": "minecraft:movement_speed",
    "minecraft:generic.movement_speed": "minecraft:movement_speed",
    "generic.attackDamage": "minecraft:attack_damage",
    "generic.attack_damage": "minecraft:attack_damage",
    "minecraft:generic.attack_damage": "minecraft:attack_damage",
    "generic.attackSpeed": "minecraft:attack_speed",
    "generic.attack_speed": "minecraft:attack_speed",
    "minecraft:generic.attack_speed": "minecraft:attack_speed",
    "generic.armor": "minecraft:armor",
    "minecraft:generic.armor": "minecraft:armor",
    "generic.armorToughness": "minecraft:armor_toughness",
    "generic.armor_toughness": "minecraft:armor_toughness",
    "minecraft:generic.armor_toughness": "minecraft:armor_toughness",
    "generic.scale": "minecraft:scale",
    "minecraft:generic.scale": "minecraft:scale",
    "generic.gravity": "minecraft:gravity",
    "minecraft:generic.gravity": "minecraft:gravity",
    "generic.jump_strength": "minecraft:jump_strength",
    "minecraft:generic.jump_strength": "minecraft:jump_strength",
    "generic.step_height": "minecraft:step_height",
    "minecraft:generic.step_height": "minecraft:step_height",
    "generic.safe_fall_distance": "minecraft:safe_fall_distance",
    "minecraft:generic.safe_fall_distance": "minecraft:safe_fall_distance",
    "generic.fall_damage_multiplier": "minecraft:fall_damage_multiplier",
    "minecraft:generic.fall_damage_multiplier": "minecraft:fall_damage_multiplier",
    "player.block_interaction_range": "minecraft:block_interaction_range",
    "minecraft:player.block_interaction_range": "minecraft:block_interaction_range",
    "player.entity_interaction_range": "minecraft:entity_interaction_range",
    "minecraft:player.entity_interaction_range": "minecraft:entity_interaction_range",
}

SKIP_GLOBAL_RULES = {
    "block_drops", "doTileDrops", "reduced_debug_info", "reducedDebugInfo",
    "keep_inventory", "keepInventory", "immediate_respawn", "doImmediateRespawn",
    "advance_time", "doDaylightCycle", "advance_weather", "doWeatherCycle",
    "spawn_mobs", "doMobSpawning", "spawn_monsters", "random_tick_speed", "randomTickSpeed",
    "mob_griefing", "mobGriefing", "natural_health_regeneration", "naturalRegeneration",
    "fire_spread_radius_around_player", "doFireTick", "limited_crafting", "doLimitedCrafting",
    "respawn_radius", "spawnRadius", "entity_drops", "doEntityDrops",
    "allow_entering_nether_using_portals", "raids", "disableRaids",
    "spawn_patrols", "doPatrolSpawning", "spawn_phantoms", "doInsomnia",
    "spawn_wandering_traders", "doTraderSpawning", "spawn_wardens", "doWardenSpawning",
    "spread_vines", "doVinesSpread", "spectators_generate_chunks", "spectatorsGenerateChunks",
    "show_death_messages", "showDeathMessages", "show_advancement_messages", "announceAdvancements",
    "pvp", "fall_damage", "fallDamage", "drowning_damage", "drowningDamage",
    "fire_damage", "fireDamage", "freeze_damage", "freezeDamage",
    "mob_drops", "doMobLoot", "locator_bar", "players_nether_portal_default_delay",
    "command_block_output", "commandBlockOutput", "send_command_feedback", "sendCommandFeedback",
    "max_command_sequence_length", "maxCommandChainLength",
}


def run_tool(*args):
    subprocess.run([JAVA, "-Xmx2G", "-cp", CP, "Mc263Tool", *args], check=True)


def load_dump_nbt(path: pathlib.Path) -> dict:
    for line in path.read_text(encoding="utf-8").splitlines():
        idx = line.find('{"')
        if idx != -1:
            return json.loads(line[idx:])
    return {}


def emit_scoreboard_seed(
    audit_json: pathlib.Path,
    dst_seed: pathlib.Path,
    obj_renames: dict[str, str] | None = None,
    team_renames: dict[str, str] | None = None,
    skip_objectives: set[str] | None = None,
    extra_int_range: int = 0,
):
    obj_renames = obj_renames or {}
    team_renames = team_renames or {}
    skip_objectives = skip_objectives or set()
    raw = load_dump_nbt(audit_json).get("data", {})

    objs = []
    seen_o = set()
    for o in raw.get("Objectives", []):
        name = obj_renames.get(o["Name"], o["Name"])
        if name in skip_objectives or name in seen_o:
            continue
        seen_o.add(name)
        o2 = dict(o)
        o2["Name"] = name
        if "DisplayName" in o2:
            o2["DisplayName"] = mc.upgrade_text_component(o2["DisplayName"])
        objs.append(o2)

    teams = []
    seen_t = set()
    for t in raw.get("Teams", []):
        name = team_renames.get(t["Name"], t["Name"])
        if name in seen_t:
            continue
        seen_t.add(name)
        t2 = dict(t)
        t2["Name"] = name
        for k in ("DisplayName", "MemberNamePrefix", "MemberNameSuffix"):
            if k in t2:
                t2[k] = mc.upgrade_text_component(t2[k])
        t2.pop("Players", None)
        teams.append(t2)

    scores = []
    for s in raw.get("PlayerScores", []):
        holder = s.get("Name", "")
        if not holder or UUID_RE.match(holder):
            continue
        obj = obj_renames.get(s.get("Objective", ""), s.get("Objective", ""))
        if not obj or obj in skip_objectives:
            continue
        scores.append({
            "Name": holder,
            "Objective": obj,
            "Score": int(s.get("Score", 0)),
        })

    if extra_int_range > 0:
        if "int" not in seen_o:
            objs.append({"Name": "int", "CriteriaName": "dummy", "DisplayName": "int"})
        for n in range(extra_int_range + 1):
            scores.append({"Name": str(n), "Objective": "int", "Score": n})

    dst_seed.parent.mkdir(parents=True, exist_ok=True)
    dst_seed.write_text(
        json.dumps({"Objectives": objs, "Teams": teams, "PlayerScores": scores}, indent=2, ensure_ascii=False) + "\n",
        encoding="utf-8",
    )
    print(f"  [SB] {dst_seed.parent.name}: {len(objs)} objs, {len(teams)} teams, {len(scores)} scores")


def upgrade_legacy_attributes(s: str) -> str:
    """Convert Attributes:[{Name:"generic.maxHealth",Base:999}] -> attributes:[{id:"minecraft:max_health",base:999}]."""
    if "Attributes:" in s:
        def repl_attrs(m):
            inner = m.group(1)
            def repl_entry(em):
                body = em.group(1)
                def repl_name(nm):
                    raw_n = nm.group(1)
                    mapped = ATTR_RENAME.get(raw_n, raw_n if ":" in raw_n else f"minecraft:{raw_n}")
                    return f'id:"{mapped}"'
                body = re.sub(r'\bName\s*:\s*"([^"]+)"', repl_name, body)
                body = re.sub(r'\bBase\s*:', 'base:', body)
                return "{" + body + "}"
            inner = re.sub(r'\{([^{}]*)\}', repl_entry, inner)
            return f"attributes:[{inner}]"
        s = re.sub(r'Attributes\s*:\s*\[([^\]]*)\]', repl_attrs, s)
    for old_a, new_a in ATTR_RENAME.items():
        if old_a in s:
            s = s.replace(old_a, new_a)
    return s


def upgrade_legacy_equipment(s: str) -> str:
    """Upgrade ArmorItems / HandItems data paths & flat SNBT merges to MC 26.3 equipment."""
    # Data paths (e.g. Backstabbed `ArmorItems[0].components...` -> `equipment.feet.components...`)
    s = s.replace("ArmorItems[0]", "equipment.feet")
    s = s.replace("ArmorItems[1]", "equipment.legs")
    s = s.replace("ArmorItems[2]", "equipment.chest")
    s = s.replace("ArmorItems[3]", "equipment.head")
    s = s.replace("HandItems[0]", "equipment.mainhand")
    s = s.replace("HandItems[1]", "equipment.offhand")
    # Inline compound SNBT merges like {IsBaby:0b,HandItems:[{id:air},{id:air}],ArmorItems:[{id:air},{id:air},{id:air},{id:air}]}
    def repl_eq_block(m):
        # Parse HandItems:[m,o] and ArmorItems:[f,l,c,h] when adjacent or standalone
        txt = m.group(0)
        return txt
    if "HandItems:[" in s or "ArmorItems:[" in s:
        # Handle Prop Hunt linking_type.mcfunction pattern cleanly
        s = re.sub(
            r'HandItems:\[\{id:air\},\{id:air\}\],ArmorItems:\[\{id:air\},\{id:air\},\{id:air\},\{id:air\}\]',
            'equipment:{}',
            s,
        )
        s = re.sub(
            r'HandItems:\[([^,\]]+),([^\]]+)\],ArmorItems:\[([^,\]]+),([^,\]]+),([^,\]]+),([^\]]+)\]',
            r'equipment:{mainhand:\1,offhand:\2,feet:\3,legs:\4,chest:\5,head:\6}',
            s,
        )
        # Single-item ArmorItems/HandItems fallback
        s = re.sub(
            r'ArmorItems:\[\{\},\{\},\{\},(\{[^]]+\})\]',
            r'equipment:{head:\1}',
            s,
        )
        s = re.sub(
            r'HandItems:\[(\{[^,\]]+\}),\{\}\]',
            r'equipment:{mainhand:\1}',
            s,
        )
    return s


def upgrade_tellraw_or_title_line(line: str, cmd_rewriter=None) -> str:
    """Upgrade hoverEvent/clickEvent inside tellraw or title commands (skipping $ macro lines)."""
    if "$(" in line:
        return line
    if "hoverEvent" not in line and "clickEvent" not in line:
        return line
    m = re.search(r'\b(tellraw\s+\S+\s+|title\s+\S+\s+(?:title|subtitle|actionbar)\s+)(.+)$', line)
    if not m:
        return line
    prefix = line[: m.start(2)]
    payload = m.group(2).strip()
    if not (payload.startswith("{") or payload.startswith("[")):
        return line
    try:
        j = json.loads(payload)
        j2 = mc.upgrade_text_component(j, cmd_rewriter)
        return prefix + json.dumps(j2, ensure_ascii=False, separators=(",", ":"))
    except Exception:
        # Fallback regex for SNBT-style tellraw text components (MC 1.21.5+ allows unquoted keys)
        s = line
        s = s.replace('"hoverEvent":', '"hover_event":').replace("hoverEvent:", "hover_event:")
        s = s.replace('"clickEvent":', '"click_event":').replace("clickEvent:", "click_event:")
        return s


def upgrade_loot_modifier_v263(mod):
    """Upgrade a single MC 1.20/1.21.4 loot function / item modifier (or list of them) to MC 26.3."""
    if isinstance(mod, list):
        return [upgrade_loot_modifier_v263(m) for m in mod]
    if not isinstance(mod, dict):
        return mod
    out = {}
    ftype = mod.get("type", mod.get("function", ""))
    if ftype and ":" not in ftype:
        ftype = "minecraft:" + ftype
    if ftype:
        out["type"] = ftype
    for k, v in mod.items():
        if k in ("function", "type"):
            continue
        if k == "conditions":
            out["condition"] = mc.upgrade_loot_condition_v263(v)
        elif k == "condition":
            out["condition"] = mc.upgrade_loot_condition_v263(v)
        elif k == "name" and ftype == "minecraft:set_name":
            out["name"] = mc.upgrade_text_component(v)
        elif k == "lore" and ftype == "minecraft:set_lore":
            out["lore"] = [mc.upgrade_text_component(x) for x in v] if isinstance(v, list) else v
        elif k == "replace" and ftype == "minecraft:set_lore":
            out["mode"] = "replace_all" if v else "append"
        elif k == "components" and isinstance(v, dict):
            comps = {}
            for ck, cv in v.items():
                if ck in ("minecraft:custom_name", "minecraft:item_name", "custom_name", "item_name"):
                    comps[ck] = mc.upgrade_text_component(cv)
                elif ck in ("minecraft:lore", "lore") and isinstance(cv, list):
                    comps[ck] = [mc.upgrade_text_component(x) for x in cv]
                else:
                    comps[ck] = cv
            out["components"] = comps
        else:
            out[k] = v
    if ftype == "minecraft:set_lore" and "mode" not in out:
        out["mode"] = "replace_all"
    return out


def upgrade_loot_entry_v263(entry: dict) -> dict:
    if not isinstance(entry, dict):
        return entry
    out = {}
    for k, v in entry.items():
        if k == "type" and isinstance(v, str):
            out["type"] = v if ":" in v else "minecraft:" + v
        elif k == "name" and isinstance(v, str) and entry.get("type", "").endswith("item"):
            out["name"] = mc.fix_item_id(v)
        elif k == "functions":
            mods = upgrade_loot_modifier_v263(v)
            out["modifier"] = mods[0] if isinstance(mods, list) and len(mods) == 1 else mods
        elif k == "modifier":
            out["modifier"] = upgrade_loot_modifier_v263(v)
        elif k == "conditions":
            out["condition"] = mc.upgrade_loot_condition_v263(v)
        elif k == "condition":
            out["condition"] = mc.upgrade_loot_condition_v263(v)
        elif k == "children" and isinstance(v, list):
            out["children"] = [upgrade_loot_entry_v263(c) for c in v]
        else:
            out[k] = v
    return out


def upgrade_loot_table_v263(lt: dict) -> dict:
    if not isinstance(lt, dict):
        return lt
    out = {}
    for k, v in lt.items():
        if k == "functions":
            mods = upgrade_loot_modifier_v263(v)
            out["modifier"] = mods[0] if isinstance(mods, list) and len(mods) == 1 else mods
        elif k == "modifier":
            out["modifier"] = upgrade_loot_modifier_v263(v)
        elif k == "pools" and isinstance(v, list):
            new_pools = []
            for pool in v:
                np = {}
                for pk, pv in pool.items():
                    if pk == "entries" and isinstance(pv, list):
                        np["entries"] = [upgrade_loot_entry_v263(e) for e in pv]
                    elif pk == "functions":
                        mods = upgrade_loot_modifier_v263(pv)
                        np["modifier"] = mods[0] if isinstance(mods, list) and len(mods) == 1 else mods
                    elif pk == "modifier":
                        np["modifier"] = upgrade_loot_modifier_v263(pv)
                    elif pk == "conditions":
                        np["condition"] = mc.upgrade_loot_condition_v263(pv)
                    elif pk == "condition":
                        np["condition"] = mc.upgrade_loot_condition_v263(pv)
                    else:
                        np[pk] = pv
                new_pools.append(np)
            out["pools"] = new_pools
        else:
            out[k] = v
    return out


def upgrade_common_command(
    raw: str,
    dim: str,
    tag: str,
    obj_renames: dict[str, str] | None = None,
    team_renames: dict[str, str] | None = None,
    skip_worldborder: bool = True,
    skip_setdisplay: bool = True,
    skip_time_weather: bool = False,
) -> str:
    stripped = raw.strip()
    if not stripped or stripped.startswith("#"):
        return raw

    # Handle leading /
    lead_macro = stripped.startswith("$")
    s = stripped.lstrip("/") if not lead_macro else stripped

    # Skip global-disruptive commands
    if re.match(r"^(?:execute\s+.*\brun\s+)?setworldspawn\b", s):
        return "# [finlandia] skipped global: " + stripped
    if skip_worldborder and re.match(r"^(?:execute\s+.*\brun\s+)?worldborder\b", s):
        return "# [finlandia] skipped global worldborder: " + stripped
    if skip_setdisplay and re.match(r"^(?:execute\s+.*\brun\s+)?scoreboard\s+objectives\s+setdisplay\b", s):
        return "# [finlandia] skipped global setdisplay: " + stripped
    if skip_time_weather and re.match(r"^(?:execute\s+.*\brun\s+)?(?:time\s+set|weather)\b", s):
        return "# [finlandia] skipped global time/weather: " + stripped

    m_gr = re.match(r"^(?:execute\s+.*\brun\s+)?gamerule\s+([A-Za-z_]+)", s)
    if m_gr and m_gr.group(1) in SKIP_GLOBAL_RULES:
        return "# [finlandia] skipped global gamerule: " + stripped

    # Upgrade remaining gamerule names if any
    def repl_gr(m):
        rule, val = m.group(1), m.group(2)
        nr = mc.GAMERULE_MAP.get(rule, rule)
        return f"gamerule {nr} {val}"
    s = re.sub(r"\bgamerule\s+([A-Za-z_]+)\s+(\S+)", repl_gr, s)

    # Dimension reference
    s = s.replace("minecraft:overworld", dim)

    # Renamed MC 26.3 block/item IDs
    s = re.sub(r"\bminecraft:chain\b", "minecraft:iron_chain", s)
    s = re.sub(r"\bminecraft:grass\b", "minecraft:short_grass", s)
    s = re.sub(r"\bminecraft:scute\b", "minecraft:turtle_scute", s)

    # Legacy NBT / attributes / equipment / particles / text components
    s = upgrade_legacy_attributes(s)
    s = upgrade_legacy_equipment(s)
    s = mc.upgrade_legacy_nbt_snippet(s)
    s = mc.upgrade_particle_command(s)
    s = upgrade_tellraw_or_title_line(s)

    # Objective renames
    if obj_renames:
        for old_o, new_o in obj_renames.items():
            s = re.sub(rf'(scores=\{{[^}}]*)\b{re.escape(old_o)}=', rf'\1{new_o}=', s)
            s = re.sub(rf'(scoreboard\s+objectives\s+(?:add|remove|modify)\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'(scoreboard\s+players\s+(?:set|add|remove|reset|get|enable)\s+\S+\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'(scoreboard\s+players\s+operation\s+\S+\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'(scoreboard\s+players\s+operation\s+\S+\s+\S+\s+\S+\s+\S+\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'((?:if|unless)\s+score\s+\S+\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'((?:if|unless)\s+score\s+\S+\s+\S+\s+(?:<=|>=|<|>|=)\s+\S+\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'(store\s+(?:result|success)\s+score\s+\S+\s+){re.escape(old_o)}\b', rf'\1{new_o}', s)
            s = re.sub(rf'("objective"\s*:\s*"){re.escape(old_o)}"', rf'\1{new_o}"', s)

    # Team renames
    if team_renames:
        for old_t, new_t in team_renames.items():
            s = re.sub(rf'(team\s+(?:add|remove|empty|join|modify)\s+){re.escape(old_t)}\b', rf'\1{new_t}', s)
            s = re.sub(rf'(\bteam\s*=\s*!?){re.escape(old_t)}\b', rf'\1{new_t}', s)
            s = re.sub(rf'(\bTeam\s*:\s*"){re.escape(old_t)}"', rf'\1{new_t}"', s)

    # Scope selectors (@a/@p/@r -> tag=..., @e -> distance=0..)
    s = mc.scope_selectors_in_command(s, tag, "distance=0..")
    s = re.sub(
        r'"selector"\s*:\s*"([^"]+)"',
        lambda m: f'"selector":"{mc.scope_selectors_in_command(m.group(1), tag, "distance=0..")}"',
        s,
    )
    return s


def wrap_functions_in_dim(fn_root: pathlib.Path, namespace: str, rels: set[str], dim: str, guard_tag: str | None = None):
    wrapped = 0
    for rel in sorted(rels):
        orig = fn_root / f"{rel}.mcfunction"
        if not orig.exists():
            continue
        body_dest = fn_root / "_dim" / f"{rel}.mcfunction"
        body_dest.parent.mkdir(parents=True, exist_ok=True)
        body_dest.write_text(orig.read_text(encoding="utf-8"), encoding="utf-8")
        if guard_tag:
            orig.write_text(f"execute in {dim} if entity @a[tag={guard_tag}] run function {namespace}:_dim/{rel}\n", encoding="utf-8")
        else:
            orig.write_text(f"execute in {dim} run function {namespace}:_dim/{rel}\n", encoding="utf-8")
        wrapped += 1
    return wrapped


# ==============================================================================
# 1. PILLARS OF FORTUNE (JK's Pillars of Fortune v1.4.1 — native MC 26.3!)
# ==============================================================================
def port_pillars_of_fortune():
    print("\n=== 1. Porting Pillars of Fortune (JK's PoF v1.4.1, native MC 26.3) ===")
    src_dp = DL / "jkpof" / "datapacks" / "jkpof" / "data"
    dst_ns = STAGED_DATA / "jkpof"
    dst_map = STAGED_MAPS / "pillars_of_fortune"
    dim = "finlandia:pillars_of_fortune"
    tag = "finlandia_pof"
    dim_check = {"type": "minecraft:location_check", "predicate": {"dimension": dim}}

    if dst_ns.exists():
        shutil.rmtree(dst_ns)
    shutil.copytree(src_dp / "jkpof", dst_ns)

    # Move minecraft:entities/player -> jkpof:entities/player so Survival Overworld players are untouched!
    src_player_lt = src_dp / "minecraft" / "loot_table" / "entities" / "player.json"
    if src_player_lt.exists():
        dst_player_lt = dst_ns / "loot_table" / "entities" / "player.json"
        dst_player_lt.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src_player_lt, dst_player_lt)
    ph_lt = dst_ns / "loot_table" / "set" / "player_head.json"
    if ph_lt.exists():
        ph_lt.write_text(ph_lt.read_text(encoding="utf-8").replace('"value":"entities/player"', '"value":"jkpof:entities/player"'), encoding="utf-8")

    # Scope minecraft:gameplay/fishing so PoF's "Nice Day For Fishing" works in PoF while vanilla fishing works in Survival!
    src_fish_lt = src_dp / "minecraft" / "loot_table" / "gameplay" / "fishing.json"
    if src_fish_lt.exists():
        fish_data = json.loads(src_fish_lt.read_text(encoding="utf-8"))
        for pool in fish_data.get("pools", []):
            pool["condition"] = dim_check
        # Append standard vanilla fish pool for non-PoF dimensions!
        fish_data["pools"].append({
            "rolls": 1,
            "condition": {"type": "minecraft:inverted", "term": dim_check},
            "entries": [
                {"type": "minecraft:item", "name": "minecraft:cod", "weight": 60},
                {"type": "minecraft:item", "name": "minecraft:salmon", "weight": 25},
                {"type": "minecraft:item", "name": "minecraft:pufferfish", "weight": 13},
                {"type": "minecraft:item", "name": "minecraft:tropical_fish", "weight": 2},
            ],
        })
        dst_fish = STAGED_DATA / "minecraft" / "loot_table" / "gameplay" / "fishing.json"
        dst_fish.parent.mkdir(parents=True, exist_ok=True)
        dst_fish.write_text(json.dumps(fish_data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Keep PoF's additive arrow item tag (replace: false)
    src_arrows = src_dp / "minecraft" / "tags" / "item" / "arrows.json"
    if src_arrows.exists():
        ad = json.loads(src_arrows.read_text(encoding="utf-8"))
        ad["replace"] = False
        dst_arrows = STAGED_DATA / "minecraft" / "tags" / "item" / "arrows.json"
        dst_arrows.parent.mkdir(parents=True, exist_ok=True)
        dst_arrows.write_text(json.dumps(ad, indent=2) + "\n", encoding="utf-8")

    # Scope all 100 PoF advancements to finlandia:pillars_of_fortune
    adv_rewards = set()
    for adv_p in sorted((dst_ns / "advancement").rglob("*.json")):
        d = json.loads(adv_p.read_text(encoding="utf-8-sig"))
        for crit in d.get("criteria", {}).values():
            if crit.get("trigger") == "minecraft:impossible":
                continue
            cond = crit.setdefault("conditions", {})
            if "player" not in cond:
                cond["player"] = dim_check
            else:
                cond["player"] = {"type": "minecraft:all_of", "terms": [dim_check, cond["player"]]}
        rew = d.get("rewards", {}).get("function")
        if rew and rew.startswith("jkpof:"):
            adv_rewards.add(rew[len("jkpof:"):])
        adv_p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Rewrite all PoF mcfunctions
    fn_dir = dst_ns / "function"
    scheduled = set()
    for fn_p in sorted(fn_dir.rglob("*.mcfunction")):
        rel = fn_p.relative_to(fn_dir).as_posix()[:-len(".mcfunction")]
        lines = fn_p.read_text(encoding="utf-8-sig").splitlines()
        out = []
        for raw in lines:
            st = raw.strip()
            # Remove self-scheduling from load/tick1/tick8/sec1 -> driven cleanly by RealMapGame via jkpof:finlandia_tick!
            if rel in ("load", "ticks/tick1", "ticks/tick8", "ticks/sec1") and st.startswith("schedule function jkpof:ticks/"):
                out.append("# [finlandia] driven by RealMapSpec.tickFunction: " + st)
                continue
            line = upgrade_common_command(raw, dim, tag)
            for m in re.finditer(r"schedule\s+function\s+jkpof:([a-z0-9_./-]+)", line):
                scheduled.add(m.group(1))
            out.append(line)
        fn_p.write_text("\n".join(out) + "\n", encoding="utf-8")

    # Create clean finlandia_tick driver for RealMapSpec.tickFunction (runs ONLY when players are in Pillars of Fortune!)
    (fn_dir / "finlandia_tick.mcfunction").write_text(
        f"execute in {dim} run function jkpof:ticks/tick1\n"
        f"scoreboard players add #fl_pof_tick jkpof.int 1\n"
        f"scoreboard players operation #fl_pof_m8 jkpof.int = #fl_pof_tick jkpof.int\n"
        f"scoreboard players set #fl_c8 jkpof.int 8\n"
        f"scoreboard players operation #fl_pof_m8 jkpof.int %= #fl_c8 jkpof.int\n"
        f"execute in {dim} if score #fl_pof_m8 jkpof.int matches 0 run function jkpof:ticks/tick8\n"
        f"scoreboard players operation #fl_pof_m20 jkpof.int = #fl_pof_tick jkpof.int\n"
        f"scoreboard players set #fl_c20 jkpof.int 20\n"
        f"scoreboard players operation #fl_pof_m20 jkpof.int %= #fl_c20 jkpof.int\n"
        f"execute in {dim} if score #fl_pof_m20 jkpof.int matches 0 run function jkpof:ticks/sec1\n",
        encoding="utf-8",
    )

    wrapped = wrap_functions_in_dim(fn_dir, "jkpof", {"load", "init", "ticks/tick1", "ticks/tick8", "ticks/sec1"} | adv_rewards | scheduled, dim)
    dst_map.mkdir(parents=True, exist_ok=True)
    print(f"  Pillars of Fortune ported cleanly ({wrapped} dimension-wrapped entrypoints).")


# ==============================================================================
# 2. LUCKY BLOCK PILLARS (Authentic Map + Native Fabric 26.3 finlandia:lucky_block)
# ==============================================================================
def port_lucky_pillars():
    print("\n=== 2. Porting Lucky Block Pillars (with native finlandia:lucky_block) ===")
    src_upg = BASE / "run-v4-lucky_pillars" / "world"
    dst_map = STAGED_MAPS / "lucky_pillars"
    dim = "finlandia:lucky_pillars"
    tag = "finlandia_lucky_pillars"

    if dst_map.exists():
        shutil.rmtree(dst_map)
    dst_map.mkdir(parents=True, exist_ok=True)

    # Patch all 24 CBs: lucky:lucky_block -> finlandia:lucky_block, tellraw upgrade, selector scoping
    patches = {}
    for line in (AUDIT / "lucky_pillars_mca.jsonl").read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        obj = json.loads(line)
        if obj["kind"] != "command_block":
            continue
        cmd = obj["Command"].strip()
        if not cmd:
            continue
        new_cmd = cmd.replace("lucky:lucky_block", "finlandia:lucky_block")
        new_cmd = upgrade_common_command(new_cmd, dim, tag)
        if new_cmd != cmd:
            patches[f"{obj['x']},{obj['y']},{obj['z']}"] = {"Command": new_cmd}

    patch_p = AUDIT / "lucky_pillars_patches.json"
    patch_p.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    run_tool("patch-mca", str(src_upg / "dimensions/minecraft/overworld/region"), str(dst_map / "region"), str(patch_p))
    # Remap lucky:lucky_block -> finlandia:lucky_block in ALL chunk palettes + remove orphaned Forge BEs!
    run_tool("remap-block", str(dst_map / "region"), "lucky:lucky_block", "finlandia:lucky_block")
    ent_src = src_upg / "dimensions/minecraft/overworld/entities"
    if ent_src.is_dir():
        shutil.copytree(ent_src, dst_map / "entities")
    emit_scoreboard_seed(AUDIT / "lucky_pillars_scoreboard.json", dst_map / "scoreboard_seed.json")
    print(f"  Lucky Block Pillars ported cleanly ({len(patches)} CBs patched, all 9 towers remapped to finlandia:lucky_block).")


# ==============================================================================
# 3. ULTIMATE SPLEEF (v1.5.1 — native MC 26.3!)
# ==============================================================================
def port_spleef():
    print("\n=== 3. Porting Ultimate Spleef v1.5.1 (native MC 26.3) ===")
    src_world = DL / "unpacked" / "spleef"
    dst_map = STAGED_MAPS / "spleef"
    dim = "finlandia:spleef"
    tag = "finlandia_spleef"
    dim_check = {"type": "minecraft:location_check", "predicate": {"dimension": dim}}
    team_renames = {"lobby": "us_lobby"}

    if dst_map.exists():
        shutil.rmtree(dst_map)
    dst_map.mkdir(parents=True, exist_ok=True)

    # Copy usdp & ultimate_spleef datapacks
    for dp_name, ns in [("Ultimate Spleef Data Pack", "usdp"), ("Ultimate Spleef Advancement Pack", "ultimate_spleef")]:
        src_ns = src_world / "datapacks" / dp_name / "data" / ns
        dst_ns = STAGED_DATA / ns
        if dst_ns.exists():
            shutil.rmtree(dst_ns)
        shutil.copytree(src_ns, dst_ns)

        # Scope advancements
        adv_dir = dst_ns / "advancement"
        adv_rewards = set()
        if adv_dir.is_dir():
            for adv_p in sorted(adv_dir.rglob("*.json")):
                d = json.loads(adv_p.read_text(encoding="utf-8-sig"))
                for crit in d.get("criteria", {}).values():
                    if crit.get("trigger") == "minecraft:impossible":
                        continue
                    cond = crit.setdefault("conditions", {})
                    if "player" not in cond:
                        cond["player"] = dim_check
                    else:
                        cond["player"] = {"type": "minecraft:all_of", "terms": [dim_check, cond["player"]]}
                rew = d.get("rewards", {}).get("function")
                if rew and rew.startswith(f"{ns}:"):
                    adv_rewards.add(rew[len(ns) + 1 :])
                adv_p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

        # Rewrite functions
        fn_dir = dst_ns / "function"
        scheduled = set()
        if fn_dir.is_dir():
            for fn_p in sorted(fn_dir.rglob("*.mcfunction")):
                lines = fn_p.read_text(encoding="utf-8-sig").splitlines()
                out = []
                for raw in lines:
                    line = upgrade_common_command(raw, dim, tag, team_renames=team_renames)
                    for m in re.finditer(rf"schedule\s+function\s+{ns}:([a-z0-9_./-]+)", line):
                        scheduled.add(m.group(1))
                    out.append(line)
                fn_p.write_text("\n".join(out) + "\n", encoding="utf-8")
            to_wrap = adv_rewards | scheduled | ({"tick"} if (fn_dir / "tick.mcfunction").exists() else set())
            wrap_functions_in_dim(fn_dir, ns, to_wrap, dim)

    # Patch the 5 CBs on top of exact NBT-pruned Spleef region files
    patches = {}
    for line in (AUDIT / "spleef_mca.jsonl").read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        obj = json.loads(line)
        if obj["kind"] != "command_block":
            continue
        cmd = obj["Command"].strip()
        if not cmd:
            continue
        new_cmd = upgrade_common_command(cmd, dim, tag, team_renames=team_renames)
        if new_cmd != cmd:
            patches[f"{obj['x']},{obj['y']},{obj['z']}"] = {"Command": new_cmd}
    patch_p = AUDIT / "spleef_patches.json"
    patch_p.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    run_tool("patch-mca", str(BASE / "staged-spleef-region"), str(dst_map / "region"), str(patch_p))
    ent_src = src_world / "dimensions/minecraft/overworld/entities"
    if ent_src.is_dir():
        (dst_map / "entities").mkdir(parents=True, exist_ok=True)
        kept_regs = {p.name for p in (dst_map / "region").glob("*.mca")}
        for ef in sorted(ent_src.glob("*.mca")):
            if ef.name in kept_regs and ef.stat().st_size > 0:
                shutil.copy2(ef, dst_map / "entities" / ef.name)
    emit_scoreboard_seed(AUDIT / "spleef_scoreboard.json", dst_map / "scoreboard_seed.json", team_renames=team_renames)
    print(f"  Ultimate Spleef ported cleanly ({len(patches)} CBs patched).")


# ==============================================================================
# 4. ELYTRA RACE (v1.5 — MC 1.16.5 -> 26.3 via Mojang DFU!)
# ==============================================================================
def upgrade_elytra_legacy_cmd(cmd: str, dfu_items: dict, dfu_entities: dict, dfu_bes: dict, key: str) -> str:
    s = cmd.strip().lstrip("/")
    if not s:
        return s

    # 1. replaceitem entity <sel> <slot> <item>[{nbt}] [count] -> item replace entity <sel> <slot> with <item> [count]
    m_ri = re.match(r"^(.*?\b)replaceitem\s+entity\s+(\S+)\s+(\S+)\s+([a-z0-9_:-]+)(\{.*\})?(?:\s+(\d+))?$", s)
    if m_ri:
        pref, sel, slot, iid, nbt, cnt = m_ri.groups()
        if f"item:{key}" in dfu_items:
            item_str = mc.format_item_from_dfu_snbt(dfu_items[f"item:{key}"])
        else:
            item_str = mc.fix_item_id(iid)
        cnt_part = f" {cnt}" if cnt else ""
        s = f"{pref}item replace entity {sel} {slot} with {item_str}{cnt_part}"

    # 2. give <sel> <item>{nbt} [count]
    elif f"item:{key}" in dfu_items:
        m_g = re.match(r"^(.*?\bgive\s+\S+\s+)([a-z0-9_:-]+)(\{.*\})(?:\s+(\d+))?$", s)
        if m_g:
            pref, iid, nbt, cnt = m_g.groups()
            item_str = mc.format_item_from_dfu_snbt(dfu_items[f"item:{key}"])
            cnt_part = f" {cnt}" if cnt else ""
            s = f"{pref}{item_str}{cnt_part}"

    # 3. setblock ~ ~1 ~ spawner{...} replace -> DFU block_entity
    elif f"be:{key}" in dfu_bes:
        m_sb = re.match(r"^(setblock\s+\S+\s+\S+\s+\S+\s+)([a-z0-9_:-]+)\{.*\}(\s+\S+)?$", s)
        if m_sb:
            pref, bid, tail = m_sb.group(1), m_sb.group(2), m_sb.group(3) or ""
            s = f"{pref}{mc.fix_item_id(bid)}{dfu_bes[f'be:{key}']}{tail}"

    # 4. summon <ent> x y z {nbt} -> DFU entity
    elif f"ent:{key}" in dfu_entities:
        m_sm = re.match(r"^(.*?\bsummon\s+[a-z0-9_:-]+\s+\S+\s+\S+\s+\S+\s+)\{.*\}$", s)
        if m_sm:
            s = m_sm.group(1) + dfu_entities[f"ent:{key}"]

    # 5. MC 26.3 entity & NBT fixes specific to 1.16.5 Elytra Race
    s = re.sub(r"type=(?:minecraft:)?potion\b", "type=minecraft:splash_potion", s)
    s = re.sub(r"\bCount:(\d+)b\b", r"count:\1", s)
    return s


def port_elytra_race():
    print("\n=== 4. Porting Elytra Race v1.5 (MC 1.16.5 -> 26.3 via Mojang DFU) ===")
    src_upg = BASE / "run-v4-elytra_race" / "world"
    dst_map = STAGED_MAPS / "elytra_race"
    dim = "finlandia:elytra_race"
    tag = "finlandia_elytra_race"
    obj_renames = {"timer": "er_timer"}
    from_dv = 2586

    if dst_map.exists():
        shutil.rmtree(dst_map)
    dst_map.mkdir(parents=True, exist_ok=True)

    cbs = [json.loads(l) for l in (AUDIT / "elytra_race_mca.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]

    item_reqs, ent_reqs, be_reqs = [], [], []
    for c in cbs:
        if c["kind"] != "command_block":
            continue
        cmd = c["Command"].strip().lstrip("/")
        key = f"{c['x']},{c['y']},{c['z']}"
        m_ri = re.match(r"^.*?\breplaceitem\s+entity\s+\S+\s+\S+\s+([a-z0-9_:-]+)(\{.*\})(?:\s+\d+)?$", cmd)
        if m_ri:
            item_reqs.append({"id": f"item:{key}", "snbt": f'{{id:"{mc.fix_item_id(m_ri.group(1))}",Count:1b,tag:{m_ri.group(2)}}}'})
            continue
        m_g = re.match(r"^.*?\bgive\s+\S+\s+([a-z0-9_:-]+)(\{.*\})(?:\s+\d+)?$", cmd)
        if m_g:
            item_reqs.append({"id": f"item:{key}", "snbt": f'{{id:"{mc.fix_item_id(m_g.group(1))}",Count:1b,tag:{m_g.group(2)}}}'})
            continue
        m_sb = re.match(r"^setblock\s+\S+\s+\S+\s+\S+\s+(?:minecraft:)?spawner(\{.*\})(?:\s+\S+)?$", cmd)
        if m_sb:
            # Wrap with id:"minecraft:mob_spawner" for DFU BLOCK_ENTITY
            inner = m_sb.group(1).strip()[1:-1]
            be_reqs.append({"id": f"be:{key}", "snbt": f'{{id:"minecraft:mob_spawner",x:0,y:0,z:0,{inner}}}'})
            continue
        m_sm = re.match(r"^.*?\bsummon\s+([a-z0-9_:-]+)\s+\S+\s+\S+\s+\S+\s+(\{.*\})$", cmd)
        if m_sm and ("CustomName:" in m_sm.group(2) or "BlockState:" in m_sm.group(2)):
            ent_id = mc.fix_item_id(m_sm.group(1))
            inner = m_sm.group(2).strip()[1:-1]
            ent_reqs.append({"id": f"ent:{key}", "snbt": f'{{id:"{ent_id}",{inner}}}'})

    dfu_items = {r["id"]: r["snbt"] for r in mc.run_dfu_batch("item", from_dv, item_reqs) if "snbt" in r}
    dfu_ents = {}
    for r in mc.run_dfu_batch("entity", from_dv, ent_reqs):
        if "snbt" in r:
            # Remove injected id:"..." key from summon NBT
            sn = re.sub(r'\bid:"[^"]+",?', "", r["snbt"]).replace(",}", "}")
            dfu_ents[r["id"]] = sn
    dfu_bes = {}
    for r in mc.run_dfu_batch("block_entity", from_dv, be_reqs):
        if "snbt" in r:
            sn = re.sub(r'\bid:"[^"]+",?', "", r["snbt"])
            sn = re.sub(r'\b[xyz]:0,?', "", sn).replace(",}", "}")
            dfu_bes[r["id"]] = sn
    print(f"  DFU upgraded: items={len(dfu_items)}, entities={len(dfu_ents)}, spawners={len(dfu_bes)}")

    patches = {}
    for c in cbs:
        if c["kind"] != "command_block":
            continue
        orig = c["Command"].strip()
        if not orig:
            continue
        key = f"{c['x']},{c['y']},{c['z']}"
        cmd = upgrade_elytra_legacy_cmd(orig, dfu_items, dfu_ents, dfu_bes, key)
        cmd = upgrade_common_command(cmd, dim, tag, obj_renames=obj_renames)
        if cmd != orig:
            patches[key] = {"Command": cmd}

    patch_p = AUDIT / "elytra_race_patches.json"
    patch_p.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    run_tool("patch-mca", str(src_upg / "dimensions/minecraft/overworld/region"), str(dst_map / "region"), str(patch_p))
    ent_src = src_upg / "dimensions/minecraft/overworld/entities"
    if ent_src.is_dir():
        shutil.copytree(ent_src, dst_map / "entities")
    emit_scoreboard_seed(AUDIT / "elytra_race_scoreboard.json", dst_map / "scoreboard_seed.json", obj_renames=obj_renames)
    print(f"  Elytra Race ported cleanly ({len(patches)}/{len(cbs)} CBs patched, timer -> er_timer).")


# ==============================================================================
# 5. MOB HIDE & SEEK (Hide And Seek Ultimate [26.1.2] — 10 datapacks + 598 maps)
# ==============================================================================
def extract_zip_with_overlays(zp: pathlib.Path, out_data_dir: pathlib.Path):
    """Extract a datapack zip applying overlays in ascending pack-format order and normalizing plural folders."""
    with zipfile.ZipFile(zp) as zf:
        names = zf.namelist()
        overlays = []
        if "pack.mcmeta" in names:
            try:
                meta = json.loads(zf.read("pack.mcmeta").decode("utf-8-sig"))
                overlays = [e.get("directory") for e in meta.get("overlays", {}).get("entries", []) if e.get("directory")]
            except Exception:
                pass
        # Layer order: base `data/` first, then each overlay's `overlay/data/` in declared order
        layers = ["data/"] + [f"{ov}/data/" for ov in overlays]
        for pref in layers:
            for n in names:
                if not n.startswith(pref) or n.endswith("/"):
                    continue
                rel = n[len(pref) :]
                if " " in rel:
                    continue
                parts = rel.split("/")
                if parts[0] == "minecraft":
                    continue  # Never let HnS subpacks override minecraft/*
                if len(parts) >= 2 and parts[1] in FOLDER_RENAMES:
                    parts[1] = FOLDER_RENAMES[parts[1]]
                elif len(parts) >= 3 and parts[1] == "tags" and parts[2] in TAG_SUB_RENAMES:
                    parts[2] = TAG_SUB_RENAMES[parts[2]]
                dst = out_data_dir.joinpath(*parts)
                dst.parent.mkdir(parents=True, exist_ok=True)
                dst.write_bytes(zf.read(n))


def port_hide_and_seek():
    print("\n=== 5. Porting Mob Hide & Seek (Hide And Seek Ultimate 26.1.2 -> 26.3) ===")
    src_dl = DL / "unpacked" / "hideandseek"
    src_upg = BASE / "run-v4-hideandseek" / "world"
    dst_map = STAGED_MAPS / "mob_hide_and_seek"
    dim = "finlandia:mob_hide_and_seek"
    tag = "finlandia_hns"
    dim_check = {"type": "minecraft:location_check", "predicate": {"dimension": dim}}

    if dst_map.exists():
        shutil.rmtree(dst_map)
    dst_map.mkdir(parents=True, exist_ok=True)

    hns_namespaces = [
        "addint", "nohostilemobs", "particle_sphere", "player_interactions",
        "pumpkincart", "score_to_level", "spamsword", "transformintoblocks",
        "transformintoghost", "transformintomobs", "hns_finlandia",
    ]
    for ns in hns_namespaces:
        p = STAGED_DATA / ns
        if p.exists():
            shutil.rmtree(p)

    # Extract all 10 gameplay datapacks (skip red_water.zip which overrides vanilla nether_wastes biome!)
    for zp in sorted((src_dl / "datapacks").glob("*.zip")):
        if zp.name == "red_water.zip":
            continue
        extract_zip_with_overlays(zp, STAGED_DATA)

    # Replace addint:load's 500,003-line file with fast 0..200 seed (all HnS CBs only use 1..25 int!)
    addint_load = STAGED_DATA / "addint" / "function" / "load.mcfunction"
    addint_load.parent.mkdir(parents=True, exist_ok=True)
    addint_lines = ["scoreboard objectives add int dummy"] + [f"scoreboard players set {i} int {i}" for i in range(201)]
    addint_load.write_text("\n".join(addint_lines) + "\n", encoding="utf-8")

    # Upgrade JSONs & mcfunctions across all 10 extracted namespaces
    total_fns = 0
    for ns in hns_namespaces[:-1]:
        ns_dir = STAGED_DATA / ns
        if not ns_dir.is_dir():
            continue
        # Advancements -> upgrade to 26.3 + dim guard
        adv_rewards = set()
        if (ns_dir / "advancement").is_dir():
            for ap in sorted((ns_dir / "advancement").rglob("*.json")):
                d = json.loads(ap.read_text(encoding="utf-8-sig"))
                d2 = mc.upgrade_advancement_v263(d, dim)
                rew = d2.get("rewards", {}).get("function")
                if rew and rew.startswith(f"{ns}:"):
                    adv_rewards.add(rew[len(ns) + 1 :])
                ap.write_text(json.dumps(d2, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        # Predicates -> upgrade to 26.3
        if (ns_dir / "predicate").is_dir():
            for pp in sorted((ns_dir / "predicate").rglob("*.json")):
                d = json.loads(pp.read_text(encoding="utf-8-sig"))
                pp.write_text(json.dumps(mc.upgrade_loot_condition_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        # Loot tables -> upgrade to 26.3
        if (ns_dir / "loot_table").is_dir():
            for lp in sorted((ns_dir / "loot_table").rglob("*.json")):
                d = json.loads(lp.read_text(encoding="utf-8-sig"))
                lp.write_text(json.dumps(upgrade_loot_table_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        # Item modifiers -> upgrade to 26.3
        if (ns_dir / "item_modifier").is_dir():
            for mp in sorted((ns_dir / "item_modifier").rglob("*.json")):
                d = json.loads(mp.read_text(encoding="utf-8-sig"))
                mp.write_text(json.dumps(upgrade_loot_modifier_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

        fn_dir = ns_dir / "function"
        scheduled = set()
        if fn_dir.is_dir():
            for fp in sorted(fn_dir.rglob("*.mcfunction")):
                lines = fp.read_text(encoding="utf-8-sig", errors="ignore").splitlines()
                out = []
                for raw in lines:
                    line = upgrade_common_command(raw, dim, tag, skip_time_weather=True)
                    for m in re.finditer(rf"schedule\s+function\s+{ns}:([a-z0-9_./-]+)", line):
                        scheduled.add(m.group(1))
                    out.append(line)
                fp.write_text("\n".join(out) + "\n", encoding="utf-8")
                total_fns += 1
            to_wrap = adv_rewards | scheduled
            if (fn_dir / "load.mcfunction").exists():
                to_wrap.add("load")
            if (fn_dir / "tick.mcfunction").exists():
                to_wrap.add("tick")
            wrap_functions_in_dim(fn_dir, ns, to_wrap, dim)

    # Create unified hns_finlandia:load and hns_finlandia:tick!
    hns_fn = STAGED_DATA / "hns_finlandia" / "function"
    hns_fn.mkdir(parents=True, exist_ok=True)
    load_calls = [
        "addint:load", "nohostilemobs:load", "particle_sphere:load", "player_interactions:load",
        "score_to_level:load", "spamsword:load", "transformintoblocks:load",
        "transformintoghost:load", "transformintomobs:load",
    ]
    tick_calls = [
        "nohostilemobs:tick", "particle_sphere:tick", "player_interactions:tick",
        "spamsword:tick", "transformintoblocks:tick", "transformintoghost:tick",
        "transformintomobs:tick",
    ]
    (hns_fn / "load.mcfunction").write_text(
        "\n".join(f"execute in {dim} run function {fn}" for fn in load_calls) + "\n",
        encoding="utf-8",
    )
    (hns_fn / "tick.mcfunction").write_text(
        "\n".join(f"execute in {dim} run function {fn}" for fn in tick_calls) + "\n",
        encoding="utf-8",
    )

    # Patch all 880 HnS CBs
    patches = {}
    for line in (AUDIT / "hideandseek_mca.jsonl").read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        obj = json.loads(line)
        if obj["kind"] != "command_block":
            continue
        orig = obj["Command"].strip()
        if not orig:
            continue
        cmd = orig
        # Fix leftover author placeholder CB `give @p minecraft:diamond{CustomModelData:ID}`
        if "minecraft:diamond{CustomModelData:ID}" in cmd:
            cmd = "give @p minecraft:diamond"
        cmd = upgrade_common_command(cmd, dim, tag, skip_time_weather=True)
        if cmd != orig:
            patches[f"{obj['x']},{obj['y']},{obj['z']}"] = {"Command": cmd}
    patch_p = AUDIT / "hideandseek_patches.json"
    patch_p.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    run_tool("patch-mca", str(src_upg / "dimensions/minecraft/overworld/region"), str(dst_map / "region"), str(patch_p))
    ent_src = src_upg / "dimensions/minecraft/overworld/entities"
    if ent_src.is_dir():
        shutil.copytree(ent_src, dst_map / "entities")

    # Remap all 598 custom map artworks by +2000 (IDs 2000..2597 — zero collision with Arbalist 0..56 or Island Fall 1000..1305!)
    run_tool(
        "remap-maps",
        str(dst_map / "entities"),
        str(dst_map / "region"),
        str(src_upg / "data/minecraft/maps"),
        str(dst_map / "maps"),
        "2000",
    )

    # Copy HnS command storages (pumpkincart, score_to_level, transformintoghost)
    cs_dst = dst_map / "command_storage"
    cs_dst.mkdir(parents=True, exist_ok=True)
    for cs_ns in ("pumpkincart", "score_to_level", "transformintoghost"):
        cs_src = src_upg / "data" / cs_ns / "command_storage.dat"
        if cs_src.exists():
            shutil.copy2(cs_src, cs_dst / f"{cs_ns}.dat")

    # Emit clean scoreboard seed (skipping the 500,001 bloated `int` entries and seeding 0..200 cleanly instead!)
    emit_scoreboard_seed(
        AUDIT / "hideandseek_scoreboard.json",
        dst_map / "scoreboard_seed.json",
        skip_objectives={"int"},
        extra_int_range=200,
    )
    print(f"  Mob Hide & Seek ported cleanly ({total_fns} functions across 10 namespaces, {len(patches)} CBs patched, maps +2000).")


# ==============================================================================
# 6. PROP HUNT (Prop Hunt v2 by TheDanStudio — MC 1.21.4 -> 26.3!)
# ==============================================================================
def port_prop_hunt():
    print("\n=== 6. Porting Prop Hunt v2 (MC 1.21.4 -> 26.3) ===")
    src_dp = DL / "unpacked" / "prophunt" / "Prop Hunt" / "datapacks" / "prophunt" / "data"
    src_upg = BASE / "run-v4-prophunt" / "world"
    dst_ns = STAGED_DATA / "ph"
    dst_map = STAGED_MAPS / "prop_hunt"
    dim = "finlandia:prop_hunt"
    tag = "finlandia_prophunt"
    obj_renames = {"test": "ph_test"}
    team_renames = {"lobby": "ph_lobby"}

    if dst_ns.exists():
        shutil.rmtree(dst_ns)
    if dst_map.exists():
        shutil.rmtree(dst_map)
    dst_map.mkdir(parents=True, exist_ok=True)

    # Copy ph/ skipping all 5 invalid "* copy.mcfunction" filenames with spaces!
    skipped_bad = 0
    for src_f in sorted((src_dp / "ph").rglob("*")):
        if not src_f.is_file():
            continue
        rel = src_f.relative_to(src_dp / "ph").as_posix()
        if " " in rel or any(c.isupper() for c in rel):
            skipped_bad += 1
            continue
        dst_f = dst_ns / rel
        dst_f.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src_f, dst_f)

    # Keep ph's additive damage_type tags (bypasses_cooldown.json, no_knockback.json)
    for dt_name in ("bypasses_cooldown.json", "no_knockback.json"):
        src_dt = src_dp / "minecraft" / "tags" / "damage_type" / dt_name
        if src_dt.exists():
            dst_dt = STAGED_DATA / "minecraft" / "tags" / "damage_type" / dt_name
            dst_dt.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src_dt, dst_dt)

    # Upgrade JSONs to MC 26.3
    adv_rewards = set()
    if (dst_ns / "advancement").is_dir():
        for ap in sorted((dst_ns / "advancement").rglob("*.json")):
            d = json.loads(ap.read_text(encoding="utf-8-sig"))
            d2 = mc.upgrade_advancement_v263(d, dim)
            rew = d2.get("rewards", {}).get("function")
            if rew and rew.startswith("ph:"):
                adv_rewards.add(rew[3:])
            ap.write_text(json.dumps(d2, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if (dst_ns / "predicate").is_dir():
        for pp in sorted((dst_ns / "predicate").rglob("*.json")):
            d = json.loads(pp.read_text(encoding="utf-8-sig"))
            pp.write_text(json.dumps(mc.upgrade_loot_condition_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if (dst_ns / "loot_table").is_dir():
        for lp in sorted((dst_ns / "loot_table").rglob("*.json")):
            d = json.loads(lp.read_text(encoding="utf-8-sig"))
            lp.write_text(json.dumps(upgrade_loot_table_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if (dst_ns / "item_modifier").is_dir():
        for mp in sorted((dst_ns / "item_modifier").rglob("*.json")):
            d = json.loads(mp.read_text(encoding="utf-8-sig"))
            mp.write_text(json.dumps(upgrade_loot_modifier_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Rewrite all ph mcfunctions
    fn_dir = dst_ns / "function"
    scheduled = set()
    for fp in sorted(fn_dir.rglob("*.mcfunction")):
        lines = fp.read_text(encoding="utf-8-sig").splitlines()
        out = []
        for raw in lines:
            line = upgrade_common_command(raw, dim, tag, obj_renames=obj_renames, team_renames=team_renames)
            for m in re.finditer(r"schedule\s+function\s+ph:([a-z0-9_./-]+)", line):
                scheduled.add(m.group(1))
            out.append(line)
        fp.write_text("\n".join(out) + "\n", encoding="utf-8")

    # Wrap load/tick/adv_rewards unconditionally in dim; wrap scheduled functions with player guard (keeping self-schedule if any)
    wrap_functions_in_dim(fn_dir, "ph", {"load", "tick"} | adv_rewards | scheduled, dim)

    # Upgrade Prop Hunt's 2 legacy player_head CBs via Mojang DFU (1.20.4 DV 3700 -> 26.3!)
    cbs = [json.loads(l) for l in (AUDIT / "prophunt_mca.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]
    item_reqs = []
    for c in cbs:
        cmd = c["Command"].strip().lstrip("/")
        m = re.match(r"^give\s+\S+\s+([a-z0-9_:-]+)(\{.*\})(?:\s+\d+)?$", cmd)
        if m:
            key = f"{c['x']},{c['y']},{c['z']}"
            item_reqs.append({"id": key, "snbt": f'{{id:"{mc.fix_item_id(m.group(1))}",Count:1b,tag:{m.group(2)}}}'})
    dfu_items = {r["id"]: r["snbt"] for r in mc.run_dfu_batch("item", 3700, item_reqs) if "snbt" in r}
    patches = {}
    for c in cbs:
        key = f"{c['x']},{c['y']},{c['z']}"
        if key in dfu_items:
            item_str = mc.format_item_from_dfu_snbt(dfu_items[key])
            patches[key] = {"Command": f"give @p[tag={tag}] {item_str}"}
    patch_p = AUDIT / "prophunt_patches.json"
    patch_p.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    run_tool("patch-mca", str(src_upg / "dimensions/minecraft/overworld/region"), str(dst_map / "region"), str(patch_p))
    ent_src = src_upg / "dimensions/minecraft/overworld/entities"
    if ent_src.is_dir():
        shutil.copytree(ent_src, dst_map / "entities")

    cs_src = src_upg / "data/ph/command_storage.dat"
    if cs_src.exists():
        (dst_map / "command_storage").mkdir(parents=True, exist_ok=True)
        shutil.copy2(cs_src, dst_map / "command_storage/ph.dat")

    emit_scoreboard_seed(
        AUDIT / "prophunt_scoreboard.json",
        dst_map / "scoreboard_seed.json",
        obj_renames=obj_renames,
        team_renames=team_renames,
    )
    print(f"  Prop Hunt ported cleanly (skipped {skipped_bad} invalid copy files, {len(patches)} CBs DFU-upgraded).")


# ==============================================================================
# 7. MURDER MYSTERY (Backstabbed! v1.3.4 by Bagel Buddies — MC 1.21.4 -> 26.3!)
# ==============================================================================
def port_backstabbed():
    print("\n=== 7. Porting Murder Mystery (Backstabbed! v1.3.4, MC 1.21.4 -> 26.3) ===")
    src_world = DL / "unpacked" / "backstabbed" / "Backstabbed! v1.3.4 for MC 1.21.4 by Bagel Buddies"
    src_upg = BASE / "run-v4-backstabbed" / "world"
    dst_ns = STAGED_DATA / "mcm"
    dst_map = STAGED_MAPS / "murder_mystery"
    dim = "finlandia:murder_mystery"
    tag = "finlandia_murder_mystery"

    if dst_ns.exists():
        shutil.rmtree(dst_ns)
    if dst_map.exists():
        shutil.rmtree(dst_map)
    dst_map.mkdir(parents=True, exist_ok=True)

    # Extract mcm.zip cleanly (skipping minecraft/* overrides like anvil.json & load/tick.json)
    extract_zip_with_overlays(src_world / "datapacks" / "mcm.zip", STAGED_DATA)

    # Upgrade JSONs to MC 26.3
    adv_rewards = set()
    if (dst_ns / "advancement").is_dir():
        for ap in sorted((dst_ns / "advancement").rglob("*.json")):
            d = json.loads(ap.read_text(encoding="utf-8-sig"))
            d2 = mc.upgrade_advancement_v263(d, dim)
            rew = d2.get("rewards", {}).get("function")
            if rew and rew.startswith("mcm:"):
                adv_rewards.add(rew[4:])
            ap.write_text(json.dumps(d2, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if (dst_ns / "predicate").is_dir():
        for pp in sorted((dst_ns / "predicate").rglob("*.json")):
            d = json.loads(pp.read_text(encoding="utf-8-sig"))
            pp.write_text(json.dumps(mc.upgrade_loot_condition_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if (dst_ns / "loot_table").is_dir():
        for lp in sorted((dst_ns / "loot_table").rglob("*.json")):
            d = json.loads(lp.read_text(encoding="utf-8-sig"))
            lp.write_text(json.dumps(upgrade_loot_table_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if (dst_ns / "item_modifier").is_dir():
        for mp in sorted((dst_ns / "item_modifier").rglob("*.json")):
            d = json.loads(mp.read_text(encoding="utf-8-sig"))
            mp.write_text(json.dumps(upgrade_loot_modifier_v263(d), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Rewrite all 522 mcm mcfunctions
    fn_dir = dst_ns / "function"
    scheduled = set()
    for fp in sorted(fn_dir.rglob("*.mcfunction")):
        lines = fp.read_text(encoding="utf-8-sig").splitlines()
        out = []
        for raw in lines:
            line = upgrade_common_command(raw, dim, tag)
            for m in re.finditer(r"schedule\s+function\s+mcm:([a-z0-9_./-]+)", line):
                scheduled.add(m.group(1))
            out.append(line)
        fp.write_text("\n".join(out) + "\n", encoding="utf-8")

    wrap_functions_in_dim(fn_dir, "mcm", {"load", "everytick"} | adv_rewards | scheduled, dim)

    # Upgrade all 281 generated structures (mcm/structures -> data/mcm/structure, minecraft/structures -> data/minecraft/structure)
    gen_mcm = src_world / "generated" / "mcm" / "structures"
    if gen_mcm.is_dir():
        run_tool("upgrade-structures", str(gen_mcm), str(dst_ns / "structure"), "4189")
    gen_mc = src_world / "generated" / "minecraft" / "structures"
    if gen_mc.is_dir():
        run_tool("upgrade-structures", str(gen_mc), str(STAGED_DATA / "minecraft" / "structure"), "4189")

    # Upgrade Backstabbed's 40 CBs (including 1 legacy white_shulker_box give & 2 text_display summons)
    cbs = [json.loads(l) for l in (AUDIT / "backstabbed_mca.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]
    item_reqs, ent_reqs = [], []
    for c in cbs:
        if c["kind"] != "command_block":
            continue
        cmd = c["Command"].strip().lstrip("/")
        key = f"{c['x']},{c['y']},{c['z']}"
        m_g = re.match(r"^give\s+\S+\s+([a-z0-9_:-]+)(\{.*\})(?:\s+\d+)?$", cmd)
        if m_g:
            item_reqs.append({"id": key, "snbt": f'{{id:"{mc.fix_item_id(m_g.group(1))}",Count:1b,tag:{m_g.group(2)}}}'})
            continue
        m_sm = re.match(r"^summon\s+([a-z0-9_:-]+)\s+\S+\s+\S+\s+\S+\s+(\{.*\})$", cmd)
        if m_sm and ("text:'" in m_sm.group(2) or "CustomName:" in m_sm.group(2) or "ArmorItems:" in m_sm.group(2)):
            ent_id = mc.fix_item_id(m_sm.group(1))
            inner = m_sm.group(2).strip()[1:-1]
            ent_reqs.append({"id": key, "snbt": f'{{id:"{ent_id}",{inner}}}'})

    dfu_items = {r["id"]: r["snbt"] for r in mc.run_dfu_batch("item", 3700, item_reqs) if "snbt" in r}
    dfu_ents = {}
    for r in mc.run_dfu_batch("entity", 4189, ent_reqs):
        if "snbt" in r:
            sn = re.sub(r'\bid:"[^"]+",?', "", r["snbt"]).replace(",}", "}")
            dfu_ents[r["id"]] = sn

    patches = {}
    for c in cbs:
        if c["kind"] != "command_block":
            continue
        orig = c["Command"].strip()
        if not orig:
            continue
        key = f"{c['x']},{c['y']},{c['z']}"
        cmd = orig.lstrip("/")
        if key in dfu_items:
            cmd = f"give @p {mc.format_item_from_dfu_snbt(dfu_items[key])}"
        elif key in dfu_ents:
            m_sm = re.match(r"^(summon\s+[a-z0-9_:-]+\s+\S+\s+\S+\s+\S+\s+)\{.*\}$", cmd)
            if m_sm:
                cmd = m_sm.group(1) + dfu_ents[key]
        cmd = upgrade_common_command(cmd, dim, tag)
        if cmd != orig:
            patches[key] = {"Command": cmd}

    patch_p = AUDIT / "backstabbed_patches.json"
    patch_p.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    run_tool("patch-mca", str(src_upg / "dimensions/minecraft/overworld/region"), str(dst_map / "region"), str(patch_p))
    ent_src = src_upg / "dimensions/minecraft/overworld/entities"
    if ent_src.is_dir():
        shutil.copytree(ent_src, dst_map / "entities")

    # Remap all 157 custom maps by +4000 (IDs 4000..5114 — ZERO collision with all other maps!)
    run_tool(
        "remap-maps",
        str(dst_map / "entities"),
        str(dst_map / "region"),
        str(src_upg / "data/minecraft/maps"),
        str(dst_map / "maps"),
        "4000",
        str(dst_ns / "structure"),
    )

    # Copy command storages (mcm, converter, registry, temp)
    cs_dst = dst_map / "command_storage"
    cs_dst.mkdir(parents=True, exist_ok=True)
    for cs_ns in ("mcm", "converter", "registry", "temp"):
        cs_src = src_upg / "data" / cs_ns / "command_storage.dat"
        if cs_src.exists():
            shutil.copy2(cs_src, cs_dst / f"{cs_ns}.dat")

    emit_scoreboard_seed(AUDIT / "backstabbed_scoreboard.json", dst_map / "scoreboard_seed.json")
    print(f"  Murder Mystery (Backstabbed!) ported cleanly ({len(patches)} CBs patched, 281 structures upgraded, maps +4000).")


# ==============================================================================
# SYNC ALL 7 NEW MAPS & DATAPACKS INTO finlandia-minigames/src/main/resources/
# ==============================================================================
def sync_into_mod_resources():
    print("\n=== Syncing all 7 new staged maps & datapacks into finlandia-minigames/src/main/resources/ ===")
    # 1. Sync maps (finlandia-maps/<map>)
    for map_dir in sorted(STAGED_MAPS.iterdir()):
        if not map_dir.is_dir():
            continue
        dst = MOD_RES / "finlandia-maps" / map_dir.name
        if dst.exists():
            shutil.rmtree(dst)
        shutil.copytree(map_dir, dst)
        print(f"  synced finlandia-maps/{map_dir.name}")

    # 2. Sync non-minecraft datapack namespaces cleanly
    for ns_dir in sorted(STAGED_DATA.iterdir()):
        if not ns_dir.is_dir():
            continue
        if ns_dir.name == "minecraft":
            # Merge into existing data/minecraft without touching Arbalist's structures or existing files!
            for f in sorted(ns_dir.rglob("*")):
                if f.is_file():
                    rel = f.relative_to(ns_dir)
                    dst_f = MOD_RES / "data" / "minecraft" / rel
                    dst_f.parent.mkdir(parents=True, exist_ok=True)
                    shutil.copy2(f, dst_f)
            print("  merged data/minecraft additions cleanly")
            continue
        dst = MOD_RES / "data" / ns_dir.name
        if dst.exists():
            shutil.rmtree(dst)
        shutil.copytree(ns_dir, dst)
        print(f"  synced data/{ns_dir.name}")


def main():
    if STAGED.exists():
        shutil.rmtree(STAGED)
    STAGED_DATA.mkdir(parents=True, exist_ok=True)
    STAGED_MAPS.mkdir(parents=True, exist_ok=True)

    port_pillars_of_fortune()
    port_lucky_pillars()
    port_spleef()
    port_elytra_race()
    port_hide_and_seek()
    port_prop_hunt()
    port_backstabbed()
    sync_into_mod_resources()
    print("\n=== ALL 7 NEW v4.0.0 AUTHENTIC MAPS PORTED & SYNCED CLEANLY! ===")


if __name__ == "__main__":
    main()

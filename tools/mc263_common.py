#!/usr/bin/env python3
"""
Shared Minecraft 26.3 (DataVersion 5023, pack_format [121, 0]) conversion toolkit.
Uses Mojang's own DataFixers via Mc263Tool for lossless ItemStack, Entity, BlockEntity,
and Structure NBT upgrading, plus exact MC 26.3 JSON/command rewriters.
"""
import json
import pathlib
import re
import subprocess
import tempfile

CP_FILE = pathlib.Path("/home/antigravity/realms-imports/mc263.cp")
JAVA_BIN = "/usr/lib/jvm/java-25-openjdk-amd64/bin/java"

EFFECT_ID_MAP = {
    1: "minecraft:speed",
    2: "minecraft:slowness",
    3: "minecraft:haste",
    4: "minecraft:mining_fatigue",
    5: "minecraft:strength",
    6: "minecraft:instant_health",
    7: "minecraft:instant_damage",
    8: "minecraft:jump_boost",
    9: "minecraft:nausea",
    10: "minecraft:regeneration",
    11: "minecraft:resistance",
    12: "minecraft:fire_resistance",
    13: "minecraft:water_breathing",
    14: "minecraft:invisibility",
    15: "minecraft:blindness",
    16: "minecraft:night_vision",
    17: "minecraft:hunger",
    18: "minecraft:weakness",
    19: "minecraft:poison",
    20: "minecraft:wither",
    21: "minecraft:health_boost",
    22: "minecraft:absorption",
    23: "minecraft:saturation",
    24: "minecraft:glowing",
    25: "minecraft:levitation",
    26: "minecraft:luck",
    27: "minecraft:unluck",
    28: "minecraft:slow_falling",
    29: "minecraft:conduit_power",
    30: "minecraft:dolphins_grace",
    31: "minecraft:bad_omen",
    32: "minecraft:hero_of_the_village",
    33: "minecraft:darkness",
}

GAMERULE_MAP = {
    "announceAdvancements": "show_advancement_messages",
    "commandBlockOutput": "command_block_output",
    "disableRaids": "raids",
    "doDaylightCycle": "advance_time",
    "doEntityDrops": "entity_drops",
    "doFireTick": "fire_spread_radius_around_player",
    "doImmediateRespawn": "immediate_respawn",
    "doLimitedCrafting": "limited_crafting",
    "doMobLoot": "mob_drops",
    "doMobSpawning": "spawn_mobs",
    "doPatrolSpawning": "spawn_patrols",
    "doTileDrops": "block_drops",
    "doTraderSpawning": "spawn_wandering_traders",
    "doVinesSpread": "spread_vines",
    "doWardenSpawning": "spawn_wardens",
    "doWeatherCycle": "advance_weather",
    "drowningDamage": "drowning_damage",
    "fallDamage": "fall_damage",
    "fireDamage": "fire_damage",
    "forgiveDeadPlayers": "forgive_dead_players",
    "freezeDamage": "freeze_damage",
    "globalSoundEvents": "global_sound_events",
    "keepInventory": "keep_inventory",
    "logAdminCommands": "log_admin_commands",
    "maxCommandChainLength": "max_command_sequence_length",
    "maxEntityCramming": "max_entity_cramming",
    "mobGriefing": "mob_griefing",
    "naturalRegeneration": "natural_health_regeneration",
    "playersSleepingPercentage": "players_sleeping_percentage",
    "randomTickSpeed": "random_tick_speed",
    "reducedDebugInfo": "reduced_debug_info",
    "sendCommandFeedback": "send_command_feedback",
    "showDeathMessages": "show_death_messages",
    "spawnRadius": "respawn_radius",
    "spectatorsGenerateChunks": "spectators_generate_chunks",
    "universalAnger": "universal_anger",
    "waterSourceConversion": "water_source_conversion",
    "lavaSourceConversion": "lava_source_conversion",
    "tntExplosionDropDecay": "tnt_explosion_drop_decay",
    "blockExplosionDropDecay": "block_explosion_drop_decay",
    "mobExplosionDropDecay": "mob_explosion_drop_decay",
    "doInsomnia": "spawn_phantoms",
    "disableElytraMovementCheck": "elytra_movement_check",
    "pvp": "pvp",
}

ENTITY_SUBPREDICATE_KEYS = {
    "type": "minecraft:entity_type",
    "location": "minecraft:location",
    "stepping_on": "minecraft:stepping_on",
    "movement_affected_by": "minecraft:movement_affected_by",
    "distance": "minecraft:distance",
    "movement": "minecraft:movement",
    "effects": "minecraft:effects",
    "nbt": "minecraft:nbt",
    "flags": "minecraft:flags",
    "equipment": "minecraft:equipment",
    "periodic_tick": "minecraft:periodic_tick",
    "vehicle": "minecraft:vehicle",
    "passenger": "minecraft:passenger",
    "targeted_entity": "minecraft:targeted_entity",
    "team": "minecraft:team",
    "slots": "minecraft:slots",
    "components": "minecraft:components",
    "predicates": "minecraft:predicates",
    "entity_tags": "minecraft:entity_tags",
}


def run_dfu_batch(ref_type: str, from_dv: int, records: list[dict]) -> list[dict]:
    """Run Mc263Tool dfu-batch over a list of {id, snbt|json} records."""
    if not records:
        return []
    cp = CP_FILE.read_text().strip()
    with tempfile.TemporaryDirectory() as td:
        in_p = pathlib.Path(td) / "in.jsonl"
        out_p = pathlib.Path(td) / "out.jsonl"
        with open(in_p, "w", encoding="utf-8") as f:
            for r in records:
                f.write(json.dumps(r, ensure_ascii=False) + "\n")
        subprocess.run(
            [
                JAVA_BIN,
                "-Xmx2G",
                "-cp",
                f"/home/antigravity/realms-imports:{cp}",
                "Mc263Tool",
                "dfu-batch",
                ref_type,
                str(from_dv),
                str(in_p),
                str(out_p),
            ],
            check=True,
            stdout=subprocess.DEVNULL,
        )
        results = []
        with open(out_p, encoding="utf-8") as f:
            for line in f:
                if line.strip():
                    results.append(json.loads(line))
        return results


def find_balanced(s: str, start: int, open_ch: str, close_ch: str) -> int:
    """Return index of matching close_ch (inclusive), or -1 if unbalanced."""
    depth = 0
    in_str = None
    i = start
    n = len(s)
    while i < n:
        c = s[i]
        if in_str:
            if c == "\\" and i + 1 < n:
                i += 2
                continue
            if c == in_str:
                in_str = None
        else:
            if c in ('"', "'"):
                in_str = c
            elif c == open_ch:
                depth += 1
            elif c == close_ch:
                depth -= 1
                if depth == 0:
                    return i
        i += 1
    return -1


def parse_snbt_top_level_map(snbt: str) -> dict[str, str]:
    """Split a top-level SNBT compound `{k1:v1, k2:v2}` into {key: raw_value_snbt} preserving exact NBT types."""
    s = snbt.strip()
    if not (s.startswith("{") and s.endswith("}")):
        return {}
    inner = s[1:-1]
    out = {}
    i = 0
    n = len(inner)
    while i < n:
        while i < n and inner[i] in " \t\r\n,":
            i += 1
        if i >= n:
            break
        # Read key (quoted or bare)
        if inner[i] in ('"', "'"):
            q = inner[i]
            j = i + 1
            while j < n:
                if inner[j] == "\\" and j + 1 < n:
                    j += 2
                    continue
                if inner[j] == q:
                    break
                j += 1
            key = json.loads('"' + inner[i + 1 : j].replace('\\"', '"').replace('"', '\\"') + '"') if q == "'" else json.loads(inner[i : j + 1])
            i = j + 1
        else:
            j = i
            while j < n and inner[j] not in ": \t\r\n":
                j += 1
            key = inner[i:j]
            i = j
        while i < n and inner[i] in " \t\r\n":
            i += 1
        if i >= n or inner[i] != ":":
            break
        i += 1
        while i < n and inner[i] in " \t\r\n":
            i += 1
        val_start = i
        # Read value until top-level comma or end
        depth_b = 0
        depth_sq = 0
        in_str = None
        while i < n:
            c = inner[i]
            if in_str:
                if c == "\\" and i + 1 < n:
                    i += 2
                    continue
                if c == in_str:
                    in_str = None
            else:
                if c in ('"', "'"):
                    in_str = c
                elif c == "{":
                    depth_b += 1
                elif c == "}":
                    depth_b -= 1
                elif c == "[":
                    depth_sq += 1
                elif c == "]":
                    depth_sq -= 1
                elif c == "," and depth_b == 0 and depth_sq == 0:
                    break
            i += 1
        out[key] = inner[val_start:i].strip()
    return out


def format_item_from_dfu_snbt(dfu_item_snbt: str) -> str:
    """Turn a DFU-upgraded ItemStack SNBT `{components:{...},count:1,id:"minecraft:..."}` into `minecraft:item[k=v,...]`."""
    top = parse_snbt_top_level_map(dfu_item_snbt)
    raw_id = top.get("id", '"minecraft:stone"').strip('"').strip("'")
    if ":" not in raw_id:
        raw_id = "minecraft:" + raw_id
    comp_raw = top.get("components")
    if not comp_raw:
        return raw_id
    comp_map = parse_snbt_top_level_map(comp_raw)
    if not comp_map:
        return raw_id
    parts = [f"{k}={v}" for k, v in comp_map.items()]
    return f"{raw_id}[{','.join(parts)}]"


def upgrade_text_component(node, cmd_rewriter=None):
    """Upgrade a JSON text component from 1.16/1.20 -> MC 26.3."""
    if isinstance(node, list):
        return [upgrade_text_component(x, cmd_rewriter) for x in node]
    if not isinstance(node, dict):
        return node
    out = {}
    for k, v in node.items():
        if k in ("bold", "italic", "underlined", "strikethrough", "obfuscated"):
            out[k] = (v.lower() == "true") if isinstance(v, str) else bool(v)
        elif k == "color":
            if isinstance(v, str) and v.strip():
                cv = v.strip()
                if re.fullmatch(r"[0-9a-fA-F]{6}", cv):
                    cv = "#" + cv
                out[k] = cv
        elif k == "clickEvent" and isinstance(v, dict):
            act = v.get("action", "")
            val = v.get("value", "")
            if act == "open_url":
                out["click_event"] = {"action": "open_url", "url": val}
            elif act == "run_command":
                if cmd_rewriter and isinstance(val, str):
                    val = cmd_rewriter(val)
                out["click_event"] = {"action": "run_command", "command": val}
            elif act == "suggest_command":
                out["click_event"] = {"action": "suggest_command", "command": val}
            elif act == "copy_to_clipboard":
                out["click_event"] = {"action": "copy_to_clipboard", "value": val}
            elif act == "change_page":
                try:
                    out["click_event"] = {"action": "change_page", "page": int(val)}
                except Exception:
                    out["click_event"] = {"action": "change_page", "page": 1}
        elif k == "hoverEvent" and isinstance(v, dict):
            act = v.get("action", "")
            payload = v.get("contents", v.get("value", ""))
            if act == "show_text":
                out["hover_event"] = {"action": "show_text", "value": upgrade_text_component(payload, cmd_rewriter)}
            elif act == "show_item" and isinstance(payload, dict):
                item_id = payload.get("id", "minecraft:stone")
                out["hover_event"] = {"action": "show_item", "id": item_id}
        elif k == "extra":
            out["extra"] = [upgrade_text_component(x, cmd_rewriter) for x in v]
        else:
            out[k] = upgrade_text_component(v, cmd_rewriter)
    return out


def fix_item_id(iid: str) -> str:
    bare = iid.replace("minecraft:", "")
    if bare == "grass":
        return "minecraft:short_grass"
    if bare == "scute":
        return "minecraft:turtle_scute"
    if bare == "chain":
        return "minecraft:iron_chain"
    return iid if ":" in iid else f"minecraft:{iid}"


def upgrade_entity_predicate_v263(pred: dict) -> dict:
    """Convert 1.20.1 EntityPredicate object to MC 26.3 component-keyed EntityPredicate."""
    if not isinstance(pred, dict):
        return pred
    out = {}
    for k, v in pred.items():
        if k.startswith("minecraft:"):
            out[k] = v
            continue
        if k == "type_specific" and isinstance(v, dict):
            ts_type = v.get("type", "").replace("minecraft:", "")
            sub = {sk: sv for sk, sv in v.items() if sk != "type"}
            if ts_type == "player":
                if "looking_at" in sub and isinstance(sub["looking_at"], dict):
                    sub["looking_at"] = upgrade_entity_predicate_v263(sub["looking_at"])
                out["minecraft:type_specific/player"] = sub
            elif ts_type == "fishing_hook":
                out["minecraft:type_specific/fishing_hook"] = sub
            elif ts_type == "lightning":
                out["minecraft:type_specific/lightning"] = sub
            elif ts_type == "slime":
                out["minecraft:type_specific/cube_mob"] = sub
            continue
        if k == "nbt" and isinstance(v, str):
            # Upgrade legacy NBT inside entity predicate strings (e.g. ActiveEffects / HandItems)
            v = upgrade_legacy_nbt_snippet(v)
            out["minecraft:nbt"] = v
            continue
        if k == "flags" and isinstance(v, dict):
            if not v:
                continue  # empty flags:{} unnecessary
            out["minecraft:flags"] = v
            continue
        if k == "vehicle" and isinstance(v, dict):
            out["minecraft:vehicle"] = upgrade_entity_predicate_v263(v)
            continue
        if k == "passenger" and isinstance(v, dict):
            out["minecraft:passenger"] = upgrade_entity_predicate_v263(v)
            continue
        if k == "targeted_entity" and isinstance(v, dict):
            out["minecraft:targeted_entity"] = upgrade_entity_predicate_v263(v)
            continue
        if k == "equipment" and isinstance(v, dict):
            eq_out = {}
            for slot, ipred in v.items():
                eq_out[slot] = upgrade_item_predicate_v263(ipred)
            out["minecraft:equipment"] = eq_out
            continue
        mapped = ENTITY_SUBPREDICATE_KEYS.get(k)
        if mapped:
            out[mapped] = v
        else:
            out[k] = v
    return out


def upgrade_item_predicate_v263(pred: dict) -> dict:
    """Convert 1.20.1 ItemPredicate to MC 26.3."""
    if not isinstance(pred, dict):
        return pred
    out = {}
    for k, v in pred.items():
        if k == "items":
            if isinstance(v, list):
                out["items"] = [fix_item_id(x) for x in v]
            elif isinstance(v, str):
                out["items"] = fix_item_id(v)
        elif k == "tag" and isinstance(v, str):
            out["items"] = "#" + (v if ":" in v else "minecraft:" + v)
        elif k == "nbt" and isinstance(v, str):
            # Convert legacy {drop_contents:true} -> predicates:{"minecraft:custom_data": "..."}
            out.setdefault("predicates", {})["minecraft:custom_data"] = v
        else:
            out[k] = v
    return out


def upgrade_loot_condition_v263(cond):
    """Convert 1.16/1.20/1.21.4 loot condition object or list to MC 26.3."""
    if isinstance(cond, list):
        if len(cond) == 1:
            return upgrade_loot_condition_v263(cond[0])
        return {"type": "minecraft:all_of", "terms": [upgrade_loot_condition_v263(c) for c in cond]}
    if not isinstance(cond, dict):
        return cond
    ctype = cond.get("type", cond.get("condition", ""))
    if ":" not in ctype and ctype:
        ctype = "minecraft:" + ctype
    if ctype == "minecraft:value_check":
        ctype = "minecraft:int_value_check"
    out = {"type": ctype}
    for k, v in cond.items():
        if k in ("condition", "type"):
            continue
        if k == "predicate":
            if ctype == "minecraft:entity_properties":
                out["predicate"] = upgrade_entity_predicate_v263(v)
            elif ctype == "minecraft:match_tool":
                out["predicate"] = upgrade_item_predicate_v263(v)
            elif ctype == "minecraft:damage_source_properties" and isinstance(v, dict):
                dp = {}
                for dk, dv in v.items():
                    if dk in ("source_entity", "direct_entity") and isinstance(dv, dict):
                        dp[dk] = upgrade_entity_predicate_v263(dv)
                    else:
                        dp[dk] = dv
                out["predicate"] = dp
            else:
                out["predicate"] = v
        elif k == "terms" and isinstance(v, list):
            out["terms"] = [upgrade_loot_condition_v263(x) for x in v]
        elif k == "term" and isinstance(v, dict):
            out["term"] = upgrade_loot_condition_v263(v)
        else:
            out[k] = v
    return out


def upgrade_advancement_v263(adv: dict, dim_id: str | None) -> dict:
    """Convert a 1.20.1 advancement JSON to MC 26.3 and add optional dimension guard."""
    out = {}
    if "parent" in adv:
        out["parent"] = adv["parent"]
    if "display" in adv and isinstance(adv["display"], dict):
        disp = dict(adv["display"])
        if "icon" in disp and isinstance(disp["icon"], dict):
            icon = dict(disp["icon"])
            if "item" in icon:
                icon["id"] = fix_item_id(icon.pop("item"))
            elif "id" in icon:
                icon["id"] = fix_item_id(icon["id"])
            icon.pop("nbt", None)  # strip legacy icon nbt if any
            disp["icon"] = icon
        if "background" in disp and isinstance(disp["background"], str):
            bg = disp["background"]
            bg = re.sub(r"^(minecraft:)?textures/", r"\1", bg)
            bg = re.sub(r"\.png$", "", bg)
            disp["background"] = bg
        if "title" in disp:
            disp["title"] = upgrade_text_component(disp["title"])
        if "description" in disp:
            disp["description"] = upgrade_text_component(disp["description"])
        out["display"] = disp

    dim_check = {"type": "minecraft:location_check", "predicate": {"dimension": dim_id}} if dim_id else None

    if "criteria" in adv and isinstance(adv["criteria"], dict):
        new_crits = {}
        for cname, cobj in adv["criteria"].items():
            nc = {"trigger": cobj["trigger"]}
            trig = cobj["trigger"]
            conds = dict(cobj.get("conditions", {}))
            # Convert entity / player / items conditions to MC 26.3
            loot_cond_types = {
                "minecraft:entity_properties", "minecraft:all_of", "minecraft:any_of",
                "minecraft:inverted", "minecraft:location_check", "minecraft:entity_scores",
                "minecraft:damage_source_properties", "minecraft:match_tool", "minecraft:reference",
            }
            if "entity" in conds:
                ent_c = conds["entity"]
                if isinstance(ent_c, list):
                    conds["entity"] = upgrade_loot_condition_v263(ent_c)
                elif isinstance(ent_c, dict) and ("condition" in ent_c or ent_c.get("type") in loot_cond_types):
                    conds["entity"] = upgrade_loot_condition_v263(ent_c)
                elif isinstance(ent_c, dict):
                    conds["entity"] = {
                        "type": "minecraft:entity_properties",
                        "entity": "this",
                        "predicate": upgrade_entity_predicate_v263(ent_c),
                    }
            if "player" in conds:
                pl_c = conds["player"]
                if isinstance(pl_c, list):
                    conds["player"] = upgrade_loot_condition_v263(pl_c)
                elif isinstance(pl_c, dict) and ("condition" in pl_c or pl_c.get("type") in loot_cond_types):
                    conds["player"] = upgrade_loot_condition_v263(pl_c)
                elif isinstance(pl_c, dict):
                    conds["player"] = {
                        "type": "minecraft:entity_properties",
                        "entity": "this",
                        "predicate": upgrade_entity_predicate_v263(pl_c),
                    }
            if "items" in conds and isinstance(conds["items"], list):
                conds["items"] = [upgrade_item_predicate_v263(x) for x in conds["items"]]
            if "damage" in conds and isinstance(conds["damage"], dict):
                dmg = dict(conds["damage"])
                if "source_entity" in dmg and isinstance(dmg["source_entity"], dict):
                    dmg["source_entity"] = upgrade_entity_predicate_v263(dmg["source_entity"])
                if "type" in dmg and isinstance(dmg["type"], dict):
                    dt = dict(dmg["type"])
                    for dk in ("source_entity", "direct_entity"):
                        if dk in dt and isinstance(dt[dk], dict):
                            dt[dk] = upgrade_entity_predicate_v263(dt[dk])
                    dmg["type"] = dt
                conds["damage"] = dmg

            # Add dimension check on all non-impossible triggers!
            if dim_check is not None and trig != "minecraft:impossible":
                if "player" not in conds:
                    conds["player"] = dim_check
                else:
                    conds["player"] = {
                        "type": "minecraft:all_of",
                        "terms": [dim_check, conds["player"]],
                    }

            if conds:
                nc["conditions"] = conds
            new_crits[cname] = nc
        out["criteria"] = new_crits

    for k in ("requirements", "rewards", "sends_telemetry_event"):
        if k in adv:
            out[k] = adv[k]
    return out


def upgrade_legacy_nbt_snippet(nbt: str) -> str:
    """Upgrade common legacy 1.16/1.20 NBT snippets inside selector nbt={...} or data paths."""
    s = nbt

    # 1. ActiveEffects -> active_effects with named IDs and lowercase fields
    def repl_ae(m):
        inner = m.group(1)
        def repl_entry(em):
            body = em.group(1)
            body = re.sub(
                r'\bId\s*:\s*(\d+)b?',
                lambda im: f'id:"{EFFECT_ID_MAP.get(int(im.group(1)), "minecraft:speed")}"',
                body,
            )
            body = re.sub(r'\bAmplifier\s*:', 'amplifier:', body)
            body = re.sub(r'\bDuration\s*:', 'duration:', body)
            body = re.sub(r'\bAmbient\s*:', 'ambient:', body)
            body = re.sub(r'\bShowParticles\s*:', 'show_particles:', body)
            body = re.sub(r'\bShowIcon\s*:', 'show_icon:', body)
            return "{" + body + "}"
        inner = re.sub(r'\{([^}]*)\}', repl_entry, inner)
        return f"active_effects:[{inner}]"

    s = re.sub(r'ActiveEffects\s*:\s*\[([^\]]*)\]', repl_ae, s)

    # 2. CustomPotionEffects on arrow entities -> item:{components:{"minecraft:potion_contents":{custom_effects:[...]}}}
    def repl_cpe(m):
        inner = m.group(1)
        def repl_entry(em):
            body = em.group(1)
            body = re.sub(
                r'\bId\s*:\s*(\d+)b?',
                lambda im: f'id:"{EFFECT_ID_MAP.get(int(im.group(1)), "minecraft:water_breathing")}"',
                body,
            )
            body = re.sub(r'\bAmplifier\s*:', 'amplifier:', body)
            body = re.sub(r'\bDuration\s*:', 'duration:', body)
            return "{" + body + "}"
        inner = re.sub(r'\{([^}]*)\}', repl_entry, inner)
        return f'item:{{components:{{"minecraft:potion_contents":{{custom_effects:[{inner}]}}}}}}'

    s = re.sub(r'CustomPotionEffects\s*:\s*\[([^\]]*)\]', repl_cpe, s)

    # 3. HandItems:[{...}] -> equipment:{mainhand:{...}} (only for flat non-nested selector snippets without equipment:)
    if "equipment:" not in s:
        s = re.sub(
            r'HandItems\s*:\s*\[\s*(\{[^{}]*\})\s*\]',
            r'equipment:{mainhand:\1}',
            s,
        )

    # 4. SelectedItem/Inventory/Item {tag:{...}} simple custom data -> {components:{"minecraft:custom_data":{...}}}
    # Careful: only convert {tag:{...}} when inside SelectedItem/Inventory/Item compound and not containing display/Enchantments/ChargedProjectiles
    def repl_simple_tag(m):
        body = m.group(1)
        if any(k in body for k in ("display:", "Enchantments:", "ChargedProjectiles:", "SkullOwner:", "Potion:", "CustomPotion")):
            return m.group(0)
        return f'components:{{"minecraft:custom_data":{{{body}}}}}'

    s = re.sub(r'\btag\s*:\s*\{([^{}]*)\}', repl_simple_tag, s)

    # 5. Legacy item IDs inside nbt={...}
    s = s.replace('"minecraft:grass"', '"minecraft:short_grass"')
    s = s.replace('"minecraft:scute"', '"minecraft:turtle_scute"')
    s = s.replace('"minecraft:chain"', '"minecraft:iron_chain"')
    return s


def upgrade_particle_command(line: str) -> str:
    """Upgrade MC 1.16/1.20 particle syntax to MC 26.3."""
    # dust R G B S -> minecraft:dust{color:[R,G,B],scale:S}
    line = re.sub(
        r'(\bparticle\s+)(?:minecraft:)?dust\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)',
        r'\1minecraft:dust{color:[\2,\3,\4],scale:\5}',
        line,
    )
    # dust_color_transition R1 G1 B1 S R2 G2 B2
    line = re.sub(
        r'(\bparticle\s+)(?:minecraft:)?dust_color_transition\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)\s+([0-9.eE+-]+)',
        r'\1minecraft:dust_color_transition{from_color:[\2,\3,\4],scale:\5,to_color:[\6,\7,\8]}',
        line,
    )
    # flash -> minecraft:flash{color:-1} (MC 26.3 requires color int!)
    line = re.sub(
        r'(\bparticle\s+)(?:minecraft:)?flash(?=\s|$)',
        r'\1minecraft:flash{color:-1}',
        line,
    )
    # item <item_id> -> minecraft:item{item:"minecraft:<item_id>"}
    def repl_item_p(m):
        iid = fix_item_id(m.group(2))
        return f'{m.group(1)}minecraft:item{{item:"{iid}"}}'
    line = re.sub(
        r'(\bparticle\s+)(?:minecraft:)?item\s+([a-z0-9_:-]+)(?!\{)',
        repl_item_p,
        line,
    )
    # block / falling_dust / block_marker <block_id>[props] -> minecraft:<type>{block_state:...}
    def repl_block_state_p(m):
        prefix, ptype, bid, props = m.group(1), m.group(2), fix_item_id(m.group(3)), m.group(4)
        if props:
            pairs = []
            for kv in props[1:-1].split(","):
                if "=" in kv:
                    k, v = kv.split("=", 1)
                    pairs.append(f'{k.strip()}:"{v.strip()}"')
            return f'{prefix}minecraft:{ptype}{{block_state:{{Name:"{bid}",Properties:{{{",".join(pairs)}}}}}}}'
        return f'{prefix}minecraft:{ptype}{{block_state:"{bid}"}}'
    line = re.sub(
        r'(\bparticle\s+)(?:minecraft:)?(block|falling_dust|block_marker)\s+([a-z0-9_:-]+)(\[[^\]]+\])?(?!\{)',
        repl_block_state_p,
        line,
    )
    return line


def scope_selectors_in_command(line: str, player_tag: str, box_str: str) -> str:
    """Scope @a/@p/@r to player_tag and global @e (no distance=/dx=) to box_str."""
    out = []
    i = 0
    n = len(line)
    in_str = None
    while i < n:
        ch = line[i]
        if in_str:
            out.append(ch)
            if ch == "\\" and i + 1 < n:
                out.append(line[i + 1])
                i += 2
                continue
            if ch == in_str:
                in_str = None
            i += 1
            continue
        if ch in ('"', "'"):
            in_str = ch
            out.append(ch)
            i += 1
            continue
        if ch == "@" and i + 1 < n and line[i + 1] in ("a", "p", "r", "e"):
            sel = line[i + 1]
            if i > 0 and (line[i - 1].isalnum() or line[i - 1] == "_"):
                out.append(ch)
                i += 1
                continue
            j = i + 2
            args = None
            if j < n and line[j] == "[":
                end = find_balanced(line, j, "[", "]")
                if end != -1:
                    args = line[j + 1 : end]
                    j = end + 1
            if sel in ("a", "p", "r"):
                if args is None:
                    out.append(f"@{sel}[tag={player_tag}]")
                elif f"tag={player_tag}" not in args:
                    out.append(f"@{sel}[tag={player_tag},{args}]" if args.strip() else f"@{sel}[tag={player_tag}]")
                else:
                    out.append(f"@{sel}[{args}]")
            elif sel == "e":
                if args is None:
                    out.append("@e[distance=0..]")
                else:
                    has_local = bool(re.search(r"(^|,)\s*(distance|dx|dy|dz)\s*=", args))
                    if has_local:
                        out.append(f"@e[{args}]")
                    else:
                        out.append(f"@e[distance=0..,{args}]" if args.strip() else "@e[distance=0..]")
            i = j
            continue
        out.append(ch)
        i += 1
    return "".join(out)

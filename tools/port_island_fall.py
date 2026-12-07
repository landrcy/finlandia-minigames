#!/usr/bin/env python3
"""
Ports Official Minermen Team 'Island Fall' (MC 1.16.4, DV 2584) -> MC 26.3 (DV 5023):
- Ports all 10 mctools loot tables to MC 26.3 schema (modifier/type/set_components via Mojang DFU)
- Ports all 6 island_fall mcfunctions to data/island_fall/function/ (dimension-scoped)
- Upgrades all 423+13 .nbt structures into data/island_fall/structure/<lowercase_underscored>.nbt
- Upgrades all 1,943 command blocks + 743 structure blocks in MC 26.3-upgraded region files
  using Mojang's own DataFixers for items & signs!
- Renames colliding scoreboard objective `game` -> `if_leave`
- Emits clean scoreboard_seed.json for RealMapInstaller
"""
import json
import pathlib
import re
import shutil
import subprocess

import mc263_common as mc

FROM_DV = 2584
SRC_ORIG = pathlib.Path("/home/antigravity/realms-imports/island-fall/extracted/Island Fall")
SRC_UPG = pathlib.Path("/home/antigravity/realms-imports/run-island_fall/world")
AUDIT_MCA = pathlib.Path("/home/antigravity/realms-imports/audit/island_fall_mca.jsonl")
AUDIT_SB = pathlib.Path("/home/antigravity/realms-imports/audit/island_fall_scoreboard.json")
PATCH_FILE = pathlib.Path("/home/antigravity/realms-imports/audit/island_fall_patches.json")

DST_MAP = pathlib.Path("/home/antigravity/realms-imports/staged/maps/island_fall")
DST_DP_IF = pathlib.Path("/home/antigravity/realms-imports/staged/data/island_fall")
DST_DP_MCT = pathlib.Path("/home/antigravity/realms-imports/staged/data/mctools")

DIM = "finlandia:island_fall"
TAG = "finlandia_island_fall"
# Covers both lobby (-300..100, z=-100..2700) and sky arena (9800..10200, 9800..10200) inside finlandia:island_fall
IF_BOX = "x=-500,y=-64,z=-500,dx=11000,dy=400,dz=11000"

BOOL_KEYS = {
    "hide_tooltip", "italic", "bold", "underlined", "strikethrough", "obfuscated",
    "show_particles", "show_icon", "ambient", "has_glowing_text", "is_waxed",
    "allow_op_features", "tracked", "minecraft:enchantment_glint_override",
}


def fix_bools(obj):
    if isinstance(obj, list):
        return [fix_bools(x) for x in obj]
    if isinstance(obj, dict):
        out = {}
        for k, v in obj.items():
            if k in BOOL_KEYS and isinstance(v, int):
                out[k] = bool(v)
            else:
                out[k] = fix_bools(v)
        return out
    return obj


def sanitize_structure_name(raw: str) -> str:
    s = raw.strip()
    if not s:
        return ""
    if s.startswith("minecraft:"):
        s = s[len("minecraft:") :]
    elif ":" in s:
        ns, path = s.split(":", 1)
        return f"{ns.lower()}:{path.lower().replace(' ', '_')}"
    return f"island_fall:{s.lower().replace(' ', '_')}"


def rename_game_obj(cmd: str) -> str:
    """Rename Island Fall's colliding `game` scoreboard objective -> `if_leave` without hurting prose."""
    s = cmd
    s = re.sub(r'(scores=\{[^}]*)\bgame=', r'\1if_leave=', s)
    s = re.sub(r'(scoreboard\s+objectives\s+add\s+)game\b', r'\1if_leave', s)
    s = re.sub(r'(scoreboard\s+players\s+(?:set|add|remove|reset|get|enable)\s+\S+\s+)game\b', r'\1if_leave', s)
    s = re.sub(r'((?:if|unless)\s+score\s+\S+\s+)game\b', r'\1if_leave', s)
    return s


def upgrade_gamerule_in_cmd(cmd: str) -> str:
    def repl(m):
        rule = m.group(1)
        val = m.group(2)
        new_rule = mc.GAMERULE_MAP.get(rule, rule)
        if rule == "doFireTick":
            val = "0" if val.lower() == "false" else "128"
        if rule == "disableRaids":
            val = "false" if val.lower() == "true" else "true"
        return f"gamerule {new_rule} {val}"
    return re.sub(r'\bgamerule\s+([A-Za-z_]+)\s+(\S+)', repl, cmd)


def upgrade_mctools_loot_tables():
    src_dir = SRC_ORIG / "datapacks" / "mctools" / "data" / "mctools" / "loot_tables"
    dst_dir = DST_DP_MCT / "loot_table"
    if dst_dir.exists():
        shutil.rmtree(dst_dir)
    dst_dir.mkdir(parents=True, exist_ok=True)

    # Pass 1: collect all set_nbt items to batch through Mojang's DFU once
    raw_tables = {}
    dfu_reqs = []
    req_idx = 0
    for p in sorted(src_dir.glob("*.json")):
        d = json.loads(p.read_text(encoding="utf-8-sig"))
        raw_tables[p.name] = d
        for pi, pool in enumerate(d.get("pools", [])):
            for ei, entry in enumerate(pool.get("entries", [])):
                item_name = entry.get("name", "minecraft:stone")
                for fi, fn in enumerate(entry.get("functions", [])):
                    ftype = fn.get("function", "").replace("minecraft:", "")
                    if ftype == "set_nbt" and "tag" in fn:
                        rid = f"{p.name}:{pi}:{ei}:{fi}"
                        dfu_reqs.append({
                            "id": rid,
                            "snbt": f'{{id:"{mc.fix_item_id(item_name)}",Count:1b,tag:{fn["tag"]}}}',
                        })
                        req_idx += 1

    dfu_out = mc.run_dfu_batch("item", FROM_DV, dfu_reqs)
    dfu_map = {}
    errs = 0
    for r in dfu_out:
        if "error" in r:
            errs += 1
            print("MCTOOLS DFU ERR:", r)
        else:
            dfu_map[r["id"]] = r["json"].get("components", {})
    print(f"mctools loot tables: upgraded {len(dfu_map)} set_nbt items via Mojang DFU (errs={errs})")

    # Pass 2: rewrite all 10 loot tables to MC 26.3 schema
    for fname, d in raw_tables.items():
        new_pools = []
        for pi, pool in enumerate(d.get("pools", [])):
            new_entries = []
            for ei, entry in enumerate(pool.get("entries", [])):
                # Skip weight: 0 disabled entries (MC 26.3 requires weight >= 1!)
                if entry.get("weight", 1) <= 0:
                    continue
                ne = {}
                etype = entry.get("type", "minecraft:item")
                ne["type"] = etype if ":" in etype else "minecraft:" + etype
                if "name" in entry:
                    ne["name"] = mc.fix_item_id(entry["name"])
                if "weight" in entry:
                    ne["weight"] = entry["weight"]
                mods = []
                for fi, fn in enumerate(entry.get("functions", [])):
                    ftype = fn.get("function", "").replace("minecraft:", "")
                    rid = f"{fname}:{pi}:{ei}:{fi}"
                    if ftype == "set_nbt":
                        comps = fix_bools(dfu_map.get(rid, {}))
                        if comps:
                            mods.append({"type": "minecraft:set_components", "components": comps})
                    elif ftype == "set_count":
                        cnt = fn.get("count", 1)
                        if isinstance(cnt, dict) and "type" not in cnt:
                            cnt = {"type": "minecraft:uniform", "min": cnt["min"], "max": cnt["max"]}
                        mods.append({"type": "minecraft:set_count", "count": cnt})
                    elif ftype == "set_damage":
                        dmg = fn.get("damage", 0.5)
                        if isinstance(dmg, dict) and "type" not in dmg:
                            dmg = {"type": "minecraft:uniform", "min": dmg["min"], "max": dmg["max"]}
                        mods.append({"type": "minecraft:set_damage", "damage": dmg})
                    elif ftype == "enchant_randomly":
                        mods.append({"type": "minecraft:enchant_randomly"})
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
            new_pools.append(npool)
        out_lt = {"type": d.get("type", "minecraft:chest"), "pools": new_pools}
        (dst_dir / fname).write_text(json.dumps(out_lt, indent=2) + "\n", encoding="utf-8")


def upgrade_island_fall_functions():
    src_fn = SRC_ORIG / "datapacks" / "island_fall" / "data" / "island_fall" / "functions"
    dst_fn = DST_DP_IF / "function"
    if dst_fn.exists():
        shutil.rmtree(dst_fn)
    dst_fn.mkdir(parents=True, exist_ok=True)

    for p in sorted(src_fn.rglob("*.mcfunction")):
        rel = p.relative_to(src_fn)
        lines = p.read_text(encoding="utf-8-sig").splitlines()
        out_lines = []
        for raw in lines:
            s = raw.strip()
            if not s or s.startswith("#"):
                out_lines.append(raw)
                continue
            # Rewrite tellraw hoverEvent/clickEvent -> hover_event/click_event
            m_tr = re.match(r'^(tellraw\s+\S+\s+)(.+)$', s)
            if m_tr:
                try:
                    j = json.loads(m_tr.group(2))
                    j2 = mc.upgrade_text_component(j)
                    s = m_tr.group(1) + json.dumps(j2, ensure_ascii=False, separators=(",", ":"))
                except Exception:
                    pass
            s = mc.scope_selectors_in_command(s, TAG, IF_BOX)
            out_lines.append(s)
        out_p = dst_fn / rel
        out_p.parent.mkdir(parents=True, exist_ok=True)
        out_p.write_text("\n".join(out_lines) + "\n", encoding="utf-8")

    # Dimension-wrap island_fall:tick
    tick_p = dst_fn / "tick.mcfunction"
    dim_tick_p = dst_fn / "_dim" / "tick.mcfunction"
    dim_tick_p.parent.mkdir(parents=True, exist_ok=True)
    dim_tick_p.write_text(tick_p.read_text(encoding="utf-8"), encoding="utf-8")
    tick_p.write_text(f"execute in {DIM} run function island_fall:_dim/tick\n", encoding="utf-8")
    print("Island Fall mcfunctions ported cleanly.")


def upgrade_structures():
    dst_struct = DST_DP_IF / "structure"
    if dst_struct.exists():
        shutil.rmtree(dst_struct)
    dst_struct.mkdir(parents=True, exist_ok=True)
    cp = mc.CP_FILE.read_text().strip()
    sb_cfg = pathlib.Path("/tmp/island_fall_struct_cfg.json")
    sb_cfg.write_text(json.dumps({"structure_block_prefix": "island_fall"}), encoding="utf-8")

    # First copy older `structures/` (13 files), then newer `generated/minecraft/structure/` (423 files) so newer wins if any overlap
    for src_dir in [SRC_UPG / "structures", SRC_UPG / "generated" / "minecraft" / "structure"]:
        if src_dir.exists():
            subprocess.run(
                [
                    mc.JAVA_BIN,
                    "-Xmx2G",
                    "-cp",
                    f"/home/antigravity/realms-imports:{cp}",
                    "Mc263Tool",
                    "upgrade-structures",
                    str(src_dir),
                    str(dst_struct),
                    str(FROM_DV),
                    str(sb_cfg),
                ],
                check=True,
            )


def upgrade_embedded_command(subcmd: str) -> str:
    """Recursively upgrade a command embedded inside a sign click_event (e.g. tellraw / gamerule / setblock)."""
    c = subcmd.strip().lstrip("/")
    if not c:
        return ""
    # Handle tellraw inside sign click_event
    m_tr = re.match(r'^(tellraw\s+\S+\s+)(.+)$', c)
    if m_tr:
        try:
            j = json.loads(m_tr.group(2))
            j2 = mc.upgrade_text_component(j, cmd_rewriter=upgrade_embedded_command)
            return m_tr.group(1) + json.dumps(j2, ensure_ascii=False, separators=(",", ":"))
        except Exception:
            pass
    c = upgrade_gamerule_in_cmd(c)
    c = rename_game_obj(c)
    return c


def rewrite_sign_click_commands_in_snbt(snbt: str) -> str:
    """Inside DFU-upgraded sign SNBT, recursively upgrade any click_event command strings."""
    # Pattern: click_event:{action:"run_command",command:"..."}
    # Walk for `command:"..."` or `command:'...'`
    out = []
    i = 0
    n = len(snbt)
    key = "command:"
    while i < n:
        if snbt.startswith(key, i) and i + len(key) < n and snbt[i + len(key)] in ('"', "'"):
            q = snbt[i + len(key)]
            j = i + len(key) + 1
            buf = []
            while j < n:
                ch = snbt[j]
                if ch == "\\" and j + 1 < n:
                    buf.append(snbt[j + 1])
                    j += 2
                    continue
                if ch == q:
                    break
                buf.append(ch)
                j += 1
            raw_cmd = "".join(buf)
            new_cmd = upgrade_embedded_command(raw_cmd)
            out.append("command:" + json.dumps(new_cmd, ensure_ascii=False))
            i = j + 1
            continue
        out.append(snbt[i])
        i += 1
    return "".join(out)


def clean_upgraded_sign_be_snbt(dfu_snbt: str) -> str:
    """Strip legacy Text1..4/Color/id/x/y/z keys from DFU-upgraded sign SNBT leaving clean MC 26.3 front_text/back_text."""
    m = mc.parse_snbt_top_level_map(dfu_snbt)
    keep = {}
    for k in ("front_text", "back_text", "is_waxed", "allow_op_features"):
        if k in m:
            keep[k] = rewrite_sign_click_commands_in_snbt(m[k])
    if "allow_op_features" not in keep:
        keep["allow_op_features"] = "1b"
    return "{" + ",".join(f"{k}:{v}" for k, v in keep.items()) + "}"


def upgrade_mca_command_blocks():
    records = []
    with open(AUDIT_MCA, encoding="utf-8") as f:
        for line in f:
            records.append(json.loads(line))

    # Collect batch DFU jobs for:
    # 1. item NBT in `give <sel> <item>{<nbt>}` and `replaceitem ... <item>{<nbt>}`
    # 2. sign block_entity NBT in `setblock ... sign[...]{...}` and `execute if/unless block ... sign{...}`
    item_reqs = []
    sign_reqs = []

    def extract_item_nbt_calls(idx: int, cmd: str):
        c = cmd.strip().lstrip("/")
        # Replaceitem
        m_ri = re.match(r'^replaceitem\s+entity\s+(\S+)\s+(\S+)\s+([a-z0-9_:-]+)(\{.*\})(?:\s+(\d+))?$', c)
        if m_ri:
            item_reqs.append({
                "id": f"ri:{idx}",
                "snbt": f'{{id:"{mc.fix_item_id(m_ri.group(3))}",Count:1b,tag:{m_ri.group(4)}}}',
            })
            return
        # Give (possibly after `execute ... run `)
        m_g = re.search(r'(?:^|\brun\s+)give\s+(\S+)\s+([a-z0-9_:-]+)\{', c)
        if m_g:
            brace_start = m_g.end() - 1
            brace_end = mc.find_balanced(c, brace_start, "{", "}")
            if brace_end != -1:
                nbt = c[brace_start : brace_end + 1]
                item_reqs.append({
                    "id": f"give:{idx}",
                    "snbt": f'{{id:"{mc.fix_item_id(m_g.group(2))}",Count:1b,tag:{nbt}}}',
                })
                return
        # setblock / if block with sign{...}
        m_sg = re.search(r'(?:setblock|(?:if|unless)\s+block)\s+\S+\s+\S+\s+\S+\s+([a-z0-9_:-]*sign(?:\[[^\]]*\])?)\{', c)
        if m_sg:
            brace_start = m_sg.end() - 1
            brace_end = mc.find_balanced(c, brace_start, "{", "}")
            if brace_end != -1:
                nbt = c[brace_start : brace_end + 1]
                # Inject id:"minecraft:sign" for DFU
                inner = nbt[1:-1].strip()
                sign_reqs.append({
                    "id": f"sign:{idx}",
                    "snbt": f'{{id:"minecraft:sign",{inner}}}',
                })

    for idx, rec in enumerate(records):
        if rec["kind"] == "command_block" and rec["Command"].strip():
            extract_item_nbt_calls(idx, rec["Command"])

    item_dfu = {}
    if item_reqs:
        res = mc.run_dfu_batch("item", FROM_DV, item_reqs)
        ierr = 0
        for r in res:
            if "error" in r:
                ierr += 1
                print("IF ITEM DFU ERR:", r)
            else:
                item_dfu[r["id"]] = r["snbt"]
        print(f"Island Fall MCA: upgraded {len(item_dfu)} /give & /replaceitem NBTs via Mojang DFU (errs={ierr})")

    sign_dfu = {}
    if sign_reqs:
        res = mc.run_dfu_batch("block_entity", FROM_DV, sign_reqs)
        serr = 0
        for r in res:
            if "error" in r:
                serr += 1
                print("IF SIGN DFU ERR:", r)
            else:
                sign_dfu[r["id"]] = clean_upgraded_sign_be_snbt(r["snbt"])
        print(f"Island Fall MCA: upgraded {len(sign_dfu)} sign block_entity NBTs via Mojang DFU (errs={serr})")

    patches = {}
    sb_patched = 0
    cb_patched = 0

    for idx, rec in enumerate(records):
        key = f"{rec['x']},{rec['y']},{rec['z']}"
        if rec["kind"] == "structure_block":
            raw_name = rec.get("name", "")
            clean = sanitize_structure_name(raw_name)
            if clean and clean != raw_name:
                patches[key] = {"name": clean}
                sb_patched += 1
            continue

        orig = rec.get("Command", "")
        c = orig.strip()
        if not c:
            continue
        c = c.lstrip("/").strip()

        # Clean original Minermen scratch notes & accidental trailing backticks
        if re.fullmatch(r'\d+\s+\d+\s+\d+', c):
            patches[key] = {"Command": ""}
            cb_patched += 1
            continue
        c = c.rstrip("`").strip()
        c = c.replace("minecraft:stones", "minecraft:stone")
        c = re.sub(r',r=(\d+)\]', r',distance=..\1]', c)
        if c.startswith("effect @"):
            c = "effect give " + c[len("effect "):]

        # 1. replaceitem -> item replace
        m_ri_nbt = re.match(r'^replaceitem\s+entity\s+(\S+)\s+(\S+)\s+([a-z0-9_:-]+)(\{.*\})(?:\s+(\d+))?$', c)
        if m_ri_nbt and f"ri:{idx}" in item_dfu:
            item_spec = mc.format_item_from_dfu_snbt(item_dfu[f"ri:{idx}"])
            cnt = f" {m_ri_nbt.group(5)}" if m_ri_nbt.group(5) else ""
            c = f"item replace entity {m_ri_nbt.group(1)} {m_ri_nbt.group(2)} with {item_spec}{cnt}"
        else:
            m_ri = re.match(r'^replaceitem\s+entity\s+(\S+)\s+(\S+)\s+(\S+)(?:\s+(\d+))?$', c)
            if m_ri:
                cnt = f" {m_ri.group(4)}" if m_ri.group(4) else ""
                c = f"item replace entity {m_ri.group(1)} {m_ri.group(2)} with {mc.fix_item_id(m_ri.group(3))}{cnt}"

        # 2. give with item NBT -> MC 26.3 components
        if f"give:{idx}" in item_dfu:
            m_g = re.search(r'(?:^|\brun\s+)give\s+(\S+)\s+([a-z0-9_:-]+)\{', c)
            if m_g:
                b0 = m_g.end() - 1
                b1 = mc.find_balanced(c, b0, "{", "}")
                if b1 != -1:
                    item_spec = mc.format_item_from_dfu_snbt(item_dfu[f"give:{idx}"])
                    item_spec = rewrite_sign_click_commands_in_snbt(item_spec)
                    item_start = m_g.start(2)
                    c = c[:item_start] + item_spec + c[b1 + 1 :]

        # 3. sign setblock / execute if block -> MC 26.3 front_text
        if f"sign:{idx}" in sign_dfu:
            m_sg = re.search(r'(?:setblock|(?:if|unless)\s+block)\s+\S+\s+\S+\s+\S+\s+([a-z0-9_:-]*sign(?:\[[^\]]*\])?)\{', c)
            if m_sg:
                b0 = m_sg.end() - 1
                b1 = mc.find_balanced(c, b0, "{", "}")
                if b1 != -1:
                    new_snbt = sign_dfu[f"sign:{idx}"]
                    # For `if block` / `unless block`, only match front_text color/messages (don't fail on allow_op_features/back_text!)
                    if "if block" in m_sg.group(0) or "unless block" in m_sg.group(0):
                        sm = mc.parse_snbt_top_level_map(new_snbt)
                        if "front_text" in sm:
                            # Match color inside front_text (Island Fall toggles sign green/black to check settings!)
                            fm = mc.parse_snbt_top_level_map(sm["front_text"])
                            if "color" in fm:
                                new_snbt = f'{{front_text:{{color:{fm["color"]}}}}}'
                            else:
                                new_snbt = f'{{front_text:{sm["front_text"]}}}'
                    c = c[:b0] + new_snbt + c[b1 + 1 :]

        # 4. tellraw / title JSON upgrades
        m_tr = re.match(r'^((?:execute\s+.*?\brun\s+)?(?:tellraw\s+\S+|title\s+\S+\s+(?:title|subtitle|actionbar))\s+)(.+)$', c)
        if m_tr:
            try:
                j = json.loads(m_tr.group(2))
                j2 = mc.upgrade_text_component(j, cmd_rewriter=upgrade_embedded_command)
                c = m_tr.group(1) + json.dumps(j2, ensure_ascii=False, separators=(",", ":"))
            except Exception:
                pass

        # 5. Legacy NBT snippets (ActiveEffects, CustomPotionEffects, etc.)
        c = mc.upgrade_legacy_nbt_snippet(c)

        # 6. Particle upgrades
        c = mc.upgrade_particle_command(c)

        # 7. Gamerule upgrades (camelCase -> snake_case)
        c = upgrade_gamerule_in_cmd(c)

        # 8. Rename colliding objective `game` -> `if_leave`
        c = rename_game_obj(c)

        # 9. Scope selectors to finlandia:island_fall!
        c = mc.scope_selectors_in_command(c, TAG, IF_BOX)

        if c != orig:
            patches[key] = {"Command": c}
            cb_patched += 1

    PATCH_FILE.write_text(json.dumps(patches, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Island Fall patches prepared: {cb_patched} command blocks, {sb_patched} structure blocks.")

    if DST_MAP.exists():
        shutil.rmtree(DST_MAP)
    DST_MAP.mkdir(parents=True, exist_ok=True)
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
            str(PATCH_FILE),
        ],
        check=True,
    )
    if (ov / "entities").exists():
        shutil.copytree(ov / "entities", DST_MAP / "entities")

    # Remap all Island Fall map artworks by +1000 so they never collide with Arbalist (0..56)!
    subprocess.run(
        [
            mc.JAVA_BIN,
            "-Xmx2G",
            "-cp",
            f"/home/antigravity/realms-imports:{cp}",
            "Mc263Tool",
            "remap-maps",
            str(DST_MAP / "entities"),
            str(DST_MAP / "region"),
            str(SRC_UPG / "data" / "minecraft" / "maps"),
            str(DST_MAP / "maps"),
            "1000",
            str(DST_DP_IF / "structure"),
        ],
        check=True,
    )


def emit_scoreboard_seed():
    raw_sb = AUDIT_SB.read_text(encoding="utf-8")
    sb_data = json.loads(raw_sb[raw_sb.find('{"'):])
    data = sb_data.get("data", sb_data)
    clean_objs = []
    for o in data.get("Objectives", []):
        name = "if_leave" if o["Name"] == "game" else o["Name"]
        clean_objs.append({
            "Name": name,
            "CriteriaName": o.get("CriteriaName") or "dummy",
            "DisplayName": o.get("DisplayName", name),
        })
    clean_teams = []
    for t in data.get("Teams", []):
        tcopy = dict(t)
        tcopy["Players"] = []
        clean_teams.append(tcopy)
    # Keep entity UUID / fake-player scores (Island Fall's armor_stand `map` scores etc.)
    clean_scores = []
    for s in data.get("PlayerScores", []):
        sc = dict(s)
        if sc.get("Objective") == "game":
            sc["Objective"] = "if_leave"
        clean_scores.append(sc)
    (DST_MAP / "scoreboard_seed.json").write_text(
        json.dumps({"Objectives": clean_objs, "Teams": clean_teams, "PlayerScores": clean_scores}),
        encoding="utf-8",
    )
    print(f"Island Fall scoreboard seed emitted: {len(clean_objs)} objs, {len(clean_teams)} teams, {len(clean_scores)} scores.")


def main():
    upgrade_mctools_loot_tables()
    upgrade_island_fall_functions()
    upgrade_structures()
    upgrade_mca_command_blocks()
    emit_scoreboard_seed()
    print("=== ISLAND FALL PORT COMPLETE ===")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""
Ports Makers Wars II v2.4.0 (native MC 26.3) into finlandia:makers_wars dimension:
- Scopes all mw advancements with a minecraft:location_check dimension guard
- Replaces minecraft:overworld -> finlandia:makers_wars
- Scopes @a/@p/@r to tag=finlandia_mw and @e to the finlandia:makers_wars bounding box
- Wraps mw:load, mw:tick, all advancement rewards, and all scheduled functions in
  `execute in finlandia:makers_wars run function mw:_dim/...`
- Removes global-disruptive commands (setworldspawn, gamerule block_drops false, reduced_debug_info)
- Copies native 26.3 region & entities .mca files into staged/maps/makers_wars/
"""
import json
import pathlib
import re
import shutil

SRC_WORLD = pathlib.Path("/home/antigravity/realms-imports/makers-wars/extracted/Makers Wars II")
SRC_DP = pathlib.Path("/home/antigravity/realms-imports/makers-wars/datapack_src/data/mw")
DST_DP = pathlib.Path("/home/antigravity/realms-imports/staged/data/mw")
DST_MAP = pathlib.Path("/home/antigravity/realms-imports/staged/maps/makers_wars")

DIM = "finlandia:makers_wars"
TAG = "finlandia_mw"
DIM_CHECK = {
    "type": "minecraft:location_check",
    "predicate": {"dimension": DIM},
}

# World-limited selector option (sets worldLimited=true without overriding x/y/z sort origin or excluding y=-1000!)
MW_BOX = "distance=0.."


def scope_selectors_in_command(line: str) -> str:
    """Scope @a/@p/@r/@e selectors in a single mcfunction command line cleanly."""
    out = []
    i = 0
    n = len(line)
    in_str = None
    while i < n:
        ch = line[i]
        # Track strings so we don't accidentally rewrite inside JSON strings unless selector inside tellraw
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
            # Make sure it's not part of an email/word (preceded by alnum)
            if i > 0 and (line[i - 1].isalnum() or line[i - 1] == "_"):
                out.append(ch)
                i += 1
                continue
            j = i + 2
            args = None
            if j < n and line[j] == "[":
                # Find matching ]
                depth = 0
                k = j
                s_in = None
                while k < n:
                    c = line[k]
                    if s_in:
                        if c == "\\" and k + 1 < n:
                            k += 2
                            continue
                        if c == s_in:
                            s_in = None
                    else:
                        if c in ('"', "'"):
                            s_in = c
                        elif c == "[":
                            depth += 1
                        elif c == "]":
                            depth -= 1
                            if depth == 0:
                                args = line[j + 1 : k]
                                j = k + 1
                                break
                    k += 1

            if sel in ("a", "p", "r"):
                if args is None:
                    out.append(f"@{sel}[tag={TAG}]")
                elif f"tag={TAG}" not in args:
                    out.append(f"@{sel}[tag={TAG},{args}]" if args.strip() else f"@{sel}[tag={TAG}]")
                else:
                    out.append(f"@{sel}[{args}]")
            elif sel == "e":
                if args is None:
                    out.append(f"@e[{MW_BOX}]")
                else:
                    # If already constrained by distance= or dx= (dimension-local!), leave as-is
                    has_local = bool(re.search(r"(^|,)\s*(distance|dx|dy|dz)\s*=", args))
                    if has_local:
                        out.append(f"@e[{args}]")
                    else:
                        out.append(f"@e[{MW_BOX},{args}]" if args.strip() else f"@e[{MW_BOX}]")
            i = j
            continue

        out.append(ch)
        i += 1
    return "".join(out)


def rewrite_tellraw_selectors(line: str) -> str:
    """Also scope JSON selector strings like \"selector\":\"@a[...]\" inside tellraw/title."""
    def repl(m):
        sel_str = m.group(1)
        scoped = scope_selectors_in_command(sel_str)
        return f'"selector":"{scoped}"'
    return re.sub(r'"selector"\s*:\s*"([^"]+)"', repl, line)


def main():
    if DST_DP.exists():
        shutil.rmtree(DST_DP)
    shutil.copytree(SRC_DP, DST_DP)

    # 1. Scope all advancements with finlandia:makers_wars location_check
    adv_rewards = set()
    adv_count = 0
    for adv_file in sorted((DST_DP / "advancement").rglob("*.json")):
        data = json.loads(adv_file.read_text(encoding="utf-8"))
        for crit_name, crit in data.get("criteria", {}).items():
            cond = crit.setdefault("conditions", {})
            existing = cond.get("player")
            if existing is None:
                cond["player"] = DIM_CHECK
            else:
                cond["player"] = {
                    "type": "minecraft:all_of",
                    "terms": [DIM_CHECK, existing],
                }
        rew = data.get("rewards", {}).get("function")
        if rew and rew.startswith("mw:"):
            adv_rewards.add(rew[3:])
        adv_file.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
        adv_count += 1

    # 2. Scope bounds predicate to finlandia:makers_wars too
    bounds_p = DST_DP / "predicate" / "bounds.json"
    if bounds_p.exists():
        bdata = json.loads(bounds_p.read_text(encoding="utf-8"))
        bdata.setdefault("predicate", {})["dimension"] = DIM
        bounds_p.write_text(json.dumps(bdata, indent=2) + "\n", encoding="utf-8")

    # 3. Rewrite all mcfunctions & discover all scheduled functions
    scheduled_funcs = set()
    fn_dir = DST_DP / "function"
    fn_count = 0
    for fn_file in sorted(fn_dir.rglob("*.mcfunction")):
        rel = fn_file.relative_to(fn_dir).as_posix()[:-len(".mcfunction")]
        lines = fn_file.read_text(encoding="utf-8").splitlines()
        new_lines = []
        for raw in lines:
            stripped = raw.strip()
            if not stripped or stripped.startswith("#"):
                new_lines.append(raw)
                continue

            # Filter out server-wide disruptive commands in multi-game server
            if stripped.startswith("setworldspawn "):
                new_lines.append("# [finlandia] skipped global: " + stripped)
                continue
            if stripped.startswith("gamerule "):
                # Never disable global block drops, reduced debug info, or survival gamerules
                rule_name = stripped.split()[1] if len(stripped.split()) > 1 else ""
                if rule_name in (
                    "block_drops",
                    "reduced_debug_info",
                    "keep_inventory",
                    "immediate_respawn",
                    "advance_time",
                    "advance_weather",
                    "spawn_mobs",
                    "spawn_monsters",
                    "random_tick_speed",
                    "mob_griefing",
                    "natural_health_regeneration",
                    "fire_spread_radius_around_player",
                    "limited_crafting",
                    "respawn_radius",
                    "entity_drops",
                    "allow_entering_nether_using_portals",
                    "raids",
                    "spawn_patrols",
                    "spawn_phantoms",
                    "spawn_wandering_traders",
                    "spawn_wardens",
                    "spread_vines",
                    "spectators_generate_chunks",
                ):
                    new_lines.append("# [finlandia] skipped global gamerule: " + stripped)
                    continue
            if stripped.startswith("scoreboard objectives setdisplay "):
                # Keep Makers Wars from clobbering global tab/sidebar outside MW or keep list safe
                new_lines.append("# [finlandia] skipped global setdisplay: " + stripped)
                continue

            # Replace overworld dimension reference
            line = raw.replace("minecraft:overworld", DIM)

            # Track scheduled mw: functions so we wrap them in `execute in finlandia:makers_wars`
            for m in re.finditer(r"schedule\s+function\s+mw:([a-z0-9_./-]+)", line):
                scheduled_funcs.add(m.group(1))

            # Scope selectors
            line = scope_selectors_in_command(line)
            line = rewrite_tellraw_selectors(line)
            new_lines.append(line)

        fn_file.write_text("\n".join(new_lines) + "\n", encoding="utf-8")
        fn_count += 1

    # 4. Wrap entrypoints (load, tick, all advancement rewards, all scheduled functions)
    # so they ALWAYS execute in finlandia:makers_wars (even when triggered via /schedule!)
    to_wrap = {"load", "tick"} | adv_rewards | scheduled_funcs
    wrapped = 0
    for rel in sorted(to_wrap):
        orig = fn_dir / f"{rel}.mcfunction"
        if not orig.exists():
            continue
        body_dest = fn_dir / "_dim" / f"{rel}.mcfunction"
        body_dest.parent.mkdir(parents=True, exist_ok=True)
        body_dest.write_text(orig.read_text(encoding="utf-8"), encoding="utf-8")
        orig.write_text(f"execute in {DIM} run function mw:_dim/{rel}\n", encoding="utf-8")
        wrapped += 1

    # 5. Copy native MC 26.3 world regions & entities
    if DST_MAP.exists():
        shutil.rmtree(DST_MAP)
    DST_MAP.mkdir(parents=True, exist_ok=True)
    ov = SRC_WORLD / "dimensions" / "minecraft" / "overworld"
    for sub in ("region", "entities"):
        if (ov / sub).exists():
            shutil.copytree(ov / sub, DST_MAP / sub)

    print(
        f"Makers Wars II ported cleanly: {adv_count} advancements scoped, "
        f"{fn_count} functions rewritten, {wrapped} entrypoints dimension-wrapped."
    )


if __name__ == "__main__":
    main()

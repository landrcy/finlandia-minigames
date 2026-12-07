#!/usr/bin/env python3
"""
Prunes unused void/distant terrain chunks from all 6 region-based v4.0.0 maps and prepares
clean upgrade-work/ directories for Mojang MC 26.3 --forceUpgrade (while copying native 26.3
Ultimate Spleef cleanly).
"""
import glob
import os
import pathlib
import re
import shutil
import subprocess
import zlib
import gzip
from concurrent.futures import ProcessPoolExecutor

BASE = pathlib.Path("/home/antigravity/realms-imports/v4_downloads/unpacked")
WORK = pathlib.Path("/home/antigravity/realms-imports/upgrade-work-v4")
AIR_BLOCKS = {
    b"minecraft:air",
    b"minecraft:cave_air",
    b"minecraft:void_air",
    b"minecraft:plains",
    b"minecraft:the_void",
    b"minecraft:full",
    b"minecraft:empty",
}
MC_ID_RE = re.compile(rb"[a-z0-9_]+:[a-z0-9_]+")

# Prop Hunt's 11 active sites (lobby + 6 official maps + 4 custom map build slots)
PROPHUNT_SITES = [
    (-272, -2379),
    (-12520, 192),
    (-10981, 490),
    (-9653, 497),
    (-7822, 449),
    (-6363, 220),
    (-4937, 214),
    (-500, -5500),
    (-2000, -5500),
    (-3500, -5500),
    (-5000, -5500),
    (-5500, 30),
]
PROPHUNT_KEEP_RADIUS_CHUNKS = 12  # +-192 blocks (384x384) around every map center
NAME_RE = re.compile(rb'\x08\x00\x04Name\x00(.)')
BLOCK_STATES_RE = re.compile(rb'\x0a\x00\x0cblock_states')


def chunk_has_non_air_blocks(nb, is_263):
    if not is_263:
        for m in NAME_RE.finditer(nb):
            ln = m.group(1)[0]
            s = nb[m.end() : m.end() + ln]
            if s not in (b"minecraft:air", b"minecraft:cave_air", b"minecraft:void_air"):
                return True
        if b"minecraft:command_block" in nb or b"minecraft:structure_block" in nb or b"minecraft:sign" in nb or b"minecraft:chest" in nb:
            return True
        return False
    # MC 26.3: palette entries inside block_states can be plain strings OR {Name:...}
    for m in BLOCK_STATES_RE.finditer(nb):
        # Look only in the slice before the next 'biomes' compound
        start = m.end()
        bi = nb.find(b"\x0a\x00\x06biomes", start)
        sl = nb[start : bi if bi != -1 else start + 4096]
        for bm in MC_ID_RE.finditer(sl):
            s = bm.group(0)
            if s not in (b"minecraft:air", b"minecraft:cave_air", b"minecraft:void_air"):
                return True
    if b"minecraft:command_block" in nb or b"minecraft:structure_block" in nb:
        return True
    return False


def is_prophunt_chunk_in_bounds(cx, cz):
    for sx, sz in PROPHUNT_SITES:
        scx, scz = sx >> 4, sz >> 4
        if abs(cx - scx) <= PROPHUNT_KEEP_RADIUS_CHUNKS and abs(cz - scz) <= PROPHUNT_KEEP_RADIUS_CHUNKS:
            return True
    return False


def prune_region_file(args):
    src_mca, dst_mca, mode = args
    bn = os.path.basename(src_mca)
    m = re.match(r"^r\.(-?\d+)\.(-?\d+)\.mca$", bn)
    if not m:
        return (bn, 0, 0)
    rx, rz = int(m.group(1)), int(m.group(2))

    # Fast reject whole region file for prophunt if no chunk inside can be within any site
    if mode == "prophunt":
        r_min_cx, r_max_cx = rx * 32, rx * 32 + 31
        r_min_cz, r_max_cz = rz * 32, rz * 32 + 31
        any_near = False
        for sx, sz in PROPHUNT_SITES:
            scx, scz = sx >> 4, sz >> 4
            if (scx + PROPHUNT_KEEP_RADIUS_CHUNKS >= r_min_cx and scx - PROPHUNT_KEEP_RADIUS_CHUNKS <= r_max_cx
                    and scz + PROPHUNT_KEEP_RADIUS_CHUNKS >= r_min_cz and scz - PROPHUNT_KEEP_RADIUS_CHUNKS <= r_max_cz):
                any_near = True
                break
        if not any_near:
            return (bn, 0, 0)

    raw = open(src_mca, "rb").read()
    if len(raw) < 8192:
        return (bn, 0, 0)

    kept_chunks = []
    for i in range(1024):
        sectors = raw[i * 4 + 3]
        if sectors == 0:
            continue
        cx = rx * 32 + (i % 32)
        cz = rz * 32 + (i // 32)
        if mode == "prophunt" and not is_prophunt_chunk_in_bounds(cx, cz):
            continue

        off = int.from_bytes(raw[i * 4 : i * 4 + 3], "big") * 4096
        if off + 5 > len(raw):
            continue
        length = int.from_bytes(raw[off : off + 4], "big")
        ctype = raw[off + 4]
        chunk_payload = raw[off : off + 4 + length]

        if mode == "prophunt":
            kept_chunks.append((i, raw[4096 + i * 4 : 4096 + i * 4 + 4], chunk_payload))
            continue

        try:
            nb = zlib.decompress(raw[off + 5 : off + 4 + length]) if ctype == 2 else gzip.decompress(raw[off + 5 : off + 4 + length])
        except Exception:
            continue

        if chunk_has_non_air_blocks(nb, is_263=(mode == "void_263")):
            ts = raw[4096 + i * 4 : 4096 + i * 4 + 4]
            kept_chunks.append((i, ts, chunk_payload))

    if not kept_chunks:
        return (bn, 0, 0)

    loc_table = bytearray(4096)
    ts_table = bytearray(4096)
    body = bytearray()
    cur_sector = 2
    for idx, ts, payload in kept_chunks:
        sec_cnt = (len(payload) + 4095) // 4096
        loc_table[idx * 4 : idx * 4 + 3] = cur_sector.to_bytes(3, "big")
        loc_table[idx * 4 + 3] = sec_cnt
        ts_table[idx * 4 : idx * 4 + 4] = ts
        body.extend(payload)
        pad = sec_cnt * 4096 - len(payload)
        if pad:
            body.extend(b"\x00" * pad)
        cur_sector += sec_cnt

    os.makedirs(os.path.dirname(dst_mca), exist_ok=True)
    with open(dst_mca, "wb") as out:
        out.write(loc_table)
        out.write(ts_table)
        out.write(body)
    return (bn, len(kept_chunks), os.path.getsize(dst_mca))


def prepare_one(name, mode="void"):
    src_dir = next((BASE / name).rglob("level.dat")).parent
    dst_dir = WORK / name
    if dst_dir.exists():
        shutil.rmtree(dst_dir)
    dst_dir.mkdir(parents=True, exist_ok=True)

    # Detect 26.x dimensions/minecraft/overworld vs legacy region/
    is_26x = (src_dir / "dimensions/minecraft/overworld/region").is_dir()
    src_reg = src_dir / ("dimensions/minecraft/overworld/region" if is_26x else "region")
    src_ent = src_dir / ("dimensions/minecraft/overworld/entities" if is_26x else "entities")
    dst_reg = dst_dir / ("dimensions/minecraft/overworld/region" if is_26x else "region")
    dst_ent = dst_dir / ("dimensions/minecraft/overworld/entities" if is_26x else "entities")

    shutil.copy2(src_dir / "level.dat", dst_dir / "level.dat")
    for extra in ["data", "generated", "structures"]:
        sp = src_dir / extra
        if sp.is_dir():
            shutil.copytree(sp, dst_dir / extra)
    if is_26x:
        dim_data = src_dir / "dimensions/minecraft/overworld/data"
        if dim_data.is_dir():
            shutil.copytree(dim_data, dst_dir / "dimensions/minecraft/overworld/data")

    # Prune regions
    dst_reg.mkdir(parents=True, exist_ok=True)
    mcas = sorted(glob.glob(str(src_reg / "*.mca")))
    tasks = [(m, str(dst_reg / os.path.basename(m)), mode) for m in mcas]
    with ProcessPoolExecutor() as ex:
        res = list(ex.map(prune_region_file, tasks))
    kept_regs = [r for r in res if r[1] > 0]
    total_sz = sum(r[2] for r in kept_regs)

    # Copy or prune entities
    if src_ent.is_dir():
        if mode == "prophunt":
            dst_ent.mkdir(parents=True, exist_ok=True)
            emcas = sorted(glob.glob(str(src_ent / "*.mca")))
            etasks = [(m, str(dst_ent / os.path.basename(m)), "prophunt_entities") for m in emcas]
            # Wait: filter entity mcas by bounds too!
            kept_reg_names = {r[0] for r in kept_regs}
            etasks = [(m, str(dst_ent / os.path.basename(m)), "prophunt") for m in emcas if os.path.basename(m) in kept_reg_names]
            # Actually for entity mcas, keep every chunk whose cx, cz is in bounds!
            for m_path in emcas:
                bn = os.path.basename(m_path)
                if bn in kept_reg_names:
                    shutil.copy2(m_path, dst_ent / bn)
        else:
            # Copy only entity files matching kept regions (plus any non-empty entity files)
            dst_ent.mkdir(parents=True, exist_ok=True)
            kept_reg_names = {r[0] for r in kept_regs}
            for emca in sorted(src_ent.glob("*.mca")):
                if emca.stat().st_size > 0 and (emca.name in kept_reg_names or len(kept_reg_names) == 0):
                    shutil.copy2(emca, dst_ent / emca.name)

    ent_sz = sum(f.stat().st_size for f in dst_ent.glob("*.mca")) if dst_ent.is_dir() else 0
    print(f"[{name:14s}] 26x={is_26x} regs={len(kept_regs):3d}/{len(mcas):3d} chunks={sum(r[1] for r in kept_regs):5d} | reg={total_sz/1024/1024:5.1f}MB ent={ent_sz/1024/1024:4.1f}MB")


if __name__ == "__main__":
    WORK.mkdir(parents=True, exist_ok=True)
    prepare_one("lucky_pillars", "void")
    prepare_one("elytra_race", "void")
    prepare_one("spleef", "void_263")
    prepare_one("hideandseek", "void")
    prepare_one("prophunt", "prophunt")
    prepare_one("backstabbed", "void")

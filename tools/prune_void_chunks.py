import os, sys, zlib, gzip, glob, re, shutil, struct
from concurrent.futures import ProcessPoolExecutor

NAME_RE = re.compile(rb'\x08\x00\x04Name\x00(.)')

def prune_region_file(args):
    src_mca, dst_mca, is_pre_113 = args
    raw = open(src_mca, "rb").read()
    if len(raw) < 8192:
        return (os.path.basename(src_mca), 0, 0)
    if is_pre_113:
        # Beaconators 1.8 is only 4 files (9 MB total); keep all chunks verbatim for Mojang DFU!
        shutil.copy2(src_mca, dst_mca)
        return (os.path.basename(src_mca), 1, os.path.getsize(dst_mca))

    kept_chunks = []
    for i in range(1024):
        sectors = raw[i*4+3]
        if sectors == 0:
            continue
        off = int.from_bytes(raw[i*4:i*4+3], 'big') * 4096
        if off + 5 > len(raw):
            continue
        length = int.from_bytes(raw[off:off+4], 'big')
        ctype = raw[off+4]
        chunk_payload = raw[off:off+4+length]
        try:
            nb = zlib.decompress(raw[off+5:off+4+length]) if ctype == 2 else gzip.decompress(raw[off+5:off+4+length])
        except Exception:
            continue
        non_air = False
        # Keep any chunk that has non-air blocks OR block_entities OR entities
        for m in NAME_RE.finditer(nb):
            ln = m.group(1)[0]
            s = nb[m.end():m.end()+ln]
            if s not in (b'minecraft:air', b'minecraft:cave_air', b'minecraft:void_air'):
                non_air = True
                break
        if not non_air:
            # Check if chunk contains any non-empty TileEntities/block_entities/Entities
            if (b'command_block' in nb or b'structure_block' in nb or b'sign' in nb or b'chest' in nb):
                non_air = True
        if non_air:
            ts = raw[4096 + i*4 : 4096 + i*4 + 4]
            kept_chunks.append((i, ts, chunk_payload))

    if not kept_chunks:
        return (os.path.basename(src_mca), 0, 0)

    # Rebuild compact valid Anvil .mca file
    loc_table = bytearray(4096)
    ts_table = bytearray(4096)
    body = bytearray()
    cur_sector = 2  # first 2 sectors are header tables
    for idx, ts, payload in kept_chunks:
        sec_cnt = (len(payload) + 4095) // 4096
        loc_table[idx*4 : idx*4+3] = cur_sector.to_bytes(3, 'big')
        loc_table[idx*4+3] = sec_cnt
        ts_table[idx*4 : idx*4+4] = ts
        body.extend(payload)
        pad = sec_cnt * 4096 - len(payload)
        if pad:
            body.extend(b'\x00' * pad)
        cur_sector += sec_cnt

    os.makedirs(os.path.dirname(dst_mca), exist_ok=True)
    with open(dst_mca, "wb") as out:
        out.write(loc_table)
        out.write(ts_table)
        out.write(body)
    return (os.path.basename(src_mca), len(kept_chunks), os.path.getsize(dst_mca))

def prepare_world(name, src_dir, dst_dir, is_pre_113=False):
    if os.path.exists(dst_dir):
        shutil.rmtree(dst_dir)
    os.makedirs(dst_dir, exist_ok=True)
    for item in ["level.dat", "data", "entities", "generated", "structures"]:
        sp = os.path.join(src_dir, item)
        dp = os.path.join(dst_dir, item)
        if os.path.isdir(sp):
            shutil.copytree(sp, dp)
        elif os.path.isfile(sp):
            shutil.copy2(sp, dp)
    os.makedirs(os.path.join(dst_dir, "region"), exist_ok=True)
    mcas = sorted(glob.glob(os.path.join(src_dir, "region", "*.mca")))
    tasks = [(m, os.path.join(dst_dir, "region", os.path.basename(m)), is_pre_113) for m in mcas]
    with ProcessPoolExecutor() as ex:
        res = list(ex.map(prune_region_file, tasks))
    kept_regs = [r for r in res if r[1] > 0]
    total_sz = sum(r[2] for r in kept_regs)
    print(f"[{name}] Prepared {len(kept_regs)}/{len(mcas)} regions, {sum(r[1] for r in kept_regs)} chunks, {total_sz/1024/1024:.2f} MB")

prepare_world("beaconators",
    "/home/antigravity/realms-imports/beaconators/extracted/Beaconators v.0.8a",
    "/home/antigravity/realms-imports/upgrade-work/beaconators", is_pre_113=True)
prepare_world("island_fall",
    "/home/antigravity/realms-imports/island-fall/extracted/Island Fall",
    "/home/antigravity/realms-imports/upgrade-work/island_fall", is_pre_113=False)
prepare_world("arbalist",
    "/home/antigravity/realms-imports/arbalist/extracted/dungeon_of_the_arbalist-1.1.4",
    "/home/antigravity/realms-imports/upgrade-work/arbalist", is_pre_113=False)

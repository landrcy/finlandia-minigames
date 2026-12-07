import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Mc263Tool {
    private static final int MC_26_3_DATA_VERSION = 5023;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Pattern MCA_NAME = Pattern.compile("^r\\.(-?\\d+)\\.(-?\\d+)\\.mca$");

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: Mc263Tool <dump-nbt|dump-mca|patch-mca|dfu-batch|upgrade-structures|dump-structures-be> ...");
            System.exit(1);
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        switch (args[0]) {
            case "dump-nbt" -> dumpNbt(Path.of(args[1]));
            case "dump-mca" -> dumpMca(Path.of(args[1]), Path.of(args[2]));
            case "patch-mca" -> patchMca(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]));
            case "dfu-batch" -> dfuBatch(args[1], Integer.parseInt(args[2]), Path.of(args[3]), Path.of(args[4]));
            case "upgrade-structures" -> upgradeStructures(Path.of(args[1]), Path.of(args[2]), Integer.parseInt(args[3]), args.length > 4 ? Path.of(args[4]) : null);
            case "dump-structures-be" -> dumpStructuresBe(Path.of(args[1]), Path.of(args[2]));
            case "remap-maps" -> remapMaps(
                    Path.of(args[1]),
                    Path.of(args[2]),
                    Path.of(args[3]),
                    Path.of(args[4]),
                    Integer.parseInt(args[5]),
                    args.length > 6 ? Path.of(args[6]) : null
            );
            case "remap-block" -> remapBlock(Path.of(args[1]), args[2], args[3]);
            case "prune-263" -> prune263(Path.of(args[1]), Path.of(args[2]));
            default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }

    private static void dumpNbt(Path path) throws IOException {
        CompoundTag tag = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
        JsonElement json = NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, tag);
        System.out.println(GSON.toJson(json));
    }

    private static void dumpMca(Path regionDir, Path outJsonl) throws IOException {
        List<Path> files = Files.list(regionDir)
                .filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches())
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();
        RegionStorageInfo info = new RegionStorageInfo("dump", Level.OVERWORLD, "chunk");
        int cbCount = 0, sbCount = 0, signCount = 0;
        try (BufferedWriter w = Files.newBufferedWriter(outJsonl)) {
            for (Path mca : files) {
                Matcher m = MCA_NAME.matcher(mca.getFileName().toString());
                m.matches();
                int rx = Integer.parseInt(m.group(1));
                int rz = Integer.parseInt(m.group(2));
                try (RegionFile rf = new RegionFile(info, mca, regionDir, false)) {
                    for (int lx = 0; lx < 32; lx++) {
                        for (int lz = 0; lz < 32; lz++) {
                            ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                            if (!rf.hasChunk(cp)) continue;
                            CompoundTag chunk;
                            try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                                if (in == null) continue;
                                chunk = NbtIo.read(in);
                            }
                            ListTag bes = chunk.getListOrEmpty("block_entities");
                            for (int i = 0; i < bes.size(); i++) {
                                CompoundTag be = bes.getCompoundOrEmpty(i);
                                String id = be.getStringOr("id", "");
                                if (id.equals("minecraft:command_block")) {
                                    JsonObject obj = new JsonObject();
                                    obj.addProperty("kind", "command_block");
                                    obj.addProperty("file", mca.getFileName().toString());
                                    obj.addProperty("x", be.getIntOr("x", 0));
                                    obj.addProperty("y", be.getIntOr("y", 0));
                                    obj.addProperty("z", be.getIntOr("z", 0));
                                    obj.addProperty("Command", be.getStringOr("Command", ""));
                                    w.write(GSON.toJson(obj));
                                    w.newLine();
                                    cbCount++;
                                } else if (id.equals("minecraft:structure_block")) {
                                    JsonObject obj = new JsonObject();
                                    obj.addProperty("kind", "structure_block");
                                    obj.addProperty("file", mca.getFileName().toString());
                                    obj.addProperty("x", be.getIntOr("x", 0));
                                    obj.addProperty("y", be.getIntOr("y", 0));
                                    obj.addProperty("z", be.getIntOr("z", 0));
                                    obj.addProperty("name", be.getStringOr("name", ""));
                                    obj.addProperty("mode", be.getStringOr("mode", ""));
                                    w.write(GSON.toJson(obj));
                                    w.newLine();
                                    sbCount++;
                                } else if (id.contains("sign")) {
                                    signCount++;
                                }
                            }
                        }
                    }
                }
            }
        }
        System.out.println("Dumped from " + files.size() + " mca files: " + cbCount + " command_blocks, " + sbCount + " structure_blocks, " + signCount + " signs");
    }

    private static void patchMca(Path srcDir, Path dstDir, Path patchesJson) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(patchesJson)).getAsJsonObject();
        Map<String, JsonObject> patches = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            patches.put(e.getKey(), e.getValue().getAsJsonObject());
        }
        Files.createDirectories(dstDir);
        List<Path> files = Files.list(srcDir)
                .filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches())
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();
        RegionStorageInfo info = new RegionStorageInfo("patch", Level.OVERWORLD, "chunk");
        int applied = 0;
        for (Path src : files) {
            Path dst = dstDir.resolve(src.getFileName());
            Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
            Matcher m = MCA_NAME.matcher(dst.getFileName().toString());
            m.matches();
            int rx = Integer.parseInt(m.group(1));
            int rz = Integer.parseInt(m.group(2));
            try (RegionFile rf = new RegionFile(info, dst, dstDir, false)) {
                for (int lx = 0; lx < 32; lx++) {
                    for (int lz = 0; lz < 32; lz++) {
                        ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                        if (!rf.hasChunk(cp)) continue;
                        CompoundTag chunk;
                        try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                            if (in == null) continue;
                            chunk = NbtIo.read(in);
                        }
                        boolean changed = false;
                        ListTag bes = chunk.getListOrEmpty("block_entities");
                        for (int i = 0; i < bes.size(); i++) {
                            CompoundTag be = bes.getCompoundOrEmpty(i);
                            String key = be.getIntOr("x", 0) + "," + be.getIntOr("y", 0) + "," + be.getIntOr("z", 0);
                            JsonObject patch = patches.get(key);
                            if (patch != null) {
                                if (patch.has("Command")) {
                                    be.putString("Command", patch.get("Command").getAsString());
                                    changed = true;
                                    applied++;
                                }
                                if (patch.has("name")) {
                                    be.putString("name", patch.get("name").getAsString());
                                    changed = true;
                                    applied++;
                                }
                            }
                        }
                        if (changed) {
                            try (DataOutputStream out = rf.getChunkDataOutputStream(cp)) {
                                NbtIo.write(chunk, out);
                            }
                        }
                    }
                }
            }
        }
        System.out.println("Applied " + applied + " patches across " + files.size() + " mca files into " + dstDir);
    }

    private static DSL.TypeReference resolveRef(String type) {
        return switch (type) {
            case "item" -> References.ITEM_STACK;
            case "entity" -> References.ENTITY;
            case "entity_tree" -> References.ENTITY_TREE;
            case "block_entity" -> References.BLOCK_ENTITY;
            case "block_state" -> References.BLOCK_STATE;
            case "text" -> References.TEXT_COMPONENT;
            case "particle" -> References.PARTICLE;
            case "structure" -> References.STRUCTURE;
            default -> throw new IllegalArgumentException("Unknown DFU ref: " + type);
        };
    }

    private static void dfuBatch(String type, int fromVersion, Path inJsonl, Path outJsonl) throws Exception {
        DataFixer fixer = DataFixers.getDataFixer();
        DSL.TypeReference ref = resolveRef(type);
        int ok = 0, err = 0;
        try (BufferedReader r = Files.newBufferedReader(inJsonl);
             BufferedWriter w = Files.newBufferedWriter(outJsonl)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                JsonObject req = JsonParser.parseString(line).getAsJsonObject();
                JsonObject res = new JsonObject();
                if (req.has("id")) res.add("id", req.get("id"));
                try {
                    Tag inputTag;
                    if (req.has("snbt")) {
                        inputTag = TagParser.parseCompoundFully(req.get("snbt").getAsString());
                    } else {
                        inputTag = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, req.get("json"));
                    }
                    Dynamic<Tag> dyn = new Dynamic<>(NbtOps.INSTANCE, inputTag);
                    Dynamic<Tag> updated = fixer.update(ref, dyn, fromVersion, MC_26_3_DATA_VERSION);
                    Tag outTag = updated.getValue();
                    if ((type.equals("entity") || type.equals("entity_tree")) && outTag instanceof CompoundTag ct) {
                        stripLegacyEntityKeys(ct);
                    }
                    res.addProperty("snbt", outTag.toString());
                    res.add("json", NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, outTag));
                    ok++;
                } catch (Exception ex) {
                    res.addProperty("error", ex.getClass().getSimpleName() + ": " + ex.getMessage());
                    err++;
                }
                w.write(GSON.toJson(res));
                w.newLine();
            }
        }
        System.out.println("dfu-batch(" + type + ", " + fromVersion + "->" + MC_26_3_DATA_VERSION + "): ok=" + ok + ", err=" + err);
    }

    private static void stripLegacyEntityKeys(CompoundTag ct) {
        if (ct.contains("equipment")) {
            ct.remove("ArmorItems");
            ct.remove("HandItems");
            ct.remove("body_armor_item");
        }
        if (ct.contains("attributes")) {
            ct.remove("Attributes");
        }
        if (ct.contains("active_effects")) {
            ct.remove("ActiveEffects");
        }
        if (ct.contains("Passengers")) {
            ListTag passengers = ct.getListOrEmpty("Passengers");
            for (int i = 0; i < passengers.size(); i++) {
                CompoundTag p = passengers.getCompoundOrEmpty(i);
                if (!p.isEmpty()) {
                    stripLegacyEntityKeys(p);
                }
            }
        }
    }

    private static void dumpStructuresBe(Path srcDir, Path outJsonl) throws IOException {
        List<Path> files = new ArrayList<>();
        try (var stream = Files.walk(srcDir)) {
            stream.filter(p -> p.toString().endsWith(".nbt")).sorted().forEach(files::add);
        }
        int cb = 0, sb = 0;
        try (BufferedWriter w = Files.newBufferedWriter(outJsonl)) {
            for (Path p : files) {
                CompoundTag root = NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap());
                ListTag blocks = root.getListOrEmpty("blocks");
                for (int i = 0; i < blocks.size(); i++) {
                    CompoundTag b = blocks.getCompoundOrEmpty(i);
                    CompoundTag nbt = b.getCompoundOrEmpty("nbt");
                    if (nbt.isEmpty()) continue;
                    String id = nbt.getStringOr("id", "");
                    if (id.equals("minecraft:command_block") || nbt.contains("Command")) {
                        JsonObject obj = new JsonObject();
                        obj.addProperty("file", srcDir.relativize(p).toString());
                        obj.addProperty("kind", "command_block");
                        obj.addProperty("index", i);
                        obj.addProperty("Command", nbt.getStringOr("Command", ""));
                        w.write(GSON.toJson(obj));
                        w.newLine();
                        cb++;
                    } else if (id.equals("minecraft:structure_block") || (nbt.contains("name") && nbt.contains("mode"))) {
                        JsonObject obj = new JsonObject();
                        obj.addProperty("file", srcDir.relativize(p).toString());
                        obj.addProperty("kind", "structure_block");
                        obj.addProperty("index", i);
                        obj.addProperty("name", nbt.getStringOr("name", ""));
                        w.write(GSON.toJson(obj));
                        w.newLine();
                        sb++;
                    }
                }
            }
        }
        System.out.println("Scanned " + files.size() + " structures: " + cb + " command_blocks, " + sb + " structure_blocks");
    }

    private static void upgradeStructures(Path srcDir, Path dstDir, int defaultFromVersion, Path patchesJson) throws IOException {
        DataFixer fixer = DataFixers.getDataFixer();
        Map<String, JsonObject> filePatches = new HashMap<>();
        String sbPrefix = null;
        if (patchesJson != null && Files.exists(patchesJson)) {
            JsonObject root = JsonParser.parseString(Files.readString(patchesJson)).getAsJsonObject();
            if (root.has("structure_block_prefix")) {
                sbPrefix = root.get("structure_block_prefix").getAsString();
            }
            if (root.has("commands")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("commands").entrySet()) {
                    filePatches.put(e.getKey(), e.getValue().getAsJsonObject());
                }
            }
        }
        List<Path> files = new ArrayList<>();
        try (var stream = Files.walk(srcDir)) {
            stream.filter(p -> p.toString().endsWith(".nbt")).sorted().forEach(files::add);
        }
        int upgraded = 0, patchedBlocks = 0;
        for (Path p : files) {
            CompoundTag root = NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap());
            int dv = root.getIntOr("DataVersion", defaultFromVersion);
            if (dv < MC_26_3_DATA_VERSION) {
                Dynamic<Tag> updated = fixer.update(References.STRUCTURE, new Dynamic<>(NbtOps.INSTANCE, root), dv, MC_26_3_DATA_VERSION);
                root = (CompoundTag) updated.getValue();
                root.putInt("DataVersion", MC_26_3_DATA_VERSION);
            }
            String rel = srcDir.relativize(p).toString();
            JsonObject cmdsForFile = filePatches.get(rel);
            ListTag blocks = root.getListOrEmpty("blocks");
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag b = blocks.getCompoundOrEmpty(i);
                CompoundTag nbt = b.getCompoundOrEmpty("nbt");
                if (nbt.isEmpty()) continue;
                if (cmdsForFile != null && cmdsForFile.has(String.valueOf(i))) {
                    nbt.putString("Command", cmdsForFile.get(String.valueOf(i)).getAsString());
                    patchedBlocks++;
                }
                if (sbPrefix != null && nbt.getStringOr("id", "").equals("minecraft:structure_block")) {
                    String sname = nbt.getStringOr("name", "");
                    if (!sname.isEmpty()) {
                        String clean = sanitizeStructureName(sname, sbPrefix);
                        if (!clean.equals(sname)) {
                            nbt.putString("name", clean);
                            patchedBlocks++;
                        }
                    }
                }
            }
            // Sanitize destination filename if sbPrefix set
            String outRel = rel;
            if (sbPrefix != null) {
                outRel = rel.toLowerCase().replace(' ', '_');
            }
            Path out = dstDir.resolve(outRel);
            Files.createDirectories(out.getParent());
            NbtIo.writeCompressed(root, out);
            upgraded++;
        }
        System.out.println("Upgraded " + upgraded + " structures to DV " + MC_26_3_DATA_VERSION + " (patched " + patchedBlocks + " inner block entities)");
    }

    private static String sanitizeStructureName(String raw, String namespace) {
        String s = raw.trim();
        if (s.startsWith("minecraft:")) s = s.substring("minecraft:".length());
        else if (s.contains(":")) return s.toLowerCase().replace(' ', '_');
        return namespace + ":" + s.toLowerCase().replace(' ', '_');
    }

    private static void remapMaps(
            Path entitiesDir,
            Path regionDir,
            Path srcMapsDir,
            Path dstMapsDir,
            int offset,
            Path structuresDir
    ) throws IOException {
        java.util.Set<Integer> referencedIds = new java.util.TreeSet<>();
        int entityRefs = remapMapsInMcaDir(entitiesDir, "entities", offset, referencedIds);
        int regionRefs = remapMapsInMcaDir(regionDir, "chunk", offset, referencedIds);
        int structRefs = 0;
        if (structuresDir != null && Files.isDirectory(structuresDir)) {
            List<Path> nbtFiles = new ArrayList<>();
            try (var stream = Files.walk(structuresDir)) {
                stream.filter(p -> p.toString().endsWith(".nbt")).sorted().forEach(nbtFiles::add);
            }
            for (Path p : nbtFiles) {
                CompoundTag root = NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap());
                int c = remapMapIdsInTag(root, offset, referencedIds);
                if (c > 0) {
                    NbtIo.writeCompressed(root, p);
                    structRefs += c;
                }
            }
        }

        int copied = 0;
        if (Files.isDirectory(srcMapsDir) && !referencedIds.isEmpty()) {
            Files.createDirectories(dstMapsDir);
            for (int origId : referencedIds) {
                Path srcDat = srcMapsDir.resolve(origId + ".dat");
                if (Files.exists(srcDat)) {
                    Path dstDat = dstMapsDir.resolve((origId + offset) + ".dat");
                    Files.copy(srcDat, dstDat, StandardCopyOption.REPLACE_EXISTING);
                    copied++;
                }
            }
        }
        System.out.println("remap-maps(offset=" + offset + "): remapped entityRefs=" + entityRefs
                + ", regionRefs=" + regionRefs + ", structRefs=" + structRefs
                + ", uniqueMapIds=" + referencedIds.size() + ", copiedDat=" + copied);
    }

    private static int remapMapsInMcaDir(Path dir, String storageType, int offset, java.util.Set<Integer> referencedIds) throws IOException {
        if (dir == null || !Files.isDirectory(dir)) {
            return 0;
        }
        List<Path> files = Files.list(dir)
                .filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches())
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();
        RegionStorageInfo info = new RegionStorageInfo("remap-maps", Level.OVERWORLD, storageType);
        int totalRefs = 0;
        for (Path mca : files) {
            Matcher m = MCA_NAME.matcher(mca.getFileName().toString());
            m.matches();
            int rx = Integer.parseInt(m.group(1));
            int rz = Integer.parseInt(m.group(2));
            try (RegionFile rf = new RegionFile(info, mca, dir, false)) {
                for (int lx = 0; lx < 32; lx++) {
                    for (int lz = 0; lz < 32; lz++) {
                        ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                        if (!rf.hasChunk(cp)) continue;
                        CompoundTag chunk;
                        try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                            if (in == null) continue;
                            chunk = NbtIo.read(in);
                        }
                        int refs = remapMapIdsInTag(chunk, offset, referencedIds);
                        if (refs > 0) {
                            totalRefs += refs;
                            try (DataOutputStream out = rf.getChunkDataOutputStream(cp)) {
                                NbtIo.write(chunk, out);
                            }
                        }
                    }
                }
            }
        }
        return totalRefs;
    }

    private static int remapMapIdsInTag(Tag tag, int offset, java.util.Set<Integer> referencedIds) {
        int count = 0;
        if (tag instanceof CompoundTag ct) {
            if (ct.contains("minecraft:map_id")) {
                int oldId = ct.getIntOr("minecraft:map_id", -1);
                if (oldId >= 0) {
                    referencedIds.add(oldId);
                    ct.putInt("minecraft:map_id", oldId + offset);
                    count++;
                }
            }
            for (String key : new ArrayList<>(ct.keySet())) {
                Tag child = ct.get(key);
                if (child instanceof CompoundTag || child instanceof ListTag) {
                    count += remapMapIdsInTag(child, offset, referencedIds);
                }
            }
        } else if (tag instanceof ListTag lt) {
            for (int i = 0; i < lt.size(); i++) {
                Tag child = lt.get(i);
                if (child instanceof CompoundTag || child instanceof ListTag) {
                    count += remapMapIdsInTag(child, offset, referencedIds);
                }
            }
        }
        return count;
    }

    private static void remapBlock(Path regionDir, String oldId, String newId) throws IOException {
        List<Path> files = Files.list(regionDir)
                .filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches())
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();
        RegionStorageInfo info = new RegionStorageInfo("remap-block", Level.OVERWORLD, "chunk");
        int paletteChanged = 0, beRemoved = 0;
        for (Path mca : files) {
            Matcher m = MCA_NAME.matcher(mca.getFileName().toString());
            m.matches();
            int rx = Integer.parseInt(m.group(1));
            int rz = Integer.parseInt(m.group(2));
            try (RegionFile rf = new RegionFile(info, mca, regionDir, false)) {
                for (int lx = 0; lx < 32; lx++) {
                    for (int lz = 0; lz < 32; lz++) {
                        ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                        if (!rf.hasChunk(cp)) continue;
                        CompoundTag chunk;
                        try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                            if (in == null) continue;
                            chunk = NbtIo.read(in);
                        }
                        boolean changed = false;
                        ListTag sections = chunk.getListOrEmpty("sections");
                        for (int s = 0; s < sections.size(); s++) {
                            CompoundTag sec = sections.getCompoundOrEmpty(s);
                            CompoundTag bs = sec.getCompoundOrEmpty("block_states");
                            if (bs.isEmpty()) continue;
                            ListTag pal = bs.getListOrEmpty("palette");
                            for (int p = 0; p < pal.size(); p++) {
                                Tag entry = pal.get(p);
                                if (entry instanceof StringTag st) {
                                    if (st.value().equals(oldId)) {
                                        pal.set(p, StringTag.valueOf(newId));
                                        paletteChanged++;
                                        changed = true;
                                    }
                                } else if (entry instanceof CompoundTag ct) {
                                    if (oldId.equals(ct.getStringOr("id", ""))) {
                                        ct.putString("id", newId);
                                        paletteChanged++;
                                        changed = true;
                                    }
                                    if (oldId.equals(ct.getStringOr("Name", ""))) {
                                        ct.putString("Name", newId);
                                        paletteChanged++;
                                        changed = true;
                                    }
                                }
                            }
                        }
                        // Also remove orphaned old block entities (e.g. Forge lucky:lucky_block BE)
                        ListTag bes = chunk.getListOrEmpty("block_entities");
                        for (int b = bes.size() - 1; b >= 0; b--) {
                            CompoundTag be = bes.getCompoundOrEmpty(b);
                            if (oldId.equals(be.getStringOr("id", ""))) {
                                bes.remove(b);
                                beRemoved++;
                                changed = true;
                            }
                        }
                        if (changed) {
                            try (DataOutputStream out = rf.getChunkDataOutputStream(cp)) {
                                NbtIo.write(chunk, out);
                            }
                        }
                    }
                }
            }
        }
        System.out.println("remap-block(" + oldId + " -> " + newId + "): paletteEntries=" + paletteChanged + ", orphanedBlockEntitiesRemoved=" + beRemoved);
    }

    private static void prune263(Path srcDir, Path dstDir) throws IOException {
        Files.createDirectories(dstDir);
        List<Path> files = Files.list(srcDir)
                .filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches())
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();
        RegionStorageInfo info = new RegionStorageInfo("prune-263", Level.OVERWORLD, "chunk");
        int totalChunks = 0, keptChunks = 0, keptFiles = 0;
        for (Path mca : files) {
            Matcher m = MCA_NAME.matcher(mca.getFileName().toString());
            m.matches();
            int rx = Integer.parseInt(m.group(1));
            int rz = Integer.parseInt(m.group(2));
            List<ChunkPos> keepList = new ArrayList<>();
            Map<ChunkPos, CompoundTag> keptData = new HashMap<>();
            try (RegionFile rf = new RegionFile(info, mca, srcDir, false)) {
                for (int lx = 0; lx < 32; lx++) {
                    for (int lz = 0; lz < 32; lz++) {
                        ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                        if (!rf.hasChunk(cp)) continue;
                        totalChunks++;
                        CompoundTag chunk;
                        try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                            if (in == null) continue;
                            chunk = NbtIo.read(in);
                        }
                        if (hasNonAirBlockOrBe(chunk)) {
                            keepList.add(cp);
                            keptData.put(cp, chunk);
                        }
                    }
                }
            }
            if (!keepList.isEmpty()) {
                Path outMca = dstDir.resolve(mca.getFileName());
                Files.deleteIfExists(outMca);
                try (RegionFile outRf = new RegionFile(info, outMca, dstDir, false)) {
                    for (ChunkPos cp : keepList) {
                        try (DataOutputStream out = outRf.getChunkDataOutputStream(cp)) {
                            NbtIo.write(keptData.get(cp), out);
                        }
                    }
                }
                keptChunks += keepList.size();
                keptFiles++;
            }
        }
        System.out.println("prune-263: kept " + keptChunks + "/" + totalChunks + " chunks across " + keptFiles + "/" + files.size() + " mca files into " + dstDir);
    }

    private static boolean hasNonAirBlockOrBe(CompoundTag chunk) {
        if (!chunk.getListOrEmpty("block_entities").isEmpty()) {
            return true;
        }
        ListTag sections = chunk.getListOrEmpty("sections");
        for (int s = 0; s < sections.size(); s++) {
            CompoundTag sec = sections.getCompoundOrEmpty(s);
            CompoundTag bs = sec.getCompoundOrEmpty("block_states");
            if (bs.isEmpty()) continue;
            ListTag pal = bs.getListOrEmpty("palette");
            for (int p = 0; p < pal.size(); p++) {
                Tag entry = pal.get(p);
                String name = "";
                if (entry instanceof StringTag st) {
                    name = st.value();
                } else if (entry instanceof CompoundTag ct) {
                    name = ct.getStringOr("id", ct.getStringOr("Name", ""));
                }
                if (!name.isEmpty() && !name.equals("minecraft:air") && !name.equals("minecraft:cave_air") && !name.equals("minecraft:void_air")) {
                    return true;
                }
            }
        }
        return false;
    }
}

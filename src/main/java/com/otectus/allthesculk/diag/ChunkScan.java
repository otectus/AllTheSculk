package com.otectus.allthesculk.diag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Bounded scan of generated chunks (opt-in, operator command; never on normal ticks). Reports, per biome, the
 * block on every cave floor (first solid block under air), counts of ore and donor-material blocks, fluid sources,
 * the vertical span of floors, and every structure start whose origin chunk lies in the area with its bounding box.
 * Chunks are generated to FULL status if needed, so keep the radius small (capped at 12 chunks by the command).
 */
public final class ChunkScan {
    private ChunkScan() {}

    public record Report(String dimension, int centerChunkX, int centerChunkZ, int radius,
                         Map<String, Map<String, Integer>> floorsByBiome, Map<String, Integer> notableBlocks,
                         Map<String, Integer> columnsByBiome, List<Map<String, Object>> structureStarts,
                         Map<String, Integer> floorYHistogram, Map<String, Map<String, Integer>> headroomByBiome,
                         List<String> encounterMarkers) {}

    /** Boss activators and arena controllers, recorded with their positions. */
    private static boolean marker(ResourceLocation id) {
        String p = id.getPath();
        return p.equals("stone_of_sacrificial") || p.equals("corruptedstone") || p.equals("darkstone")
                || p.equals("sculk_golem_spawner") || p.equals("shadow_hunter_spawner") || p.equals("radioactive_warden_spawner");
    }

    private static String bucket(int h) {
        return h < 4 ? "a:<4" : h < 8 ? "b:4-7" : h < 14 ? "c:8-13" : h < 21 ? "d:14-20" : "e:21+";
    }

    private static boolean notable(ResourceLocation id) {
        String p = id.getPath();
        return p.contains("ore") || p.contains("granulite") || p.contains("marble") || p.contains("heated") || p.contains("lostsouls")
                || p.contains("rotted") || p.contains("swampblock") || p.contains("debris") || p.contains("_log") || p.equals("silent_tree")
                || p.contains("spawner") || p.contains("poisonwater") || p.equals("lava") || p.equals("water") || p.contains("gloomslate")
                || p.contains("sacred_obsidian") || p.contains("sculkerite") || p.equals("sculk_stone") || p.equals("calcite") || p.contains("amethyst");
    }

    public static Report scan(ServerLevel level, int cx, int cz, int radius) {
        Map<String, Map<String, Integer>> floors = new TreeMap<>();
        Map<String, Integer> notable = new TreeMap<>();
        Map<String, Integer> columns = new TreeMap<>();
        Map<String, Integer> floorY = new TreeMap<>();
        Map<String, Map<String, Integer>> headroom = new TreeMap<>();
        List<String> markers = new ArrayList<>();
        List<Map<String, Object>> starts = new ArrayList<>();
        var structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
                ChunkAccess chunk = level.getChunk(x, z, ChunkStatus.FULL, true);
                for (Map.Entry<net.minecraft.world.level.levelgen.structure.Structure, StructureStart> e : chunk.getAllStarts().entrySet()) {
                    StructureStart start = e.getValue();
                    if (!start.isValid()) continue;
                    BoundingBox b = start.getBoundingBox();
                    Map<String, Object> s = new LinkedHashMap<>();
                    s.put("structure", String.valueOf(structureRegistry.getKey(e.getKey())));
                    s.put("chunk", x + "," + z);
                    s.put("box", List.of(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()));
                    s.put("pieces", start.getPieces().size());
                    starts.add(s);
                }
                ChunkPos cp = chunk.getPos();
                for (BlockPos bePos : chunk.getBlockEntitiesPos()) {
                    var be = level.getBlockEntity(bePos);
                    if (be instanceof net.minecraft.world.Container container) {
                        for (int i = 0; i < container.getContainerSize(); i++) {
                            ResourceLocation item = ForgeRegistries.ITEMS.getKey(container.getItem(i).getItem());
                            if (item != null && (item.getPath().endsWith("key") || item.getPath().endsWith("note"))) {
                                markers.add("container " + bePos.toShortString() + " holds " + item);
                            }
                        }
                    }
                }
                for (int dx = 0; dx < 16; dx++) {
                    for (int dz = 0; dz < 16; dz++) {
                        int bx = cp.getMinBlockX() + dx, bz = cp.getMinBlockZ() + dz;
                        String biome = level.getBiome(pos.set(bx, 64, bz)).unwrapKey().map(k -> k.location().toString()).orElse("?");
                        columns.merge(biome, 1, Integer::sum);
                        BlockState above = null;
                        int ceiling = level.getMaxBuildHeight();
                        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
                            BlockState st = chunk.getBlockState(pos.set(bx, y, bz));
                            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(st.getBlock());
                            if (id != null && notable(id)) notable.merge(id.toString(), 1, Integer::sum);
                            if (id != null && marker(id)) markers.add(id + " at " + pos.toShortString() + " in " + biome);
                            if (!st.getFluidState().isEmpty()) {
                                ResourceLocation f = ForgeRegistries.FLUIDS.getKey(st.getFluidState().getType());
                                if (st.getFluidState().isSource() && f != null) notable.merge("fluid:" + f, 1, Integer::sum);
                            }
                            if (above != null && above.isAir() && !st.isAir() && st.getFluidState().isEmpty()) {
                                floors.computeIfAbsent(biome, k -> new TreeMap<>()).merge(String.valueOf(id), 1, Integer::sum);
                                floorY.merge(String.format("%03d", (y / 8) * 8), 1, Integer::sum);
                                headroom.computeIfAbsent(biome, k -> new TreeMap<>()).merge(bucket(ceiling - y - 1), 1, Integer::sum);
                            }
                            if (st.isAir() && above != null && !above.isAir()) ceiling = y + 1;
                            above = st;
                        }
                    }
                }
            }
        }
        return new Report(level.dimension().location().toString(), cx, cz, radius, floors, notable, columns, starts, floorY, headroom, markers);
    }
}

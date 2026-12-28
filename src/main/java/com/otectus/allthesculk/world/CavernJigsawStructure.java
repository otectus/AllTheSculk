package com.otectus.allthesculk.world;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * A jigsaw structure that behaves exactly like {@code minecraft:jigsaw} everywhere except on the Otherside
 * generator, where it places the assembled structure on an open cavern floor instead of using {@code start_height}
 * and heightmap projection (in a roofed dimension every heightmap reports the roof).
 *
 * <p>On the Otherside the jigsaw is assembled once at a provisional height with a random seeded exactly as
 * the real start would be, centred horizontally on the start chunk, and evaluated across 9 noise columns (the
 * chunk centre, 4 exterior perimeter points outside the bounding box, and 4 interior quadrants) read purely from
 * {@code getBaseColumn} so no neighbour chunks are generated. If fewer than {@code min_open_columns} columns (or
 * no perimeter column when {@code require_perimeter_open} is true) have open cavern headroom, the candidate chunk
 * is rejected rather than burying the structure in solid rock. Otherwise the pieces are translated to the best
 * cavern floor below {@code max_y}, and {@code beard_box} carves a clean chamber with open cave connections.</p>
 */
public final class CavernJigsawStructure extends Structure {
    public record CavernPlacement(int minFloorY, int maxFloorY, int clearance, int floorOffset, int minY, int maxY,
                                  int minOpenColumns, boolean requirePerimeterOpen) {
        public static final Codec<CavernPlacement> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("min_floor_y", 18).forGetter(CavernPlacement::minFloorY),
                Codec.INT.optionalFieldOf("max_floor_y", 80).forGetter(CavernPlacement::maxFloorY),
                Codec.intRange(0, 128).optionalFieldOf("clearance", 8).forGetter(CavernPlacement::clearance),
                Codec.intRange(-64, 64).optionalFieldOf("floor_offset", -1).forGetter(CavernPlacement::floorOffset),
                Codec.INT.optionalFieldOf("min_y", 6).forGetter(CavernPlacement::minY),
                Codec.INT.optionalFieldOf("max_y", 114).forGetter(CavernPlacement::maxY),
                Codec.intRange(0, 9).optionalFieldOf("min_open_columns", 3).forGetter(CavernPlacement::minOpenColumns),
                Codec.BOOL.optionalFieldOf("require_perimeter_open", true).forGetter(CavernPlacement::requirePerimeterOpen)
        ).apply(i, CavernPlacement::new));
    }

    public static final Codec<CavernJigsawStructure> CODEC = ExtraCodecs.validate(
            RecordCodecBuilder.<CavernJigsawStructure>mapCodec(i -> i.group(
                    settingsCodec(i),
                    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
                    ResourceLocation.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(s -> s.startJigsawName),
                    Codec.intRange(0, 7).fieldOf("size").forGetter(s -> s.maxDepth),
                    HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> s.startHeight),
                    Codec.BOOL.fieldOf("use_expansion_hack").forGetter(s -> s.useExpansionHack),
                    Heightmap.Types.CODEC.optionalFieldOf("project_start_to_heightmap").forGetter(s -> s.projectStartToHeightmap),
                    Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(s -> s.maxDistanceFromCenter),
                    CavernPlacement.CODEC.optionalFieldOf("otherside", new CavernPlacement(18, 80, 8, -1, 6, 114, 3, true))
                            .forGetter(s -> s.cavern)
            ).apply(i, CavernJigsawStructure::new)),
            CavernJigsawStructure::verifyRange).codec();

    private final Holder<StructureTemplatePool> startPool;
    private final Optional<ResourceLocation> startJigsawName;
    private final int maxDepth;
    private final HeightProvider startHeight;
    private final boolean useExpansionHack;
    private final Optional<Heightmap.Types> projectStartToHeightmap;
    private final int maxDistanceFromCenter;
    private final CavernPlacement cavern;

    public CavernJigsawStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool,
                                 Optional<ResourceLocation> startJigsawName, int maxDepth, HeightProvider startHeight,
                                 boolean useExpansionHack, Optional<Heightmap.Types> projectStartToHeightmap,
                                 int maxDistanceFromCenter, CavernPlacement cavern) {
        super(settings);
        this.startPool = startPool;
        this.startJigsawName = startJigsawName;
        this.maxDepth = maxDepth;
        this.startHeight = startHeight;
        this.useExpansionHack = useExpansionHack;
        this.projectStartToHeightmap = projectStartToHeightmap;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.cavern = cavern;
    }

    private static DataResult<CavernJigsawStructure> verifyRange(CavernJigsawStructure s) {
        int margin = switch (s.terrainAdaptation()) {
            case NONE -> 0;
            case BURY, BEARD_THIN, BEARD_BOX -> 12;
        };
        return s.maxDistanceFromCenter + margin > 128
                ? DataResult.error(() -> "Structure size including terrain adaptation must not exceed 128")
                : DataResult.success(s);
    }

    public Holder<StructureTemplatePool> startPool() {
        return startPool;
    }

    public CavernPlacement cavern() {
        return cavern;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        if (!OthersideGen.isOtherside(context.chunkGenerator())) {
            int y = startHeight.sample(context.random(), new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
            return JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth,
                    new BlockPos(chunk.getMinBlockX(), y, chunk.getMinBlockZ()), useExpansionHack,
                    projectStartToHeightmap, maxDistanceFromCenter);
        }
        Optional<GenerationStub> stub = JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth,
                new BlockPos(chunk.getMinBlockX(), 64, chunk.getMinBlockZ()), useExpansionHack, Optional.empty(),
                maxDistanceFromCenter);
        if (stub.isEmpty()) return Optional.empty();
        StructurePiecesBuilder builder = stub.get().getPiecesBuilder();
        if (builder.isEmpty()) return Optional.empty();
        BoundingBox rawBox = builder.getBoundingBox();
        int cx = chunk.getMiddleBlockX();
        int cz = chunk.getMiddleBlockZ();
        int dx = cx - rawBox.getCenter().getX();
        int dz = cz - rawBox.getCenter().getZ();
        int minX = rawBox.minX() + dx, maxX = rawBox.maxX() + dx;
        int minZ = rawBox.minZ() + dz, maxZ = rawBox.maxZ() + dz;

        int height = rawBox.getYSpan();
        int minBuild = context.heightAccessor().getMinBuildHeight();
        int maxBuild = context.heightAccessor().getMaxBuildHeight();
        int lowest = Math.max(cavern.minY(), minBuild + 5);
        int highest = Math.min(cavern.maxY(), maxBuild - 9);
        if (height > highest - lowest + 1) return Optional.empty();

        OptionalInt chosen = chooseBottom(context, minX, maxX, minZ, maxZ, cx, cz, height, lowest, highest);
        if (chosen.isEmpty()) return Optional.empty();
        int bottom = chosen.getAsInt();
        int dy = bottom - rawBox.minY();
        for (StructurePiece piece : builder.build().pieces()) {
            piece.move(dx, dy, dz);
        }
        return Optional.of(new GenerationStub(new BlockPos(cx, bottom, cz), Either.right(builder)));
    }

    private OptionalInt chooseBottom(GenerationContext context, int minX, int maxX, int minZ, int maxZ,
                                       int cx, int cz, int height, int lowest, int highest) {
        int[][] coords = {
                {cx, cz},
                {minX - 2, cz},
                {maxX + 2, cz},
                {cx, minZ - 2},
                {cx, maxZ + 2},
                {(minX + cx) / 2, (minZ + cz) / 2},
                {(maxX + cx) / 2, (minZ + cz) / 2},
                {(minX + cx) / 2, (maxZ + cz) / 2},
                {(maxX + cx) / 2, (maxZ + cz) / 2}
        };
        NoiseColumn[] columns = new NoiseColumn[coords.length];
        for (int i = 0; i < coords.length; i++) {
            columns[i] = context.chunkGenerator().getBaseColumn(coords[i][0], coords[i][1],
                    context.heightAccessor(), context.randomState());
        }
        return chooseBottom(cavern, columns, context.heightAccessor().getMinBuildHeight(),
                context.heightAccessor().getMaxBuildHeight(), height, lowest, highest);
    }

    private record Pocket(int start, int end) {}

    /**
     * Evaluates the 9 sampled noise columns (0 = centre, 1..4 = exterior cardinal perimeter, 5..8 = interior
     * quadrants) and returns the best valid structure bottom Y, or empty if the chunk lacks open cavern space.
     */
    public static OptionalInt chooseBottom(CavernPlacement cavern, NoiseColumn[] columns, int minBuildHeight,
                                           int maxBuildHeight, int height, int lowest, int highest) {
        if (height > highest - lowest + 1 || columns.length != 9) return OptionalInt.empty();
        int scanMin = Math.max(cavern.minFloorY(), minBuildHeight + 1);
        int scanMax = Math.min(cavern.maxFloorY(), Math.min(highest, maxBuildHeight - 2));
        List<List<Pocket>> colPockets = new ArrayList<>(columns.length);
        Set<Integer> candidates = new LinkedHashSet<>();

        for (NoiseColumn col : columns) {
            List<Pocket> pockets = new ArrayList<>();
            for (int y = scanMin; y <= scanMax; y++) {
                BlockState below = col.getBlock(y - 1);
                if (!isOpen(col.getBlock(y)) || isOpen(below) || !below.getFluidState().isEmpty()) continue;
                int end = y + 1;
                while (end < maxBuildHeight && isOpen(col.getBlock(end))) end++;
                if (end - y >= 4) {
                    pockets.add(new Pocket(y, end));
                    candidates.add(Mth.clamp(y + cavern.floorOffset(), lowest, highest - height + 1));
                }
                y = end;
            }
            colPockets.add(pockets);
        }

        if (candidates.isEmpty()) {
            if (cavern.minOpenColumns() > 0) return OptionalInt.empty();
            return OptionalInt.of(Mth.clamp((cavern.minFloorY() + cavern.maxFloorY()) / 2 + cavern.floorOffset(),
                    lowest, highest - height + 1));
        }

        int bandSpan = Math.max(8, Math.min(height, 24));
        int minColAir = Math.min(cavern.clearance(), Math.max(4, Math.min(height, 8)));

        boolean found = false;
        int bestBottom = 0;
        int bestScore = Integer.MIN_VALUE;
        int bestPenalty = Integer.MAX_VALUE;

        for (int bottom : candidates) {
            int bandLo = bottom + 1;
            int bandHi = Math.min(bottom + height - 1, bottom + bandSpan);
            int targetFloor = bottom - cavern.floorOffset();

            int openTotal = 0;
            int openPerimeter = 0;
            int fullHeadroomCols = 0;
            int airOverlapSum = 0;
            int floorPenalty = 0;

            for (int i = 0; i < columns.length; i++) {
                Pocket match = null;
                int matchSpan = -1;
                int matchDiff = Integer.MAX_VALUE;
                for (Pocket p : colPockets.get(i)) {
                    int overlap = Math.max(0, Math.min(p.end(), bottom + height) - Math.max(p.start(), bottom));
                    airOverlapSum += overlap;
                    if (p.end() <= bandLo || p.start() > bandHi) continue;
                    boolean validFloor = height <= 35
                            ? Math.abs(p.start() - targetFloor) <= 6
                            : p.start() <= bottom + Math.min(height - 4, 32) && p.end() >= bottom + 4;
                    if (!validFloor) continue;
                    int span = p.end() - p.start();
                    int diff = Math.abs(p.start() - targetFloor);
                    if (span > matchSpan || (span == matchSpan && diff < matchDiff)) {
                        match = p;
                        matchSpan = span;
                        matchDiff = diff;
                    }
                }
                if (match != null && matchSpan >= minColAir) {
                    openTotal++;
                    if (i >= 1 && i <= 4) openPerimeter++;
                    if (matchSpan >= cavern.clearance()) fullHeadroomCols++;
                    floorPenalty += matchDiff;
                }
            }

            if (openTotal < cavern.minOpenColumns()) continue;
            if (cavern.requirePerimeterOpen() && openPerimeter < 1) continue;

            int score = openPerimeter * 40 + openTotal * 25 + fullHeadroomCols * 15 + airOverlapSum - floorPenalty * 3;
            if (!found || score > bestScore
                    || (score == bestScore && floorPenalty < bestPenalty)
                    || (score == bestScore && floorPenalty == bestPenalty && bottom < bestBottom)) {
                found = true;
                bestScore = score;
                bestPenalty = floorPenalty;
                bestBottom = bottom;
            }
        }

        return found ? OptionalInt.of(bestBottom) : OptionalInt.empty();
    }

    private static boolean isOpen(BlockState state) {
        return state.isAir();
    }

    @Override
    public StructureType<?> type() {
        return ATSRegistries.CAVERN_JIGSAW.get();
    }
}

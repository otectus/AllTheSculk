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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.Optional;

/**
 * A jigsaw structure that behaves exactly like {@code minecraft:jigsaw} everywhere except on the Otherside
 * generator, where it places the assembled structure on a cavern floor instead of using {@code start_height} and
 * heightmap projection (in a roofed dimension every heightmap reports the roof).
 *
 * <p>On the Otherside the whole jigsaw is assembled once at a provisional height with a random seeded exactly as
 * the real start would be, its bounding box measured, and the pieces translated vertically so that the box bottom
 * sits {@code floor_offset} blocks from the chosen floor while the top stays below {@code max_y}. Translation is
 * exact because no heightmap projection is involved. The floor is read from the chunk generator's base noise column
 * at the chunk centre: deterministic, bounded to one column, and no neighbour chunks are generated. Where the
 * footprint is not open cave, {@code beard_box} terrain adaptation carves the box into a bounded chamber and gives it
 * a foundation, so the arena always has floor, walls and headroom; the roof itself is never raised.</p>
 */
public final class CavernJigsawStructure extends Structure {
    public record CavernPlacement(int minFloorY, int maxFloorY, int clearance, int floorOffset, int minY, int maxY) {
        public static final Codec<CavernPlacement> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("min_floor_y", 18).forGetter(CavernPlacement::minFloorY),
                Codec.INT.optionalFieldOf("max_floor_y", 80).forGetter(CavernPlacement::maxFloorY),
                Codec.intRange(0, 128).optionalFieldOf("clearance", 8).forGetter(CavernPlacement::clearance),
                Codec.intRange(-64, 64).optionalFieldOf("floor_offset", -1).forGetter(CavernPlacement::floorOffset),
                Codec.INT.optionalFieldOf("min_y", 6).forGetter(CavernPlacement::minY),
                Codec.INT.optionalFieldOf("max_y", 116).forGetter(CavernPlacement::maxY)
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
                    CavernPlacement.CODEC.optionalFieldOf("otherside", new CavernPlacement(18, 80, 8, -1, 6, 116))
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
        BoundingBox box = builder.getBoundingBox();
        int height = box.getYSpan();
        int lowest = Math.max(cavern.minY(), context.heightAccessor().getMinBuildHeight() + 1);
        int highest = Math.min(cavern.maxY(), context.heightAccessor().getMaxBuildHeight() - 1);
        if (height > highest - lowest + 1) return Optional.empty();
        int floor = chooseFloor(context, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
        int bottom = floor + cavern.floorOffset();
        bottom = Math.min(bottom, highest - height + 1);
        bottom = Math.max(bottom, lowest);
        int dy = bottom - box.minY();
        builder.offsetPiecesVertically(dy);
        return Optional.of(new GenerationStub(stub.get().position().offset(0, dy, 0), Either.right(builder)));
    }

    /**
     * Lowest floor (first air block above a solid one) in {@code [min_floor_y, max_floor_y]} with at least
     * {@code clearance} air blocks above it; otherwise the floor with the most headroom; otherwise the middle of the
     * range (a sealed column, which beard_box terrain adaptation turns into a chamber).
     */
    private int chooseFloor(GenerationContext context, int x, int z) {
        NoiseColumn column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
        int min = Math.max(cavern.minFloorY(), context.heightAccessor().getMinBuildHeight() + 1);
        int max = Math.min(cavern.maxFloorY(), context.heightAccessor().getMaxBuildHeight() - 2);
        int best = -1;
        int bestClearance = -1;
        for (int y = min; y <= max; y++) {
            if (!isOpen(column.getBlock(y)) || isOpen(column.getBlock(y - 1))) continue;
            int clearance = 0;
            while (y + clearance < context.heightAccessor().getMaxBuildHeight() && isOpen(column.getBlock(y + clearance))) clearance++;
            if (clearance >= cavern.clearance()) return y;
            if (clearance > bestClearance) {
                bestClearance = clearance;
                best = y;
            }
        }
        return best >= 0 ? best : (min + max) / 2;
    }

    private static boolean isOpen(BlockState state) {
        return state.isAir() || !state.getFluidState().isEmpty();
    }

    @Override
    public StructureType<?> type() {
        return ATSRegistries.CAVERN_JIGSAW.get();
    }
}

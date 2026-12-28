package com.otectus.allthesculk.portal;

import com.kyanite.deeperdarker.DeeperDarkerConfig;
import com.kyanite.deeperdarker.content.DDBlocks;
import com.kyanite.deeperdarker.content.blocks.OthersidePortalBlock;
import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Otherside portal geometry, validation and safe exit placement.
 *
 * <p>Frame validation and creation from a player's key use Deeper and Darker's own
 * {@link OthersidePortalBlock#spawnPortal} (same orientations, sizes and obstruction rules). Exit portals that must
 * be generated on the far side use {@link #createSafeExit}, a port of {@code OthersideTeleporter#makePortal} that
 * additionally refuses spots next to lava or acid and never clears protected blocks (arena spawners, altars,
 * containers; tag {@code allthesculk:portal_protected}) or any block entity.</p>
 */
public final class OthersidePortals {
    private OthersidePortals() {}

    public static final TagKey<net.minecraft.world.level.block.Block> PROTECTED =
            TagKey.create(Registries.BLOCK, AllTheSculk.id("portal_protected"));
    public static final TagKey<net.minecraft.world.level.material.Fluid> HAZARD_FLUIDS =
            TagKey.create(Registries.FLUID, AllTheSculk.id("portal_hazard"));

    public static OthersidePortalBlock block() {
        return DDBlocks.OTHERSIDE_PORTAL.get();
    }

    public static boolean isPortal(BlockState state) {
        return state.is(block());
    }

    /** Minimum-corner rectangle of the portal containing {@code pos}, or empty if {@code pos} is not a portal block. */
    public static Optional<BlockUtil.FoundRectangle> rectangle(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isPortal(state)) return Optional.empty();
        Direction.Axis axis = state.getValue(BlockStateProperties.HORIZONTAL_AXIS);
        return Optional.of(BlockUtil.getLargestRectangleAround(pos, axis, 21, Direction.Axis.Y, 21,
                p -> level.getBlockState(p) == state));
    }

    public static Optional<PortalKey> keyOf(ServerLevel level, BlockPos anyPortalBlock) {
        return rectangle(level, anyPortalBlock).map(r -> new PortalKey(level.dimension(), r.minCorner.immutable()));
    }

    /** Loads the chunk of a recorded portal and returns its rectangle if an Otherside portal is still there. */
    public static Optional<BlockUtil.FoundRectangle> validate(ServerLevel level, PortalKey key) {
        if (!level.dimension().equals(key.dimension()) || !level.getWorldBorder().isWithinBounds(key.pos())) {
            return Optional.empty();
        }
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(key.pos()), 3, key.pos());
        return rectangle(level, key.pos());
    }

    /**
     * Arrival safety for an existing portal: the frame floor under the portal must be solid and neither the portal
     * cells nor the cells in front of and behind them may hold lava or another hazard fluid.
     */
    public static boolean isSafeArrival(ServerLevel level, BlockUtil.FoundRectangle rect) {
        BlockState corner = level.getBlockState(rect.minCorner);
        if (!isPortal(corner)) return false;
        Direction.Axis axis = corner.getValue(BlockStateProperties.HORIZONTAL_AXIS);
        Direction along = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        Direction across = along.getClockWise();
        for (int i = 0; i < rect.axis1Size; i++) {
            BlockPos base = rect.minCorner.relative(along, i);
            for (int h = 0; h < Math.min(2, rect.axis2Size); h++) {
                for (int side = -1; side <= 1; side++) {
                    BlockPos p = base.above(h).relative(across, side);
                    if (isHazard(level, p)) return false;
                }
            }
        }
        return true;
    }

    private static boolean isHazard(ServerLevel level, BlockPos pos) {
        var fluid = level.getFluidState(pos);
        return !fluid.isEmpty() && (fluid.is(FluidTags.LAVA) || fluid.is(HAZARD_FLUIDS));
    }

    private static boolean isProtected(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(PROTECTED) || state.hasBlockEntity();
    }

    /**
     * Finds or builds a safe exit portal near {@code target}. Mirrors Deeper and Darker's search (16-block spiral,
     * empty 4x5 regions, nearest wins) and its forced platform fallback, with the hazard/protection checks added.
     */
    public static Optional<BlockUtil.FoundRectangle> createSafeExit(ServerLevel level, BlockPos target, Direction.Axis axis) {
        int width = Math.max(2, DeeperDarkerConfig.othersidePortalWidth);
        int height = Math.max(3, DeeperDarkerConfig.othersidePortalHeight);
        Direction dir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        WorldBorder border = level.getWorldBorder();
        int top = level.getMaxBuildHeight() - 1;
        int bottom = level.getMinBuildHeight();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();
        for (BlockPos.MutableBlockPos column : BlockPos.spiralAround(target, 16, Direction.EAST, Direction.SOUTH)) {
            if (!border.isWithinBounds(column) || !border.isWithinBounds(column.relative(dir, width))) continue;
            int start = Math.min(top - height - 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()));
            for (int y = start; y > bottom + 1; y--) {
                scratch.set(column.getX(), y, column.getZ());
                if (!level.getBlockState(scratch).isAir() || level.getBlockState(scratch.below()).isAir()) continue;
                BlockPos floor = scratch.immutable();
                if (!regionClear(level, floor, dir, width, height)) continue;
                double d = floor.distSqr(target);
                if (d < bestDist) {
                    bestDist = d;
                    best = floor;
                }
            }
        }
        if (best == null) {
            best = forcedPlatform(level, target, dir, width, height).orElse(null);
            if (best == null) return Optional.empty();
        }
        build(level, best, dir, axis, width, height);
        BlockUtil.FoundRectangle rect = new BlockUtil.FoundRectangle(best, width, height);
        if (!isSafeArrival(level, rect)) {
            AllTheSculk.LOGGER.warn("[allthesculk] exit portal at {} failed its own safety check", best);
        }
        return Optional.of(rect);
    }

    /** The portal interior plus one cell either side must be air with solid, non-hazard ground and no protected blocks nearby. */
    private static boolean regionClear(ServerLevel level, BlockPos floor, Direction dir, int width, int height) {
        Direction across = dir.getClockWise();
        for (int i = -1; i <= width; i++) {
            for (int side = -1; side <= 1; side++) {
                BlockPos ground = floor.relative(dir, i).relative(across, side).below();
                BlockState g = level.getBlockState(ground);
                if (g.isAir() || !g.isFaceSturdy(level, ground, Direction.UP) || isProtected(level, ground)) return false;
                for (int h = 0; h <= height; h++) {
                    BlockPos p = ground.above(h + 1);
                    if (!level.getBlockState(p).isAir() || isHazard(level, p)) return false;
                }
            }
        }
        // Protected blocks or hazards within two blocks of the frame disqualify the spot.
        for (BlockPos p : BlockPos.betweenClosed(floor.relative(dir, -3).relative(across, -2).below(2),
                floor.relative(dir, width + 2).relative(across, 2).above(height + 2))) {
            if (isHazard(level, p) || level.getBlockState(p).is(PROTECTED)) return false;
        }
        return true;
    }

    /** Deeper and Darker's fallback platform, refused if it would remove any protected block or block entity. */
    private static Optional<BlockPos> forcedPlatform(ServerLevel level, BlockPos target, Direction dir, int width, int height) {
        int minY = level.getMinBuildHeight() + 16;
        int maxY = level.getMaxBuildHeight() - 20;
        if (minY > maxY) return Optional.empty();
        Direction across = dir.getClockWise();
        Set<Integer> ys = new LinkedHashSet<>();
        ys.add(Mth.clamp(target.getY(), minY, maxY));
        for (int preferred : new int[]{32, 48, 64, 80, 96}) {
            if (preferred >= minY && preferred <= maxY) ys.add(preferred);
        }
        for (int y = minY; y <= maxY; y += 4) ys.add(y);

        for (int y : ys) {
            BlockPos base = new BlockPos(target.getX(), y, target.getZ());
            if (canCarvePlatform(level, base, dir, across, width, height)) {
                carvePlatform(level, base, dir, across, width, height);
                return Optional.of(base);
            }
        }
        for (BlockPos.MutableBlockPos col : BlockPos.spiralAround(target, 12, Direction.EAST, Direction.SOUTH)) {
            if (col.getX() == target.getX() && col.getZ() == target.getZ()) continue;
            for (int y : ys) {
                BlockPos base = new BlockPos(col.getX(), y, col.getZ());
                if (canCarvePlatform(level, base, dir, across, width, height)) {
                    carvePlatform(level, base, dir, across, width, height);
                    return Optional.of(base);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean canCarvePlatform(ServerLevel level, BlockPos base, Direction dir, Direction across, int width, int height) {
        if (!level.getWorldBorder().isWithinBounds(base)) return false;
        for (int i = -2; i <= 2; i++) {
            for (int j = -1; j <= width; j++) {
                for (int k = -1; k <= height + 1; k++) {
                    BlockPos p = base.relative(dir, j).relative(across, i).above(k);
                    if (isProtected(level, p) || isHazard(level, p)) return false;
                }
            }
        }
        return true;
    }

    private static void carvePlatform(ServerLevel level, BlockPos base, Direction dir, Direction across, int width, int height) {
        for (int i = -2; i <= 2; i++) {
            for (int j = 0; j < width; j++) {
                for (int k = -1; k < height; k++) {
                    if (k < 0 && (i == -2 || i == 2)) continue;
                    BlockPos p = base.relative(dir, j).relative(across, i).above(k);
                    level.setBlockAndUpdate(p, k < 0 ? Blocks.REINFORCED_DEEPSLATE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void build(ServerLevel level, BlockPos origin, Direction dir, Direction.Axis axis, int width, int height) {
        BlockState frame = Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
        for (int i = -1; i <= width; i++) {
            for (int j = -1; j <= height; j++) {
                if (i == -1 || i == width || j == -1 || j == height) {
                    level.setBlock(origin.relative(dir, i).above(j), frame, 3);
                }
            }
        }
        BlockState portal = block().defaultBlockState().setValue(OthersidePortalBlock.AXIS, axis);
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                level.setBlock(origin.relative(dir, i).above(j), portal, 18);
            }
        }
    }
}

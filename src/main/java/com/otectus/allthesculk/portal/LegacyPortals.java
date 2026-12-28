package com.otectus.allthesculk.portal;

import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Old lit portals into the donor dimensions (Call's {@code depth_portal}, Arda's {@code sculk_world_portal}).
 * Both mods frame them with reinforced deepslate, the same frame the Otherside uses, so an old portal outside its
 * own dimension can be relit in place as an Otherside portal. Portals inside a donor dimension are left alone:
 * they remain the way home for anyone saved there.
 */
public final class LegacyPortals {
    private LegacyPortals() {}

    private static final int MAX_BLOCKS = 21 * 21;

    /**
     * Called from the two upstream portal blocks' {@code entityInside} (mixins). Returns true to suppress the
     * upstream travel. When the donor dimensions are removed every contact is suppressed: in the Overworld or the
     * Otherside the frame is relit as an Otherside portal, anywhere else the dead portal is cleared.
     */
    public static boolean onContact(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        if (!DonorDimensions.removing()) return false;
        if (level instanceof ServerLevel server && isDonorPortal(server.getBlockState(pos))) {
            boolean home = DonorDimensions.isHome(server);
            boolean relit = home && com.otectus.allthesculk.ATSConfig.CONVERT_LEGACY_PORTALS.get() && relight(server, pos);
            if (!relit) clear(server, pos);
            if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
                com.otectus.allthesculk.Feedback.warn(player, relit ? "message.allthesculk.legacy_portal_relit" : "message.allthesculk.legacy_portal_cleared");
            }
        }
        return true;
    }

    /** Removes a connected donor portal without relighting it. */
    public static void clear(ServerLevel level, BlockPos start) {
        BlockState kind = level.getBlockState(start);
        if (!isDonorPortal(kind)) return;
        for (BlockPos p : connected(level, start, kind)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
    }

    public static boolean isDonorPortal(BlockState state) {
        return Upstream.is(state, Upstream.DEPTH_PORTAL) || Upstream.is(state, Upstream.SCULK_WORLD_PORTAL);
    }

    public static boolean isBeyondPortal(BlockState state) {
        return Upstream.is(state, BeyondDeepestDarkCompat.PORTAL_BLOCK);
    }

    public static boolean relightBeyondPortal(ServerLevel level, BlockPos start) {
        BlockState kind = level.getBlockState(start);
        if (!isBeyondPortal(kind)) return false;
        List<BlockPos> blocks = connected(level, start, kind);
        for (BlockPos p : blocks) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        BlockPos lowest = blocks.stream().min(Comparator.<BlockPos>comparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ)).orElse(start);
        boolean lit = OthersidePortals.block().spawnPortal(level, lowest);
        for (BlockPos p : blocks) level.sendBlockUpdated(p, kind, level.getBlockState(p), 3);
        return lit;
    }

    /**
     * Removes the connected donor portal containing {@code start} and lights the frame as an Otherside portal.
     * @return true if an Otherside portal now fills the frame.
     */
    public static boolean relight(ServerLevel level, BlockPos start) {
        BlockState kind = level.getBlockState(start);
        if (!isDonorPortal(kind)) return false;
        List<BlockPos> blocks = connected(level, start, kind);
        // Remove without neighbour updates so the remaining blocks do not cascade-break mid-way.
        for (BlockPos p : blocks) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        BlockPos lowest = blocks.stream().min(Comparator.<BlockPos>comparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ)).orElse(start);
        boolean lit = OthersidePortals.block().spawnPortal(level, lowest);
        for (BlockPos p : blocks) level.sendBlockUpdated(p, kind, level.getBlockState(p), 3);
        return lit;
    }

    private static List<BlockPos> connected(ServerLevel level, BlockPos start, BlockState kind) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> out = new ArrayList<>();
        queue.add(start.immutable());
        seen.add(start.immutable());
        while (!queue.isEmpty() && out.size() < MAX_BLOCKS) {
            BlockPos p = queue.poll();
            out.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.getBlockState(n).is(kind.getBlock())) queue.add(n);
            }
        }
        return out;
    }
}

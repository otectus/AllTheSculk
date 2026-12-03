package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Arda's three arena spawners delete themselves when a fight starts. When an Arda boss first appears inside its own
 * arena, its spawn position is remembered on the entity ({@code allthesculk:arena}). When that boss is gone (killed,
 * or discarded, e.g. on Peaceful), a dormant core of the matching kind is placed at that position on the next tick.
 * Bosses summoned elsewhere (spawn eggs, commands) never create cores.
 */
public final class ArenaRegrowth {
    private ArenaRegrowth() {}

    private static final String ANCHOR = "allthesculk:arena";
    private static final String CHECKED = "allthesculk:arena_checked";
    private record Pending(ServerLevel level, BlockPos pos, CoreKind kind) {}
    private static final List<Pending> QUEUE = new ArrayList<>();

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity e = event.getEntity();
        Boss.of(e).filter(b -> b.core != null).ifPresent(boss -> {
            CompoundTag data = e.getPersistentData();
            if (data.getBoolean(CHECKED)) return;
            data.putBoolean(CHECKED, true);
            BlockPos at = e.blockPosition();
            if (level.structureManager().getStructureWithPieceAt(at, boss.structure).isValid()) {
                data.putLong(ANCHOR, at.asLong());
            }
        });
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity e = event.getEntity();
        Entity.RemovalReason reason = e.getRemovalReason();
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) return;
        if (!e.getPersistentData().contains(ANCHOR)) return;
        Boss.of(e).filter(b -> b.core != null).ifPresent(boss ->
                QUEUE.add(new Pending(level, BlockPos.of(e.getPersistentData().getLong(ANCHOR)), boss.core)));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        List<Pending> batch = new ArrayList<>(QUEUE);
        QUEUE.clear();
        for (Pending p : batch) placeCore(p.level(), p.pos(), p.kind());
    }

    /** Pending cores hold the closing server's levels, and the golem index its positions; neither may leak into the next world. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUE.clear();
        DormantCoreBlockEntity.GOLEM_CORES.clear();
    }

    /** Places a core at the anchor, or up to three blocks above it if the anchor is occupied. */
    public static boolean placeCore(ServerLevel level, BlockPos anchor, CoreKind kind) {
        BlockState core = (switch (kind) {
            case GOLEM -> ATSRegistries.GOLEM_CORE.get();
            case SHADOW -> ATSRegistries.SHADOW_CORE.get();
            case RADIOACTIVE -> ATSRegistries.RADIOACTIVE_CORE.get();
        }).defaultBlockState();
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos p = anchor.above(dy);
            BlockState there = level.getBlockState(p);
            if (there.getBlock() instanceof DormantCoreBlock || com.otectus.allthesculk.Upstream.is(there, kind.spawner)) return false;
            if (there.isAir() || there.canBeReplaced()) {
                level.setBlock(p, core, 3);
                for (ServerPlayer pl : level.getEntitiesOfClass(ServerPlayer.class, new AABB(p).inflate(64))) {
                    pl.sendSystemMessage(Component.translatable("message.allthesculk.core.placed." + kind.name().toLowerCase(java.util.Locale.ROOT))
                            .withStyle(ChatFormatting.DARK_AQUA));
                }
                AllTheSculk.LOGGER.info("[allthesculk] {} placed at {} in {}", kind.blockName, p.toShortString(), level.dimension().location());
                return true;
            }
        }
        AllTheSculk.LOGGER.warn("[allthesculk] no room for {} near {}", kind.blockName, anchor.toShortString());
        return false;
    }

    /** Mob deaths near an awake golem core feed it, the way a sculk catalyst drinks experience. */
    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        Entity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof Player || event.getDroppedExperience() <= 0) return;
        double r = ATSConfig.GOLEM_ABSORB_RADIUS.get();
        for (BlockPos pos : List.copyOf(DormantCoreBlockEntity.golemCores(level))) {
            if (pos.distToCenterSqr(dead.position()) > r * r || !level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof DormantCoreBlockEntity core) {
                int taken = core.absorb(event.getDroppedExperience());
                if (taken > 0) {
                    event.setDroppedExperience(event.getDroppedExperience() - taken);
                    return;
                }
            }
        }
    }
}

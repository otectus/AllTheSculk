package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.Feedback;
import com.otectus.allthesculk.Upstream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Stalker renewal. Deeper and Darker spawns a Stalker only from naturally placed vases (about 5% of them), so each
 * temple runs dry. An Echoing Lure used on any ancient vase inside an Ancient Temple awakens it; after
 * {@code lureRipenSeconds} breaking it always releases a Stalker. One awakened vase per 32 blocks, none while a Stalker
 * is near, and the vase cannot be broken while it is still ripening (the lure is not wasted).
 */
public final class StalkerLure {
    private StalkerLure() {}

    private static final String NAME = "allthesculk_awakened_vases";

    public static final class Vases extends SavedData {
        final Map<BlockPos, Long> ripeAt = new HashMap<>();

        static Vases get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Vases::load, Vases::new, NAME);
        }

        static Vases load(CompoundTag tag) {
            Vases v = new Vases();
            for (Tag t : tag.getList("vases", Tag.TAG_COMPOUND)) {
                CompoundTag e = (CompoundTag) t;
                v.ripeAt.put(BlockPos.of(e.getLong("pos")), e.getLong("ripe"));
            }
            return v;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            ripeAt.forEach((p, t) -> {
                CompoundTag e = new CompoundTag();
                e.putLong("pos", p.asLong());
                e.putLong("ripe", t);
                list.add(e);
            });
            tag.put("vases", list);
            return tag;
        }
    }

    /** Marks a vase as awakened, ripe at {@code ripeAt} (game time). Used by the lure and by tests. */
    public static void awaken(ServerLevel level, BlockPos pos, long ripeAt) {
        Vases v = Vases.get(level);
        v.ripeAt.put(pos.immutable(), ripeAt);
        v.setDirty();
    }

    public static boolean awakened(ServerLevel level, BlockPos pos) {
        return Vases.get(level).ripeAt.containsKey(pos);
    }

    private static boolean isVase(ServerLevel level, BlockPos pos) {
        return Upstream.is(level.getBlockState(pos), Boss.STALKER.activator);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof RenewalItem item) || item.kind() != RenewalItem.Kind.LURE) return;
        if (!(event.getLevel() instanceof ServerLevel level)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        BlockPos pos = event.getPos();
        if (!isVase(level, pos)) {
            Feedback.actionBar(player, "message.allthesculk.lure.not_vase");
            return;
        }
        if (!level.structureManager().getStructureWithPieceAt(pos, Boss.STALKER.structure).isValid()) {
            Feedback.actionBar(player, "message.allthesculk.lure.not_temple");
            return;
        }
        Vases vases = Vases.get(level);
        if (vases.ripeAt.containsKey(pos)) {
            Feedback.actionBar(player, "message.allthesculk.lure.already");
            return;
        }
        if (vases.ripeAt.keySet().stream().anyMatch(p -> p.closerThan(pos, 32))) {
            Feedback.actionBar(player, "message.allthesculk.lure.nearby");
            return;
        }
        if (AltarGuard.awake(level, pos, Boss.STALKER)) {
            Feedback.actionBar(player, "message.allthesculk.boss_awake", net.minecraft.network.chat.Component.translatable("boss.allthesculk.stalker"));
            return;
        }
        vases.ripeAt.put(pos.immutable(), level.getGameTime() + ATSConfig.LURE_RIPEN_SECONDS.get() * 20L);
        vases.setDirty();
        if (!player.getAbilities().instabuild) held.shrink(1);
        level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6F, 1.6F);
        int ripenSeconds = ATSConfig.LURE_RIPEN_SECONDS.get();
        int displayMinutes = ripenSeconds <= 0 ? 0 : Math.max(1, (ripenSeconds + 30) / 60);
        Feedback.actionBar(player, "message.allthesculk.lure.placed", displayMinutes);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        Vases vases = Vases.get(level);
        Long ripe = vases.ripeAt.get(pos);
        if (ripe == null) return;
        event.setCanceled(true);
        long left = ripe - level.getGameTime();
        if (left > 0) {
            if (event.getPlayer() instanceof ServerPlayer p) Feedback.actionBar(p, "message.allthesculk.lure.ripening", left / 1200, (left / 20) % 60);
            return;
        }
        vases.ripeAt.remove(pos);
        vases.setDirty();
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        EntityType<?> stalker = ForgeRegistries.ENTITY_TYPES.getValue(Boss.STALKER.entities.get(0));
        if (stalker != null) stalker.spawn(level, pos, MobSpawnType.TRIGGERED);
        if (event.getPlayer() instanceof ServerPlayer p) Renewal.award(p, Boss.STALKER);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 40 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Vases vases = level.getDataStorage().get(Vases::load, NAME);
            if (vases == null || vases.ripeAt.isEmpty()) continue;
            boolean changed = vases.ripeAt.entrySet().removeIf(e -> level.isLoaded(e.getKey()) && !isVase(level, e.getKey()));
            if (changed) vases.setDirty();
            vases.ripeAt.forEach((p, t) -> {
                if (!level.isLoaded(p)) return;
                boolean ready = t <= level.getGameTime();
                level.sendParticles(ready ? ParticleTypes.SCULK_SOUL : ParticleTypes.SCULK_CHARGE_POP,
                        p.getX() + 0.5, p.getY() + 0.9, p.getZ() + 0.5, ready ? 6 : 2, 0.25, 0.2, 0.25, 0.01);
            });
        }
    }
}

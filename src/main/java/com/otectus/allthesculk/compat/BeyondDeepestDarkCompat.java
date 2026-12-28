package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Feedback;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.portal.LegacyPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Runtime integration for optional #15 Beyond Deepest Dark ({@code beyond_deepest_dark}) when the opt-in merged
 * profile is active. When disabled (the default), every handler here returns immediately without touching upstream
 * dimensions, portals, items, or bosses.
 */
public final class BeyondDeepestDarkCompat {
    private BeyondDeepestDarkCompat() {}

    public static final String MOD_ID = "beyond_deepest_dark";
    public static final ResourceKey<Level> DARKBEYOND_DIM = ResourceKey.create(Registries.DIMENSION, rl("darkbeyond"));
    public static final ResourceLocation ANCIENT_PRISM = rl("darkbeyond");
    public static final ResourceLocation PORTAL_BLOCK = rl("darkbeyond_portal");
    public static final ResourceLocation SACRIFICIAL_TABLE = rl("sacrificialtable");
    public static final ResourceLocation PURGED_SACRIFICE = rl("purgedsacrifice");
    public static final ResourceLocation ANCIENT_FALLEN = rl("ancientfallen");
    public static final TagKey<Structure> ANCIENT_TOMB_TAG =
            TagKey.create(Registries.STRUCTURE, AllTheSculk.id("beyond_ancient_tomb"));

    private static final class PendingRitual {
        final ServerLevel level;
        final BlockPos altarPos;
        int ticks;

        PendingRitual(ServerLevel level, BlockPos altarPos) {
            this.level = level;
            this.altarPos = altarPos;
        }
    }

    private static final List<PendingRitual> PENDING_RITUALS = new ArrayList<>();

    public static ResourceLocation rl(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public static boolean isMergedActive(@Nullable Level level) {
        return level instanceof ServerLevel sl && WorldProfileData.isMergedBddActive(sl.getServer());
    }

    public static boolean isInLegacyMergedDimension(Player player) {
        return player.level().dimension().equals(DARKBEYOND_DIM) && isMergedActive(player.level());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        Level level = event.getLevel();
        if (Upstream.is(stack, ANCIENT_PRISM)) {
            if (level.isClientSide) {
                if (Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
                return;
            }
            if (level instanceof ServerLevel sl && isMergedActive(sl)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
                if (event.getEntity() instanceof ServerPlayer player) {
                    usePrismLocator(player, sl, stack);
                }
            }
            return;
        }

        if (Upstream.is(level.getBlockState(event.getPos()), SACRIFICIAL_TABLE)
                && Upstream.is(stack, PURGED_SACRIFICE)) {
            if (level.isClientSide) {
                if (Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
                return;
            }
            if (level instanceof ServerLevel sl && isMergedActive(sl)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
                ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
                tryStartSummon(sl, event.getPos(), player, stack);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!Upstream.is(stack, ANCIENT_PRISM)) return;
        Level level = event.getLevel();
        if (level.isClientSide) {
            if (Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if (level instanceof ServerLevel sl && isMergedActive(sl)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
            if (event.getEntity() instanceof ServerPlayer player) {
                usePrismLocator(player, sl, stack);
            }
        }
    }

    /**
     * Reversible post-entry role for the Ancient Prism in merged mode: acts as a non-consumed tomb locator inside
     * the Otherside rather than igniting the legacy dimension portal.
     */
    public static void usePrismLocator(ServerPlayer player, ServerLevel level, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        player.getCooldowns().addCooldown(stack.getItem(), 60);
        if (!level.dimension().equals(Upstream.OTHERSIDE)) {
            Feedback.actionBar(player, "message.allthesculk.beyond.prism_wrong_dim");
            return;
        }
        BlockPos found = level.findNearestMapStructure(ANCIENT_TOMB_TAG, player.blockPosition(), 100, false);
        if (found == null) {
            Feedback.actionBar(player, "message.allthesculk.beyond.prism_none");
            return;
        }
        int dx = found.getX() - player.getBlockX();
        int dz = found.getZ() - player.getBlockZ();
        int dist = (int) Math.round(Math.hypot(dx, dz));
        String dir = cardinalDirection(dx, dz);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.1F);
        Feedback.actionBar(player, "message.allthesculk.beyond.prism_found", dist, dir, found.getX(), found.getZ());
    }

    private static String cardinalDirection(int dx, int dz) {
        if (dx == 0 && dz == 0) return "here";
        double deg = Math.toDegrees(Math.atan2(dz, dx));
        double normalized = (deg + 360.0 + 22.5) % 360.0;
        return switch ((int) (normalized / 45.0)) {
            case 0 -> "E";
            case 1 -> "SE";
            case 2 -> "S";
            case 3 -> "SW";
            case 4 -> "W";
            case 5 -> "NW";
            case 6 -> "N";
            default -> "NE";
        };
    }

    /**
     * Suppresses travel into {@code beyond_deepest_dark:darkbeyond} when the merged profile is active, relighting
     * Overworld/Otherside frames into the Otherside while keeping portals inside {@code darkbeyond} open for escape.
     */
    public static boolean onLegacyPortalContact(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel sl) || !isMergedActive(sl)) return false;
        if (sl.dimension().equals(DARKBEYOND_DIM)) return false;
        if (!LegacyPortals.isBeyondPortal(sl.getBlockState(pos))) return true;
        boolean home = sl.dimension().equals(Level.OVERWORLD) || sl.dimension().equals(Upstream.OTHERSIDE);
        boolean relit = home && ATSConfig.CONVERT_LEGACY_PORTALS.get() && LegacyPortals.relightBeyondPortal(sl, pos);
        if (!relit) {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (LegacyPortals.isBeyondPortal(sl.getBlockState(p))) {
                    sl.removeBlock(p, false);
                }
            }
        }
        if (entity instanceof ServerPlayer player) {
            Feedback.warn(player, relit ? "message.allthesculk.legacy_portal_relit" : "message.allthesculk.legacy_portal_cleared");
        }
        return true;
    }

    /**
     * Double-summon and clean ritual starter for the Ancient Fallen: consumes 1 Purged Sacrifice, guards both
     * active entities and in-progress rituals, and schedules summon without {@code /stopsound @a}.
     */
    public static boolean tryStartSummon(ServerLevel level, BlockPos altarPos,
                                         @Nullable ServerPlayer player, @Nullable ItemStack handStack) {
        if (!isMergedActive(level)) return false;
        EntityType<?> fallenType = ForgeRegistries.ENTITY_TYPES.getValue(ANCIENT_FALLEN);
        if (fallenType == null) return false;
        int guardRadius = Math.max(16, ATSConfig.summonGuardRadius());
        AABB box = new AABB(altarPos).inflate(guardRadius);
        boolean awake = !level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && ANCIENT_FALLEN.equals(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()))).isEmpty();
        if (awake) {
            if (player != null) {
                Feedback.actionBar(player, "message.allthesculk.boss_awake",
                        Component.translatable("boss.allthesculk.ancient_fallen"));
            }
            return false;
        }
        boolean pending = PENDING_RITUALS.stream()
                .anyMatch(r -> r.level == level && r.altarPos.closerThan(altarPos, guardRadius));
        if (pending) {
            if (player != null) {
                Feedback.actionBar(player, "message.allthesculk.ancient_fallen_summoning");
            }
            return false;
        }
        if (handStack != null && !handStack.isEmpty() && (player == null || !player.getAbilities().instabuild)) {
            handStack.shrink(1);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, altarPos.getX() + 0.5, altarPos.getY() + 1.0, altarPos.getZ() + 0.5,
                60, 2.0, 0.8, 2.0, 0.05);
        PENDING_RITUALS.add(new PendingRitual(level, altarPos.immutable()));
        return true;
    }

    public static int pendingRitualCount() {
        return PENDING_RITUALS.size();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING_RITUALS.isEmpty()) return;
        Iterator<PendingRitual> it = PENDING_RITUALS.iterator();
        while (it.hasNext()) {
            PendingRitual ritual = it.next();
            if (ritual.level.getServer() != event.getServer()) {
                it.remove();
                continue;
            }
            ritual.ticks++;
            double x = ritual.altarPos.getX() + 0.5;
            double y = ritual.altarPos.getY() + 1.0;
            double z = ritual.altarPos.getZ() + 0.5;
            if (ritual.ticks == 20 || ritual.ticks == 60 || ritual.ticks == 100) {
                ritual.level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 50, 2.5, 1.0, 2.5, 0.05);
                ritual.level.playSound(null, ritual.altarPos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.2F, 1.0F);
            } else if (ritual.ticks == 140) {
                ritual.level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 70, 2.5, 1.0, 2.5, 0.08);
                SoundEvent roar = ForgeRegistries.SOUND_EVENTS.getValue(rl("ancient_fallen_ambient"));
                if (roar != null) {
                    ritual.level.playSound(null, ritual.altarPos, roar, SoundSource.HOSTILE, 1.2F, 1.0F);
                }
            } else if (ritual.ticks >= 200) {
                EntityType<?> fallenType = ForgeRegistries.ENTITY_TYPES.getValue(ANCIENT_FALLEN);
                if (fallenType != null) {
                    Entity spawned = fallenType.spawn(ritual.level, ritual.altarPos.above(), MobSpawnType.MOB_SUMMONED);
                    if (spawned != null) {
                        spawned.setYRot(ritual.level.random.nextFloat() * 360.0F);
                    }
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING_RITUALS.clear();
    }

    /**
     * Replaces upstream's destructive death procedure in merged mode: avoids {@code /stopsound @a} and never writes
     * {@code beyond_deepest_dark:fallen_sword_death} onto the arena; awards renewable drops cleanly and gates the
     * one-time music disc trophy via {@link WorldProfileData#isAncientFallenDefeated()}.
     */
    public static boolean handleAncientFallenDeath(LevelAccessor world, double x, double y, double z) {
        if (!(world instanceof ServerLevel sl) || !isMergedActive(sl)) return false;
        sl.sendParticles(ParticleTypes.SCULK_SOUL, x, y + 0.5, z, 100, 3.0, 1.0, 3.0, 0.02);
        BlockPos pos = BlockPos.containing(x, y, z);
        SoundEvent blade = ForgeRegistries.SOUND_EVENTS.getValue(rl("ancient_fallen_blade"));
        if (blade != null) {
            sl.playSound(null, pos, blade, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        drop(sl, x, y + 0.5, z, rl("liberatedsoul"), 3);
        drop(sl, x, y + 0.5, z, rl("sculkheart"), 3);
        drop(sl, x, y + 0.5, z, rl("wardiniumscrab"), 2);
        drop(sl, x, y + 0.5, z, rl("darknessessence"), 2);
        ExperienceOrb.award(sl, new Vec3(x, y + 0.5, z), 500);

        WorldProfileData data = WorldProfileData.get(sl.getServer());
        if (!data.isAncientFallenDefeated()) {
            data.markAncientFallenDefeated();
            drop(sl, x, y + 0.5, z, rl("soulandflamesmusicdisc"), 1);
        }
        return true;
    }

    private static void drop(ServerLevel level, double x, double y, double z, ResourceLocation itemId, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR || count <= 0) return;
        ItemEntity entity = new ItemEntity(level, x, y, z, new ItemStack(item, count));
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }
}

package com.otectus.allthesculk.portal;

import com.kyanite.deeperdarker.world.otherside.OthersideTeleporter;
import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Feedback;
import com.otectus.allthesculk.Upstream;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Portal travel policy, applied in {@link EntityTravelToDimensionEvent} only when the travelling entity is standing
 * in one of the three mods' portal blocks (commands, vanilla portals and other mods pass through untouched):
 * <ol>
 *   <li>Otherside portal between the Overworld and the Otherside: the crossing is re-run one tick later through a
 *       link-aware teleporter so the return lands at the portal the player came from, even when another Ancient
 *       City's portal is closer. Deeper and Darker's portal search, exit-portal shape and arrival placement are reused.</li>
 *   <li>Call's or Arda's portal leading INTO their own dimension: refused (the Otherside is the single sculk
 *       dimension) and, outside the donor dimension, the frame is relit as an Otherside portal.</li>
 *   <li>Donor portals used from inside a donor dimension: allowed, so anyone saved there can still leave.</li>
 * </ol>
 *
 * <p>Upstream travel entry points (all reach {@code Entity#changeDimension(ServerLevel, ITeleporter)}, which posts
 * {@code EntityTravelToDimensionEvent} first): {@code OthersidePortalBlock#entityInside} with
 * {@code new OthersideTeleporter(ServerLevel)}; Call's {@code DepthPortalBlock#entityInside} ->
 * {@code teleportToDimension(Entity, BlockPos, ResourceKey)} with {@code DepthTeleporter}; Arda's
 * {@code SculkWorldPortalBlock#entityInside} with {@code SculkWorldTeleporter}. {@code OthersideTeleporter#getExistingPortal(
 * Lnet/minecraft/core/BlockPos;)Ljava/util/Optional;} (a 64-block POI search, nearest wins) is reused for portals with
 * no recorded link.</p>
 */
public final class PortalTravel {
    private PortalTravel() {}

    private record Pending(Entity entity, ResourceKey<Level> from, BlockPos portal, ResourceKey<Level> to) {}

    private static final List<Pending> QUEUE = new ArrayList<>();
    private static boolean reentry;

    enum Contact { OTHERSIDE, DONOR }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (reentry || entity.level().isClientSide || !(entity.level() instanceof ServerLevel level)) return;
        ResourceKey<Level> from = level.dimension();
        ResourceKey<Level> to = event.getDimension();
        BlockPos portalPos = findPortalContact(level, entity);
        if (portalPos == null) return;
        Contact contact = OthersidePortals.isPortal(level.getBlockState(portalPos)) ? Contact.OTHERSIDE : Contact.DONOR;

        if (contact == Contact.OTHERSIDE) {
            boolean pair = (from.equals(Level.OVERWORLD) && to.equals(Upstream.OTHERSIDE))
                    || (from.equals(Upstream.OTHERSIDE) && to.equals(Level.OVERWORLD));
            if (pair && ATSConfig.LINKED_RETURNS.get()) {
                event.setCanceled(true);
                QUEUE.add(new Pending(entity, from, portalPos.immutable(), to));
            }
            return;
        }

        // Donor portal (Call depth_portal / Arda sculk_world_portal)
        if (!ATSConfig.SEAL_DONOR_PORTALS.get() || Upstream.DONOR_DIMENSIONS.contains(from)
                || !Upstream.DONOR_DIMENSIONS.contains(to)) {
            return;
        }
        event.setCanceled(true);
        boolean relit = false;
        if (ATSConfig.CONVERT_LEGACY_PORTALS.get() && (from.equals(Level.OVERWORLD) || from.equals(Upstream.OTHERSIDE))) {
            relit = LegacyPortals.relight(level, portalPos);
        }
        if (entity instanceof ServerPlayer player) {
            Feedback.warn(player, relit ? "message.allthesculk.legacy_portal_relit" : "message.allthesculk.donor_sealed");
        }
    }

    /** First portal block (of the three mods) overlapping the entity's bounding box. */
    private static BlockPos findPortalContact(ServerLevel level, Entity entity) {
        AABB box = entity.getBoundingBox().deflate(1.0E-4);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState s = level.getBlockState(p);
            if (OthersidePortals.isPortal(s) || LegacyPortals.isDonorPortal(s)) return p.immutable();
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        List<Pending> batch = new ArrayList<>(QUEUE);
        QUEUE.clear();
        for (Pending p : batch) {
            if (p.entity().isRemoved() || !p.entity().level().dimension().equals(p.from())) continue;
            try {
                cross(event.getServer(), p);
            } catch (RuntimeException e) {
                AllTheSculk.LOGGER.error("[allthesculk] portal crossing failed for {}", p.entity(), e);
            }
        }
    }

    /** Crossings still queued when a world closes must not run in the next one (single player). */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUE.clear();
        reentry = false;
    }

    /** Any player arriving in the Otherside (even through a portal opened by someone else) completes the route step. */
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTo().equals(Upstream.OTHERSIDE)) {
            Feedback.award(player, "route/open_the_way", "opened");
        }
    }

    private static void cross(MinecraftServer server, Pending p) {
        Entity entity = p.entity();
        ServerLevel src = (ServerLevel) entity.level();
        ServerLevel dest = server.getLevel(p.to());
        if (dest == null) return;
        Optional<BlockUtil.FoundRectangle> srcRect = OthersidePortals.rectangle(src, p.portal());
        if (srcRect.isEmpty()) return;
        PortalKey srcKey = new PortalKey(src.dimension(), srcRect.get().minCorner.immutable());
        Direction.Axis srcAxis = src.getBlockState(p.portal()).getValue(BlockStateProperties.HORIZONTAL_AXIS);
        PortalLinks links = PortalLinks.get(server);

        Optional<BlockUtil.FoundRectangle> destRect = Optional.empty();
        // 1. The player's own origin when walking back through the portal they arrived at.
        if (entity instanceof ServerPlayer player) {
            Optional<PortalLinks.Anchor> anchor = links.anchor(player.getUUID());
            if (anchor.isPresent() && anchor.get().arrival().equals(srcKey) && anchor.get().origin().dimension().equals(dest.dimension())) {
                destRect = OthersidePortals.validate(dest, anchor.get().origin());
                if (destRect.isEmpty()) links.forget(anchor.get().origin());
            }
        }
        // 2. The portal this one last connected to.
        if (destRect.isEmpty()) {
            Optional<PortalKey> linked = links.link(srcKey).filter(k -> k.dimension().equals(dest.dimension()));
            if (linked.isPresent()) {
                destRect = OthersidePortals.validate(dest, linked.get());
                if (destRect.isEmpty()) links.forget(linked.get());
            }
        }
        // 3. Deeper and Darker's search near the scaled position, then a safe new exit portal.
        if (destRect.isEmpty()) {
            BlockPos target = scaledTarget(entity, src, dest);
            destRect = new OthersideTeleporter(dest).getExistingPortal(target);
            if (destRect.isEmpty()) destRect = OthersidePortals.createSafeExit(dest, target, srcAxis);
        }
        if (destRect.isEmpty() || !OthersidePortals.isSafeArrival(dest, destRect.get())) {
            entity.setPortalCooldown();
            if (entity instanceof ServerPlayer player) {
                BlockPos at = destRect.map(r -> r.minCorner).orElse(scaledTarget(entity, src, dest));
                Feedback.warn(player, "message.allthesculk.no_safe_exit", at.getX(), at.getY(), at.getZ());
            }
            return;
        }

        BlockUtil.FoundRectangle target = destRect.get();
        Vec3 relative = PortalShape.getRelativePosition(srcRect.get(), srcAxis, entity.position(), entity.getDimensions(entity.getPose()));
        PortalKey destKey = new PortalKey(dest.dimension(), target.minCorner.immutable());
        ITeleporter teleporter = new FixedExitTeleporter(target, srcAxis, relative);
        Entity moved;
        reentry = true;
        try {
            entity.setPortalCooldown();
            moved = entity.changeDimension(dest, teleporter);
        } finally {
            reentry = false;
        }
        if (moved == null) return;
        moved.setPortalCooldown();
        links.recordCrossing(srcKey, destKey);
        if (moved instanceof ServerPlayer player && dest.dimension().equals(Upstream.OTHERSIDE)) {
            links.recordAnchor(player.getUUID(), srcKey, destKey);
            Feedback.award(player, "route/open_the_way", "opened");
        }
    }

    /** Deeper and Darker's own mapping: same X/Z scaled by the dimension types, clamped inside the world border. */
    private static BlockPos scaledTarget(Entity entity, ServerLevel src, ServerLevel dest) {
        WorldBorder border = dest.getWorldBorder();
        double minX = Math.max(-2.9999872E7, border.getMinX() + 16.0);
        double minZ = Math.max(-2.9999872E7, border.getMinZ() + 16.0);
        double maxX = Math.min(2.9999872E7, border.getMaxX() - 16.0);
        double maxZ = Math.min(2.9999872E7, border.getMaxZ() - 16.0);
        double scale = DimensionType.getTeleportationScale(src.dimensionType(), dest.dimensionType());
        int y = Mth.clamp((int) entity.getY(), dest.getMinBuildHeight() + 1, dest.getMaxBuildHeight() - 2);
        return BlockPos.containing(Mth.clamp(entity.getX() * scale, minX, maxX), y, Mth.clamp(entity.getZ() * scale, minZ, maxZ));
    }

    /** Places the entity at a known exit rectangle using vanilla's collision-free portal arrival logic. */
    private record FixedExitTeleporter(BlockUtil.FoundRectangle exit, Direction.Axis entryAxis, Vec3 relative) implements ITeleporter {
        @Override
        public PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
            return PortalShape.createPortalInfo(destWorld, exit, entryAxis, relative, entity, entity.getDeltaMovement(),
                    entity.getYRot(), entity.getXRot());
        }

        @Override
        public boolean isVanilla() {
            return false;
        }
    }
}
